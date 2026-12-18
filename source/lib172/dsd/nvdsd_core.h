/* NovarioN 1.23 r20 task 5 — libnvdsd: NovarioN's own DSD/DST native decoder library.
 * Container parsing (DSF + DFF/DSDIFF) and uncompressed-DSD -> PCM24 decoding are implemented
 * here from the format specs (no FFmpeg code). DST-compressed streams are detected and reported
 * (codec = NV_DSD_CODEC_DST, supported = 0) so the caller falls back to FFmpeg honestly;
 * libnvdsd does NOT claim to decode DST frames itself. Multichannel (>2ch) also falls back.
 * Output matches libnvff's DSD conversion: PCM 24-bit at 176.4/192 kHz (88.2/96 below DSD64),
 * windowed-sinc low-pass decimation removing the ultrasonic shaped noise. */
#ifndef NV_DSD_CORE_H
#define NV_DSD_CORE_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    void *opaque;
    /* Read n bytes at pos; returns bytes read (0 = EOF, <0 = error). */
    int (*read_at)(void *opaque, int64_t pos, uint8_t *buf, int n);
    int64_t length; /* -1 unknown */
} NvDsdIo;

enum { NV_DSD_CODEC_NONE = 0, NV_DSD_CODEC_DSD = 1, NV_DSD_CODEC_DST = 2 };

typedef struct {
    int codec;          /* NV_DSD_CODEC_* */
    int supported;      /* 1 = libnvdsd decodes it natively, 0 = caller must fall back */
    int64_t dsd_rate;   /* 1-bit rate, e.g. 2822400 for DSD64 */
    int channels;
    int out_rate;       /* PCM output rate */
    int out_channels;   /* = channels (1..2 supported) */
    int out_bits;       /* 24 */
    int64_t total_frames; /* PCM frames, -1 unknown */
    int64_t duration_us;
} NvDsdInfo;

typedef struct NvDsd NvDsd;

/* Parse the container. Returns NULL when not DSF/DFF or malformed. A DST stream returns a
 * handle with info.supported == 0 (probe only; nv_dsd_read then returns -2). */
NvDsd *nv_dsd_open(const NvDsdIo *io);
const NvDsdInfo *nv_dsd_info(const NvDsd *d);
/* Read interleaved PCM24 little-endian bytes. Returns bytes, 0 = end, <0 = error. */
int nv_dsd_read(NvDsd *d, uint8_t *buf, int len);
/* Seek to PCM frame. Returns 0 ok, <0 error. */
int nv_dsd_seek(NvDsd *d, int64_t frame);
void nv_dsd_close(NvDsd *d);

#ifdef __cplusplus
}
#endif
#endif
