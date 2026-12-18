/* NovarioN 1.22 (vc22) — libnvusb: NovarioN's own USB Audio Class 1/2 output driver (no root, no libusb).
 * nvusb_core.*: pure, platform-independent parts (sample packing, DoP, feedback parsing, packet scheduler, byte ring).
 * Host-testable (lib151/usb/host_test.c). Licence: same as NovarioN (GPL-3.0, Metrolist fork); written from scratch. */
#ifndef NVUSB_CORE_H
#define NVUSB_CORE_H
#include <stdint.h>
#include <stddef.h>

/* media3 C.ENCODING_* values used by the player chain */
#define NV_ENC_16    2
#define NV_ENC_FLOAT 4
#define NV_ENC_24    21
#define NV_ENC_32    22

typedef struct {
    int dac_ch;        /* channels in the DAC alt setting (bNrChannels) */
    int subslot;       /* bytes per sample slot: 2, 3 or 4 */
    int bits;          /* bBitResolution (valid bits, left-justified) */
    int src_enc;       /* NV_ENC_* of the incoming PCM */
    int src_ch;        /* channels of the incoming PCM */
    int32_t gain_q16;  /* 65536 = unity (bit-perfect); lower = software volume (only when the DAC has no volume control) */
} nv_fmt;

int nv_src_bytes(int enc);                 /* bytes per incoming sample, 0 = unsupported */
int nv_frame_bytes_out(const nv_fmt *f);   /* dac_ch * subslot */
/* Converts up to max_frames incoming frames to DAC slots. Returns frames converted. */
size_t nv_pack(const nv_fmt *f, const uint8_t *in, size_t frames, uint8_t *out);

/* DoP (DSD over PCM, v1.1): in = interleaved DSD bytes, 2 bytes per channel per frame (first byte = older bits, MSB first).
 * Writes 24-bit DoP samples left-justified in subslot (3 or 4). *marker toggles 0x05 / 0xFA per frame. Returns out bytes. */
size_t nv_dop_pack(const uint8_t *dsd, size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out);
/* DoP silence (0x69 idle pattern) for frames */
size_t nv_dop_silence(size_t frames, int ch, int subslot, uint8_t *marker, uint8_t *out);

/* Explicit feedback value -> Q16.16 frames per (micro)frame. hs = high speed (16.16, 4 bytes) else full speed (10.14, 3 bytes).
 * nominal_q16 = expected frames per (micro)frame in Q16.16. Like Linux snd-usb-audio it auto-detects devices that use the other
 * format (bit shift) and rejects values off by more than 1/8 after that. Returns 0 if invalid. *shift keeps the detected shift. */
uint32_t nv_fb_parse(const uint8_t *p, int len, int hs, uint32_t nominal_q16, int *shift);

/* Packet scheduler: fractional frames per packet with a Q16 accumulator. */
typedef struct { uint32_t fpp_q16; uint32_t acc; uint32_t max_frames; } nv_sched;
void nv_sched_init(nv_sched *s, int rate, int interval_us, uint32_t max_frames);
uint32_t nv_sched_next(nv_sched *s);
/* nominal frames per (micro)frame, Q16.16 */
uint32_t nv_nominal_q16(int rate, int hs);

/* single-producer / single-consumer byte ring (caller provides locking) */
typedef struct { uint8_t *buf; size_t cap, rd, wr, fill; } nv_ring;
int nv_ring_init(nv_ring *r, size_t cap);
void nv_ring_free(nv_ring *r);
size_t nv_ring_write(nv_ring *r, const uint8_t *p, size_t n);
size_t nv_ring_read(nv_ring *r, uint8_t *p, size_t n);
void nv_ring_clear(nv_ring *r);

#endif
