/* NovarioN 1.23 r20 task 5 — libnvdsd core: DSF/DFF parsing + DSD -> PCM24 decimation.
 * Written from the DSF spec (Sony) and DSDIFF spec; cross-checked against the container
 * layouts FFmpeg's demuxers accept. No third-party code. See nvdsd_core.h for honest limits
 * (DST frames and >2 channels are reported unsupported -> FFmpeg fallback in Java). */
#include "nvdsd_core.h"

#include <math.h>
#include <stdlib.h>
#include <string.h>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

#define MAX_CH 2
#define FIR_PER_DECIM 16          /* taps = decim * FIR_PER_DECIM (windowed sinc) */
#define IN_CHUNK 65536

struct NvDsd {
    NvDsdIo io;
    NvDsdInfo info;
    int is_dsf;
    int msb_first;                /* DFF always MSB; DSF fmt bitsPerSample 8 = MSB, 1 = LSB */
    int64_t data_pos;             /* file offset of audio data */
    int64_t data_size;            /* bytes of audio data (all channels) */
    int64_t block;                /* DSF block size per channel (bytes); DFF: 1 (byte-interleaved) */
    int decim;                    /* dsd_rate / out_rate */
    int taps;
    float *coef;                  /* taps, DC gain 1 */
    float *hist[MAX_CH];          /* ring of +/-1 bit values, taps long */
    int hist_pos;                 /* next write index in ring */
    int64_t bit_pos;              /* next 1-bit sample index (per channel) to feed */
    int64_t frame_pos;            /* next PCM frame to output */
    uint8_t *inbuf;               /* raw data cache */
    int64_t inbuf_pos;            /* file offset of inbuf[0], -1 = empty */
    int inbuf_len;
};

/* ------------------------------------------------------------------ helpers */
static int read_full(NvDsd *d, int64_t pos, uint8_t *buf, int n) {
    int got = 0;
    while (got < n) {
        int r = d->io.read_at(d->io.opaque, pos + got, buf + got, n - got);
        if (r <= 0) break;
        got += r;
    }
    return got;
}
static uint32_t le32(const uint8_t *p) { return p[0] | (p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24); }
static uint64_t le64(const uint8_t *p) { return le32(p) | ((uint64_t)le32(p + 4) << 32); }
static uint16_t be16(const uint8_t *p) { return (uint16_t)((p[0] << 8) | p[1]); }
static uint32_t be32(const uint8_t *p) { return ((uint32_t)p[0] << 24) | (p[1] << 16) | (p[2] << 8) | p[3]; }
static uint64_t be64(const uint8_t *p) { return ((uint64_t)be32(p) << 32) | be32(p + 4); }
static int tag_eq(const uint8_t *p, const char *t) { return memcmp(p, t, 4) == 0; }

/* ------------------------------------------------------------------ DSF */
static int parse_dsf(NvDsd *d) {
    uint8_t h[92];
    if (read_full(d, 0, h, 92) < 92) return -1;
    if (!tag_eq(h, "DSD ") || le64(h + 4) != 28) return -1;
    if (!tag_eq(h + 28, "fmt ") || le64(h + 32) != 52) return -1;
    if (le32(h + 40) != 1 || le32(h + 44) != 0) return -1;      /* version / format id */
    int channels = (int)le32(h + 52);
    int64_t rate = le32(h + 56);
    uint32_t bits = le32(h + 60);
    uint64_t samples = le64(h + 64);                            /* 1-bit samples per channel */
    int64_t block = le32(h + 72);
    if (!tag_eq(h + 80, "data")) return -1;
    uint64_t data_chunk = le64(h + 84);
    if (channels < 1 || channels > 8 || rate < 705600 || block <= 0 || block > (1 << 24)) return -1;
    if (bits != 1 && bits != 8) return -1;
    d->is_dsf = 1;
    d->msb_first = bits == 8;
    d->block = block;
    d->data_pos = 92;
    d->data_size = data_chunk >= 12 ? (int64_t)(data_chunk - 12) : 0;
    if (d->io.length > 0 && d->data_pos + d->data_size > d->io.length)
        d->data_size = d->io.length - d->data_pos;
    d->info.codec = NV_DSD_CODEC_DSD;
    d->info.dsd_rate = rate;
    d->info.channels = channels;
    if (samples > 0) d->info.total_frames = -2;                 /* resolved after decim known */
    d->info.duration_us = rate > 0 ? (int64_t)(samples * 1000000ULL / (uint64_t)rate) : -1;
    /* stash sample count in total_frames via duration; recompute frames in finish() */
    d->frame_pos = 0;
    /* keep raw sample count for finish(): abuse inbuf_pos before allocation */
    d->inbuf_pos = (int64_t)samples;
    return 0;
}

/* ------------------------------------------------------------------ DFF (DSDIFF) */
static int parse_dff(NvDsd *d) {
    uint8_t h[16];
    if (read_full(d, 0, h, 16) < 16) return -1;
    if (!tag_eq(h, "FRM8") || !tag_eq(h + 12, "DSD ")) return -1;
    int64_t end = 12 + (int64_t)be64(h + 4);
    if (d->io.length > 0 && end > d->io.length) end = d->io.length;
    int64_t pos = 16;
    int codec = NV_DSD_CODEC_DSD;
    while (pos + 12 <= end) {
        uint8_t ch[12];
        if (read_full(d, pos, ch, 12) < 12) break;
        uint64_t size = be64(ch + 4);
        int64_t body = pos + 12;
        if (size > (uint64_t)(end - body) && !tag_eq(ch, "DSD ") && !tag_eq(ch, "DST ")) break;
        if (tag_eq(ch, "PROP")) {
            uint8_t snd[4];
            if (read_full(d, body, snd, 4) == 4 && tag_eq(snd, "SND ")) {
                int64_t p = body + 4, pend = body + (int64_t)size;
                while (p + 12 <= pend) {
                    uint8_t sc[12];
                    if (read_full(d, p, sc, 12) < 12) break;
                    uint64_t ss = be64(sc + 4);
                    uint8_t v[8];
                    if (tag_eq(sc, "FS  ") && ss >= 4 && read_full(d, p + 12, v, 4) == 4)
                        d->info.dsd_rate = be32(v);
                    else if (tag_eq(sc, "CHNL") && ss >= 2 && read_full(d, p + 12, v, 2) == 2)
                        d->info.channels = be16(v);
                    else if (tag_eq(sc, "CMPR") && ss >= 4 && read_full(d, p + 12, v, 4) == 4) {
                        if (tag_eq(v, "DST ")) codec = NV_DSD_CODEC_DST;
                        else if (!tag_eq(v, "DSD ")) return -1;
                    }
                    p += 12 + (int64_t)ss + (ss & 1);
                }
            }
        } else if (tag_eq(ch, "DSD ") || tag_eq(ch, "DST ")) {
            if (tag_eq(ch, "DST ")) codec = NV_DSD_CODEC_DST;
            d->data_pos = body;
            d->data_size = (int64_t)size;
            if (d->io.length > 0 && d->data_pos + d->data_size > d->io.length)
                d->data_size = d->io.length - d->data_pos;
            break;                                              /* audio data is last thing we need */
        }
        pos = body + (int64_t)size + (size & 1);
    }
    if (d->info.dsd_rate < 705600 || d->info.channels < 1 || d->info.channels > 8 || d->data_size <= 0)
        return -1;
    d->is_dsf = 0;
    d->msb_first = 1;
    d->block = 1;                                               /* byte-interleaved channels */
    d->info.codec = codec;
    d->inbuf_pos = -1;
    return 0;
}

/* ------------------------------------------------------------------ open / finish */
static int finish(NvDsd *d) {
    int64_t rate = d->info.dsd_rate;
    int base44 = rate % 44100 == 0;
    int out = rate >= 2822400 ? (base44 ? 176400 : 192000) : (base44 ? 88200 : 96000);
    if (rate % out != 0) {                                      /* non-standard rate: nearest exact divisor */
        out = 0;
        for (int cand = 192000; cand >= 44100; cand -= 100)
            if (rate % cand == 0) { out = cand; break; }
        if (!out) return -1;
    }
    d->decim = (int)(rate / out);
    d->info.out_rate = out;
    d->info.out_channels = d->info.channels;
    d->info.out_bits = 24;
    int64_t bits_per_ch;
    if (d->is_dsf && d->inbuf_pos > 0) bits_per_ch = d->inbuf_pos;
    else bits_per_ch = d->info.channels > 0 ? (d->data_size / d->info.channels) * 8 : 0;
    d->info.total_frames = bits_per_ch / d->decim;
    if (d->info.duration_us <= 0)
        d->info.duration_us = out > 0 ? d->info.total_frames * 1000000LL / out : -1;
    d->info.supported = d->info.codec == NV_DSD_CODEC_DSD && d->info.channels <= MAX_CH;
    d->inbuf_pos = -1;
    if (!d->info.supported) return 0;                           /* probe-only handle (DST / multichannel) */

    d->taps = d->decim * FIR_PER_DECIM;
    d->coef = malloc(sizeof(float) * d->taps);
    d->inbuf = malloc(IN_CHUNK);
    for (int c = 0; c < MAX_CH; c++) d->hist[c] = calloc(d->taps, sizeof(float));
    if (!d->coef || !d->inbuf || !d->hist[0] || !d->hist[1]) return -1;
    /* Windowed sinc, cutoff 0.45 * out_rate (removes shaped ultrasonic noise), Blackman window. */
    double fc = 0.22 / d->decim;  /* ~39 kHz at 176.4 kHz out: shaped-noise removal like libnvff */
    double sum = 0;
    for (int i = 0; i < d->taps; i++) {
        double x = i - (d->taps - 1) / 2.0;
        double sinc = x == 0 ? 2 * fc : sin(2 * M_PI * fc * x) / (M_PI * x);
        double w = 0.42 - 0.5 * cos(2 * M_PI * i / (d->taps - 1)) + 0.08 * cos(4 * M_PI * i / (d->taps - 1));
        d->coef[i] = (float)(sinc * w);
        sum += d->coef[i];
    }
    for (int i = 0; i < d->taps; i++) d->coef[i] = (float)(d->coef[i] / sum);   /* DC gain 1 */
    return 0;
}

NvDsd *nv_dsd_open(const NvDsdIo *io) {
    if (!io || !io->read_at) return NULL;
    NvDsd *d = calloc(1, sizeof(NvDsd));
    if (!d) return NULL;
    d->io = *io;
    d->info.total_frames = -1;
    d->info.duration_us = -1;
    uint8_t magic[4];
    if (read_full(d, 0, magic, 4) < 4) { free(d); return NULL; }
    int r = tag_eq(magic, "DSD ") ? parse_dsf(d) : tag_eq(magic, "FRM8") ? parse_dff(d) : -1;
    if (r != 0 || finish(d) != 0) { nv_dsd_close(d); return NULL; }
    return d;
}

const NvDsdInfo *nv_dsd_info(const NvDsd *d) { return d ? &d->info : NULL; }

void nv_dsd_close(NvDsd *d) {
    if (!d) return;
    free(d->coef);
    free(d->inbuf);
    free(d->hist[0]);
    free(d->hist[1]);
    free(d);
}

/* ------------------------------------------------------------------ bit feeding */
/* File offset of byte `byte_idx` (per channel) for channel c. */
static int64_t byte_offset(const NvDsd *d, int c, int64_t byte_idx) {
    if (d->is_dsf) {
        int64_t blk = byte_idx / d->block, within = byte_idx % d->block;
        return d->data_pos + (blk * d->info.channels + c) * d->block + within;
    }
    return d->data_pos + byte_idx * d->info.channels + c;
}

static int fetch_byte(NvDsd *d, int64_t off) {
    if (off < d->data_pos || off >= d->data_pos + d->data_size) return -1;
    if (d->inbuf_pos < 0 || off < d->inbuf_pos || off >= d->inbuf_pos + d->inbuf_len) {
        d->inbuf_len = read_full(d, off, d->inbuf, IN_CHUNK);
        d->inbuf_pos = off;
        if (d->inbuf_len <= 0) return -1;
    }
    return d->inbuf[off - d->inbuf_pos];
}

/* Feed one 1-bit sample (per channel) into the FIR rings. Returns 0, or -1 at end of data. */
static int feed_bit(NvDsd *d) {
    int64_t byte_idx = d->bit_pos / 8;
    int bit_idx = (int)(d->bit_pos % 8);
    for (int c = 0; c < d->info.channels; c++) {
        int b = fetch_byte(d, byte_offset(d, c, byte_idx));
        if (b < 0) return -1;
        int bit = d->msb_first ? (b >> (7 - bit_idx)) & 1 : (b >> bit_idx) & 1;
        d->hist[c][d->hist_pos] = bit ? 1.0f : -1.0f;
    }
    d->hist_pos = (d->hist_pos + 1) % d->taps;
    d->bit_pos++;
    return 0;
}

static float fir_out(const NvDsd *d, int c) {
    /* coef[0] is oldest; hist ring oldest is at hist_pos. */
    double acc = 0;
    for (int i = 0; i < d->taps; i++)
        acc += (double)d->coef[i] * d->hist[c][(d->hist_pos + i) % d->taps];
    return (float)(acc * 0.5);                                  /* DSD 0 dB = 50% modulation */
}

/* Produce one PCM frame into out (out_channels * 3 bytes). 1 ok, 0 end. */
static int next_frame(NvDsd *d, uint8_t *out) {
    if (d->info.total_frames > 0 && d->frame_pos >= d->info.total_frames) return 0;
    for (int i = 0; i < d->decim; i++)
        if (feed_bit(d) != 0) {
            /* pad the tail with silence bits (alternating) so the FIR drains cleanly */
            for (int c = 0; c < d->info.channels; c++)
                d->hist[c][d->hist_pos] = (d->bit_pos & 1) ? 1.0f : -1.0f;
            d->hist_pos = (d->hist_pos + 1) % d->taps;
            d->bit_pos++;
            if (d->frame_pos >= d->info.total_frames) return 0;
        }
    for (int c = 0; c < d->info.channels; c++) {
        float x = fir_out(d, c);
        if (x > 1.0f) x = 1.0f; else if (x < -1.0f) x = -1.0f;
        int32_t v = (int32_t)lrintf(x * 8388607.0f);
        out[c * 3] = v & 0xFF;
        out[c * 3 + 1] = (v >> 8) & 0xFF;
        out[c * 3 + 2] = (v >> 16) & 0xFF;
    }
    d->frame_pos++;
    return 1;
}

int nv_dsd_read(NvDsd *d, uint8_t *buf, int len) {
    if (!d || !buf || len <= 0) return -1;
    if (!d->info.supported) return -2;                          /* DST / multichannel: FFmpeg fallback */
    int ba = d->info.out_channels * 3;
    int done = 0;
    while (done + ba <= len) {
        if (!next_frame(d, buf + done)) break;
        done += ba;
    }
    return done;
}

int nv_dsd_seek(NvDsd *d, int64_t frame) {
    if (!d || !d->info.supported || frame < 0) return -1;
    if (d->info.total_frames > 0 && frame > d->info.total_frames) frame = d->info.total_frames;
    /* Pre-roll: start the FIR one window early and discard, so no click at the seek point. */
    int64_t preroll = d->taps / d->decim + 1;
    int64_t start = frame > preroll ? frame - preroll : 0;
    for (int c = 0; c < MAX_CH; c++) memset(d->hist[c], 0, sizeof(float) * d->taps);
    d->hist_pos = 0;
    d->bit_pos = start * d->decim;
    d->frame_pos = start;
    d->inbuf_pos = -1;
    uint8_t tmp[MAX_CH * 3];
    while (d->frame_pos < frame)
        if (!next_frame(d, tmp)) break;
    return 0;
}
