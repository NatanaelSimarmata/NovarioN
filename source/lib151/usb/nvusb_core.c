/* NovarioN 1.22 (vc22) — libnvusb pure core. See nvusb_core.h. */
#include "nvusb_core.h"
#include <stdlib.h>
#include <string.h>
#include <math.h>

int nv_src_bytes(int enc) {
    switch (enc) {
        case NV_ENC_16: return 2;
        case NV_ENC_24: return 3;
        case NV_ENC_FLOAT: case NV_ENC_32: return 4;
        default: return 0;
    }
}

int nv_frame_bytes_out(const nv_fmt *f) { return f->dac_ch * f->subslot; }

/* incoming sample -> int32, left-justified (full scale = INT32 range) */
static inline int32_t rd_sample(int enc, const uint8_t *p) {
    switch (enc) {
        case NV_ENC_16: return (int32_t)(((uint32_t)p[0] << 16) | ((uint32_t)p[1] << 24));
        case NV_ENC_24: return (int32_t)(((uint32_t)p[0] << 8) | ((uint32_t)p[1] << 16) | ((uint32_t)p[2] << 24));
        case NV_ENC_32: return (int32_t)((uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24));
        case NV_ENC_FLOAT: {
            float x; memcpy(&x, p, 4);
            if (!(x == x)) return 0;   /* NaN */
            double d = (double)x * 2147483648.0;   /* exact for <=24-bit content */
            if (d >= 2147483647.0) return INT32_MAX;
            if (d <= -2147483648.0) return INT32_MIN;
            return (int32_t)llrint(d);
        }
        default: return 0;
    }
}

size_t nv_pack(const nv_fmt *f, const uint8_t *in, size_t frames, uint8_t *out) {
    const int sb = nv_src_bytes(f->src_enc);
    if (sb == 0 || f->src_ch <= 0 || f->dac_ch <= 0 || f->subslot < 2 || f->subslot > 4) return 0;
    const int shift = 32 - f->subslot * 8;
    int bits = f->bits; if (bits <= 0 || bits > f->subslot * 8) bits = f->subslot * 8;
    const uint32_t mask = bits >= 32 ? 0xFFFFFFFFu : ~((1u << (32 - bits)) - 1u);
    const int32_t g = f->gain_q16;
    const size_t in_stride = (size_t)sb * f->src_ch;
    for (size_t i = 0; i < frames; i++) {
        const uint8_t *fp = in + i * in_stride;
        for (int c = 0; c < f->dac_ch; c++) {
            int sc = f->src_ch == 1 ? 0 : c;          /* mono -> both channels */
            int32_t v = 0;
            if (sc < f->src_ch) v = rd_sample(f->src_enc, fp + (size_t)sc * sb);
            if (g != 65536) {
                int64_t t = ((int64_t)v * g) >> 16;
                if (t > INT32_MAX) t = INT32_MAX; else if (t < INT32_MIN) t = INT32_MIN;
                v = (int32_t)t;
            }
            uint32_t u = ((uint32_t)v & mask) >> shift;
            for (int b = 0; b < f->subslot; b++) *out++ = (uint8_t)(u >> (8 * b));
        }
    }
    return frames;
}

static inline void put_dop(uint8_t **o, int subslot, uint8_t m, uint8_t b0, uint8_t b1) {
    uint8_t *p = *o;
    if (subslot == 4) *p++ = 0;
    *p++ = b1; *p++ = b0; *p++ = m;   /* little endian: low byte = newest DSD bits */
    *o = p;
}

size_t nv_dop_pack(const uint8_t *dsd, size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out) {
    if (subslot != 3 && subslot != 4) return 0;
    uint8_t *o = out;
    uint8_t m = *marker;
    for (size_t i = 0; i < frames; i++) {
        for (int c = 0; c < ch; c++) {
            const uint8_t *p = dsd + (i * ch + c) * 2;
            put_dop(&o, subslot, m, p[0], p[1]);
        }
        m = m == 0x05 ? 0xFA : 0x05;
    }
    *marker = m;
    return (size_t)(o - out);
}

size_t nv_dop_silence(size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out) {
    if (subslot != 3 && subslot != 4) return 0;
    uint8_t *o = out;
    uint8_t m = *marker;
    for (size_t i = 0; i < frames; i++) {
        for (int c = 0; c < ch; c++) put_dop(&o, subslot, m, 0x69, 0x69);
        m = m == 0x05 ? 0xFA : 0x05;
    }
    *marker = m;
    return (size_t)(o - out);
}

uint32_t nv_nominal_q16(int rate, int hs) {
    /* frames per 1 ms (full speed) or per 125 us (high speed), Q16.16 */
    uint64_t v = ((uint64_t)rate << 16) / (hs ? 8000u : 1000u);
    return (uint32_t)v;
}

uint32_t nv_fb_parse(const uint8_t *p, int len, int hs, uint32_t nominal_q16, int *shift) {
    if (len < 3 || nominal_q16 == 0) return 0;
    uint32_t raw = (uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16);
    if (len >= 4) raw |= (uint32_t)p[3] << 24;
    if (!hs) raw &= 0xFFFFFF;               /* 10.14 in 3 bytes; some devices send 4 bytes (16.16) — handled by the shift */
    uint64_t f = hs ? raw : ((uint64_t)raw << 2);   /* -> Q16.16 */
    if (f == 0) return 0;
    int s = shift ? *shift : 0;
    uint64_t lo = nominal_q16 - (nominal_q16 >> 3), hi = (uint64_t)nominal_q16 + (nominal_q16 >> 3);
    uint64_t g = s >= 0 ? (f << s) : (f >> -s);
    if (g < lo || g > hi) {                 /* (re)detect format like snd-usb-audio: shift towards nominal */
        int k = 0; g = f;
        while (g < (uint64_t)nominal_q16 - (nominal_q16 >> 2) && k < 8) { g <<= 1; k++; }
        while (g > (uint64_t)nominal_q16 + (nominal_q16 >> 1) && k > -8) { g >>= 1; k--; }
        if (g < lo || g > hi) return 0;
        s = k;
        if (shift) *shift = s;
    }
    return (uint32_t)g;
}

void nv_sched_init(nv_sched *s, int rate, int interval_us, uint32_t max_frames) {
    s->fpp_q16 = (uint32_t)(((uint64_t)rate * (uint64_t)interval_us << 16) / 1000000u);
    s->acc = 0;
    s->max_frames = max_frames;
}

uint32_t nv_sched_next(nv_sched *s) {
    uint64_t a = (uint64_t)s->acc + s->fpp_q16;
    uint32_t n = (uint32_t)(a >> 16);
    s->acc = (uint32_t)(a & 0xFFFF);
    if (n > s->max_frames) n = s->max_frames;
    return n;
}

int nv_ring_init(nv_ring *r, size_t cap) {
    memset(r, 0, sizeof(*r));
    r->buf = (uint8_t *)malloc(cap);
    if (!r->buf) return -1;
    r->cap = cap;
    return 0;
}

void nv_ring_free(nv_ring *r) { free(r->buf); memset(r, 0, sizeof(*r)); }

size_t nv_ring_write(nv_ring *r, const uint8_t *p, size_t n) {
    size_t free_ = r->cap - r->fill;
    if (n > free_) n = free_;
    size_t a = r->cap - r->wr; if (a > n) a = n;
    memcpy(r->buf + r->wr, p, a);
    memcpy(r->buf, p + a, n - a);
    r->wr = (r->wr + n) % r->cap;
    r->fill += n;
    return n;
}

size_t nv_ring_read(nv_ring *r, uint8_t *p, size_t n) {
    if (n > r->fill) n = r->fill;
    size_t a = r->cap - r->rd; if (a > n) a = n;
    memcpy(p, r->buf + r->rd, a);
    memcpy(p + a, r->buf, n - a);
    r->rd = (r->rd + n) % r->cap;
    r->fill -= n;
    return n;
}

void nv_ring_clear(nv_ring *r) { r->rd = r->wr = r->fill = 0; }
