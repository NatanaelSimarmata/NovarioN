/* NovarioN 1.22 (vc22) — libnvusb isochronous engine on Linux usbdevfs (the fd of Android's UsbDeviceConnection).
 * Java (Nv151Usb) owns the connection: claims the AudioControl + AudioStreaming interfaces (force = kernel driver detached =
 * exclusive), selects the alt setting and sets the sample rate. This file only streams: OUT iso URBs from a ring buffer, explicit
 * feedback IN URBs (async DACs), watchdog, pause, flush. No root: usbfs ioctls on an fd the app already owns. */
#include "nvusb_iso.h"
#include <errno.h>
#include <poll.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#include <sys/ioctl.h>
#include <sys/resource.h>
#include <sys/syscall.h>
#include <linux/usbdevice_fs.h>

#define NURB 8
#define NFB 2
#define URB_US 4000

struct nv_dev {
    int fd;
    pthread_t th; int th_started;
    pthread_mutex_t mu; pthread_cond_t cv;
    nv_params p;
    nv_ring ring;
    nv_sched sched;
    int hs, units;                 /* units = (micro)frames per packet */
    uint32_t nominal, fb_q16; int fb_shift;
    int frame_bytes; size_t prime_bytes;
    volatile int stopping, paused;
    int priming; int64_t prime_since;
    int err;                       /* positive errno once failed */
    struct usbdevfs_urb *urb[NURB]; int npk; int nurb;
    struct usbdevfs_urb *fb[NFB]; int nfb;
    int sub[NURB + NFB];           /* submitted flags */
    int inflight;
    int64_t last_done;
    uint32_t underruns, fb_count;
    uint8_t dop_marker_sil;
    uint8_t *tmp; size_t tmp_cap;
    int started;
};

static int64_t now_ns(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return (int64_t)t.tv_sec * 1000000000LL + t.tv_nsec; }

nv_dev *nv_open(int fd) {
    if (fd < 0) return NULL;
    nv_dev *d = (nv_dev *)calloc(1, sizeof(nv_dev));
    if (!d) return NULL;
    d->fd = fd;
    pthread_mutex_init(&d->mu, NULL);
    pthread_cond_init(&d->cv, NULL);
    d->dop_marker_sil = 0x05;
    return d;
}

int nv_speed(nv_dev *d) {
    if (!d) return -1;
    int r = ioctl(d->fd, USBDEVFS_GET_SPEED);
    return r < 0 ? -errno : r;   /* 1 low, 2 full, 3 high, 4 wireless, 5 super, 6 super+ */
}

static void set_err(nv_dev *d, int e) { if (!d->err) d->err = e > 0 ? e : EIO; d->stopping = 1; }

static void fill_silence(nv_dev *d, uint8_t *o, size_t frames) {
    if (d->p.dop) nv_dop_silence(frames, d->p.fmt.dac_ch, d->p.fmt.subslot, &d->dop_marker_sil, o);
    else memset(o, 0, frames * d->frame_bytes);
}

/* called with mu held */
static void fill_urb(nv_dev *d, struct usbdevfs_urb *u) {
    uint8_t *buf = (uint8_t *)u->buffer;
    size_t off = 0;
    int64_t t = now_ns();
    for (int i = 0; i < u->number_of_packets; i++) {
        uint32_t fr = nv_sched_next(&d->sched);
        size_t want = (size_t)fr * d->frame_bytes;
        uint8_t *o = buf + off;
        if (d->priming && d->ring.fill > 0) {
            if (!d->prime_since) d->prime_since = t;
            if (d->ring.fill >= d->prime_bytes || t - d->prime_since > 120000000LL) d->priming = 0;
        }
        if (d->paused || d->priming) {
            fill_silence(d, o, fr);
        } else {
            size_t got = nv_ring_read(&d->ring, o, want);
            got -= got % d->frame_bytes;
            if (got < want) {
                fill_silence(d, o + got, (want - got) / d->frame_bytes);
                d->underruns++;
                d->priming = 1; d->prime_since = 0;
            }
        }
        u->iso_frame_desc[i].length = (unsigned int)want;
        u->iso_frame_desc[i].actual_length = 0;
        u->iso_frame_desc[i].status = 0;
        off += want;
    }
    u->buffer_length = (int)off;
    u->actual_length = 0;
    u->status = 0;
    u->start_frame = 0;
    u->error_count = 0;
    u->flags = USBDEVFS_URB_ISO_ASAP;
}

static int submit(nv_dev *d, struct usbdevfs_urb *u, int idx) {
    for (;;) {
        if (ioctl(d->fd, USBDEVFS_SUBMITURB, u) == 0) { d->sub[idx] = 1; d->inflight++; return 0; }
        if (errno == EINTR) continue;
        return errno;
    }
}

static struct usbdevfs_urb *alloc_urb(int ep, int npk, int maxp) {
    struct usbdevfs_urb *u = (struct usbdevfs_urb *)calloc(1, sizeof(struct usbdevfs_urb) + npk * sizeof(struct usbdevfs_iso_packet_desc));
    if (!u) return NULL;
    u->buffer = calloc((size_t)npk, (size_t)maxp);
    if (!u->buffer) { free(u); return NULL; }
    u->type = USBDEVFS_URB_TYPE_ISO;
    u->endpoint = (unsigned char)ep;
    u->number_of_packets = npk;
    for (int i = 0; i < npk; i++) u->iso_frame_desc[i].length = (unsigned int)maxp;
    u->buffer_length = npk * maxp;
    return u;
}

static void free_urb(struct usbdevfs_urb *u) { if (u) { free(u->buffer); free(u); } }

static void discard_all(nv_dev *d) {
    for (int i = 0; i < d->nurb; i++) if (d->sub[i]) ioctl(d->fd, USBDEVFS_DISCARDURB, d->urb[i]);
    for (int i = 0; i < d->nfb; i++) if (d->sub[NURB + i]) ioctl(d->fd, USBDEVFS_DISCARDURB, d->fb[i]);
}

static int idx_of(nv_dev *d, struct usbdevfs_urb *u) {
    for (int i = 0; i < d->nurb; i++) if (d->urb[i] == u) return i;
    for (int i = 0; i < d->nfb; i++) if (d->fb[i] == u) return NURB + i;
    return -1;
}

static void on_done(nv_dev *d, struct usbdevfs_urb *u) {
    int i = idx_of(d, u);
    if (i < 0) return;
    d->sub[i] = 0; d->inflight--;
    d->last_done = now_ns();
    int st = u->status;
    if (st == -ENODEV || st == -ESHUTDOWN) { set_err(d, ENODEV); return; }
    if (d->stopping) return;
    if (i >= NURB) {   /* feedback */
        if (st == 0 && u->number_of_packets > 0 && u->iso_frame_desc[0].status == 0) {
            int len = (int)u->iso_frame_desc[0].actual_length;
            uint32_t f = nv_fb_parse((const uint8_t *)u->buffer, len, d->hs, d->nominal, &d->fb_shift);
            if (f) {
                d->fb_q16 = f; d->fb_count++;
                d->sched.fpp_q16 = f * (uint32_t)d->units;
            }
        }
        u->iso_frame_desc[0].length = (unsigned int)d->p.fb_max;
        u->buffer_length = d->p.fb_max;
        u->status = 0; u->flags = USBDEVFS_URB_ISO_ASAP;
        int e = submit(d, u, i);
        if (e) set_err(d, e);
        return;
    }
    fill_urb(d, u);
    pthread_cond_broadcast(&d->cv);   /* ring has room again */
    int e = submit(d, u, i);
    if (e) set_err(d, e);
}

static void *run(void *arg) {
    nv_dev *d = (nv_dev *)arg;
    setpriority(PRIO_PROCESS, (id_t)syscall(SYS_gettid), -19);   /* like THREAD_PRIORITY_URGENT_AUDIO; ignored if refused */
    pthread_mutex_lock(&d->mu);
    d->last_done = now_ns();
    int discarded = 0;
    while (d->inflight > 0) {
        if (d->stopping && !discarded) { discard_all(d); discarded = 1; }
        pthread_mutex_unlock(&d->mu);
        struct pollfd pf = { d->fd, POLLOUT | POLLWRNORM, 0 };
        int r = poll(&pf, 1, 50);
        pthread_mutex_lock(&d->mu);
        if (r < 0 && errno != EINTR) { set_err(d, errno); break; }
        int gone = 0;
        for (;;) {
            struct usbdevfs_urb *u = NULL;
            if (ioctl(d->fd, USBDEVFS_REAPURBNDELAY, &u) == 0) { on_done(d, u); continue; }
            if (errno == EINTR) continue;
            if (errno == ENODEV || errno == ESHUTDOWN) gone = 1;
            break;
        }
        if (gone || (pf.revents & (POLLERR | POLLHUP))) { set_err(d, ENODEV); d->inflight = 0; break; }   /* unplugged: kernel freed the URBs */
        if (!d->stopping && now_ns() - d->last_done > 1000000000LL) set_err(d, ETIMEDOUT);   /* DAC stopped completing */
        if (d->stopping && discarded && now_ns() - d->last_done > 1500000000LL) { d->inflight = 0; break; }   /* never hang on stop */
    }
    d->stopping = 1;
    pthread_cond_broadcast(&d->cv);
    pthread_mutex_unlock(&d->mu);
    return NULL;
}

int nv_start(nv_dev *d, const nv_params *p) {
    if (!d || !p || d->started) return -EINVAL;
    if (p->max_packet <= 0 || p->interval_us <= 0 || p->rate <= 0) return -EINVAL;
    if (nv_src_bytes(p->fmt.src_enc) == 0 && !p->dop) return -EINVAL;
    d->p = *p;
    d->hs = p->hs;
    d->units = p->interval_us / (p->hs ? 125 : 1000); if (d->units < 1) d->units = 1;
    d->frame_bytes = nv_frame_bytes_out(&p->fmt);
    if (d->frame_bytes <= 0) return -EINVAL;
    uint32_t maxf = (uint32_t)(p->max_packet / d->frame_bytes);
    nv_sched_init(&d->sched, p->rate, p->interval_us, maxf);
    if ((d->sched.fpp_q16 + 0xFFFFu) >> 16 > maxf) return -E2BIG;   /* alt setting can't carry this rate */
    d->nominal = nv_nominal_q16(p->rate, p->hs);
    d->fb_q16 = 0; d->fb_shift = 0;
    int ring_ms = p->ring_ms > 50 ? p->ring_ms : 400;
    size_t cap = (size_t)p->rate * ring_ms / 1000 * d->frame_bytes;
    if (nv_ring_init(&d->ring, cap) != 0) return -ENOMEM;
    int prime_ms = p->prime_ms > 0 && p->prime_ms < ring_ms ? p->prime_ms : ring_ms / 3;
    d->prime_bytes = (size_t)p->rate * prime_ms / 1000 * d->frame_bytes;
    d->priming = 1; d->prime_since = 0;
    d->npk = URB_US / p->interval_us; if (d->npk < 1) d->npk = 1; if (d->npk > 64) d->npk = 64;
    d->nurb = 0; d->nfb = 0; d->inflight = 0; d->err = 0; d->stopping = 0;
    int e = 0;
    pthread_mutex_lock(&d->mu);
    for (int i = 0; i < NURB; i++) {
        d->urb[i] = alloc_urb(p->ep_out, d->npk, p->max_packet);
        if (!d->urb[i]) { e = ENOMEM; break; }
        d->nurb++;
        fill_urb(d, d->urb[i]);
        if ((e = submit(d, d->urb[i], i)) != 0) break;
    }
    if (!e && p->fb_ep > 0 && p->fb_max >= 3) {
        for (int i = 0; i < NFB; i++) {
            d->fb[i] = alloc_urb(p->fb_ep | 0x80, 1, p->fb_max);
            if (!d->fb[i]) break;
            d->nfb++;
            d->fb[i]->flags = USBDEVFS_URB_ISO_ASAP;
            if (submit(d, d->fb[i], NURB + i) != 0) break;   /* feedback is optional: nominal rate if it fails */
        }
    }
    if (e) {
        d->stopping = 1;
        discard_all(d);
        pthread_mutex_unlock(&d->mu);
        /* reap what was submitted */
        for (int k = 0; k < 40 && d->inflight > 0; k++) {
            struct usbdevfs_urb *u = NULL;
            if (ioctl(d->fd, USBDEVFS_REAPURBNDELAY, &u) == 0) { pthread_mutex_lock(&d->mu); on_done(d, u); pthread_mutex_unlock(&d->mu); }
            else if (errno == EAGAIN) usleep(10000); else break;
        }
        d->started = 1;   /* so nv_stop frees */
        d->th_started = 0;
        return -e;
    }
    pthread_mutex_unlock(&d->mu);
    if (pthread_create(&d->th, NULL, run, d) != 0) {
        pthread_mutex_lock(&d->mu); d->stopping = 1; discard_all(d); pthread_mutex_unlock(&d->mu);
        d->started = 1;
        return -EAGAIN;
    }
    d->th_started = 1;
    d->started = 1;
    return 0;
}

static int write_common(nv_dev *d, const uint8_t *in, int len, int wait_ms, int dop) {
    if (!d || !d->started) return -EINVAL;
    int ib = dop ? 2 * d->p.fmt.dac_ch : nv_src_bytes(d->p.fmt.src_enc) * d->p.fmt.src_ch;
    if (ib <= 0) return -EINVAL;
    size_t frames = (size_t)len / ib, done = 0;
    int64_t deadline = now_ns() + (int64_t)wait_ms * 1000000LL;
    pthread_mutex_lock(&d->mu);
    while (done < frames) {
        if (d->err) { int e = d->err; pthread_mutex_unlock(&d->mu); return -e; }
        if (d->stopping) break;
        size_t freef = (d->ring.cap - d->ring.fill) / d->frame_bytes;
        if (freef == 0) {
            int64_t left = deadline - now_ns();
            if (left <= 0) break;
            struct timespec ts; clock_gettime(CLOCK_REALTIME, &ts);
            int64_t w = left < 20000000LL ? left : 20000000LL;
            ts.tv_nsec += (long)w; while (ts.tv_nsec >= 1000000000L) { ts.tv_nsec -= 1000000000L; ts.tv_sec++; }
            pthread_cond_timedwait(&d->cv, &d->mu, &ts);
            continue;
        }
        size_t n = frames - done; if (n > freef) n = freef;
        size_t need = n * d->frame_bytes;
        if (need > d->tmp_cap) {
            uint8_t *t = (uint8_t *)realloc(d->tmp, need);
            if (!t) { pthread_mutex_unlock(&d->mu); return -ENOMEM; }
            d->tmp = t; d->tmp_cap = need;
        }
        static uint8_t marker = 0x05;   /* producer-side DoP marker (single producer) */
        if (dop) nv_dop_pack(in + done * ib, n, d->p.fmt.dac_ch, d->p.fmt.subslot, &marker, d->tmp);
        else { nv_fmt f = d->p.fmt; nv_pack(&f, in + done * ib, n, d->tmp); }
        nv_ring_write(&d->ring, d->tmp, need);
        done += n;
    }
    pthread_mutex_unlock(&d->mu);
    return (int)(done * ib);
}

int nv_write(nv_dev *d, const uint8_t *in, int len, int wait_ms) { return write_common(d, in, len, wait_ms, 0); }
int nv_write_dop(nv_dev *d, const uint8_t *dsd, int len, int wait_ms) { return write_common(d, dsd, len, wait_ms, 1); }

void nv_pause(nv_dev *d, int paused) { if (d) { pthread_mutex_lock(&d->mu); d->paused = paused; pthread_mutex_unlock(&d->mu); } }

void nv_flush(nv_dev *d) {
    if (!d || !d->started) return;
    pthread_mutex_lock(&d->mu);
    nv_ring_clear(&d->ring);
    d->priming = 1; d->prime_since = 0;
    pthread_cond_broadcast(&d->cv);
    pthread_mutex_unlock(&d->mu);
}

int nv_drain(nv_dev *d, int wait_ms) {
    if (!d || !d->started) return 0;
    int64_t deadline = now_ns() + (int64_t)wait_ms * 1000000LL;
    pthread_mutex_lock(&d->mu);
    d->priming = 0;   /* play the tail even if shorter than the prime level */
    while (d->ring.fill > 0 && !d->err && !d->stopping && !d->paused && now_ns() < deadline) {
        struct timespec ts; clock_gettime(CLOCK_REALTIME, &ts);
        ts.tv_nsec += 10000000L; while (ts.tv_nsec >= 1000000000L) { ts.tv_nsec -= 1000000000L; ts.tv_sec++; }
        pthread_cond_timedwait(&d->cv, &d->mu, &ts);
    }
    size_t left = d->ring.fill;
    int queued_us = d->nurb * d->npk * d->p.interval_us;   /* URBs already filled with the tail are still on the bus */
    pthread_mutex_unlock(&d->mu);
    if (left == 0) {
        int64_t rest = deadline - now_ns(), w = (int64_t)(queued_us + 5000) * 1000LL;
        if (w > rest) w = rest > 0 ? rest : 0;
        if (w > 0) { struct timespec ts = { (time_t)(w / 1000000000LL), (long)(w % 1000000000LL) }; nanosleep(&ts, NULL); }
    }
    return (int)left;
}

void nv_gain(nv_dev *d, int32_t q16) { if (d) { pthread_mutex_lock(&d->mu); d->p.fmt.gain_q16 = q16 <= 0 ? 0 : q16 > 65536 ? 65536 : q16; pthread_mutex_unlock(&d->mu); } }

int nv_stats(nv_dev *d, int32_t *out, int n) {
    if (!d || !out || n < 6) return -EINVAL;
    pthread_mutex_lock(&d->mu);
    out[0] = d->err;
    out[1] = (int32_t)d->underruns;
    out[2] = (int32_t)d->fb_q16;
    out[3] = (int32_t)d->fb_count;
    out[4] = d->frame_bytes > 0 && d->p.rate > 0 ? (int32_t)((int64_t)d->ring.fill / d->frame_bytes * 1000 / d->p.rate) : 0;
    out[5] = d->started && !d->stopping ? 1 : 0;
    pthread_mutex_unlock(&d->mu);
    return 0;
}

void nv_stop(nv_dev *d) {
    if (!d || !d->started) return;
    pthread_mutex_lock(&d->mu);
    d->stopping = 1;
    pthread_cond_broadcast(&d->cv);
    pthread_mutex_unlock(&d->mu);
    if (d->th_started) { pthread_join(d->th, NULL); d->th_started = 0; }
    for (int i = 0; i < d->nurb; i++) { free_urb(d->urb[i]); d->urb[i] = NULL; }
    for (int i = 0; i < d->nfb; i++) { free_urb(d->fb[i]); d->fb[i] = NULL; }
    d->nurb = d->nfb = 0; d->inflight = 0;
    memset(d->sub, 0, sizeof(d->sub));
    nv_ring_free(&d->ring);
    d->started = 0; d->stopping = 0; d->err = 0; d->underruns = 0; d->fb_count = 0; d->paused = 0;
}

void nv_close(nv_dev *d) {
    if (!d) return;
    nv_stop(d);
    free(d->tmp);
    pthread_mutex_destroy(&d->mu);
    pthread_cond_destroy(&d->cv);
    free(d);   /* the fd belongs to Java's UsbDeviceConnection: never closed here */
}
