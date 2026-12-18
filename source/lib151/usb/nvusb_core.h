


#ifndef NVUSB_CORE_H
#define NVUSB_CORE_H
#include <stdint.h>
#include <stddef.h>


#define NV_ENC_16    2
#define NV_ENC_FLOAT 4
#define NV_ENC_24    21
#define NV_ENC_32    22

typedef struct {
    int dac_ch;
    int subslot;
    int bits;
    int src_enc;
    int src_ch;
    int32_t gain_q16;
} nv_fmt;

int nv_src_bytes(int enc);
int nv_frame_bytes_out(const nv_fmt *f);

size_t nv_pack(const nv_fmt *f, const uint8_t *in, size_t frames, uint8_t *out);


size_t nv_dop_pack(const uint8_t *dsd, size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out);

size_t nv_dop_silence(size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out);


uint32_t nv_fb_parse(const uint8_t *p, int len, int hs, uint32_t nominal_q16, int *shift);


typedef struct { uint32_t fpp_q16; uint32_t acc; uint32_t max_frames; } nv_sched;
void nv_sched_init(nv_sched *s, int rate, int interval_us, uint32_t max_frames);
uint32_t nv_sched_next(nv_sched *s);

uint32_t nv_nominal_q16(int rate, int hs);


typedef struct { uint8_t *buf; size_t cap, rd, wr, fill; } nv_ring;
int nv_ring_init(nv_ring *r, size_t cap);
void nv_ring_free(nv_ring *r);
size_t nv_ring_write(nv_ring *r, const uint8_t *p, size_t n);
size_t nv_ring_read(nv_ring *r, uint8_t *p, size_t n);
void nv_ring_clear(nv_ring *r);

#endif
