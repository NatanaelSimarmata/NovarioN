/* NovarioN 1.22 (vc22) — libnvusb isochronous engine API (see nvusb_iso.c). */
#ifndef NVUSB_ISO_H
#define NVUSB_ISO_H
#include <pthread.h>
#include "nvusb_core.h"

typedef struct {
    int ep_out;        /* iso OUT data endpoint address */
    int max_packet;    /* bytes per packet incl. high-bandwidth multiplier */
    int interval_us;   /* 1000 * 2^(bInterval-1) full speed, 125 * 2^(bInterval-1) high speed */
    int hs;            /* 1 = high speed or faster */
    int fb_ep;         /* explicit feedback IN endpoint number (0 = none: adaptive / synchronous / implicit) */
    int fb_max;        /* feedback wMaxPacketSize (3 or 4) */
    int rate;          /* sample rate set on the DAC */
    nv_fmt fmt;
    int ring_ms, prime_ms;
    int dop;           /* 1 = ring carries DoP frames (nv_write_dop) */
} nv_params;

typedef struct nv_dev nv_dev;

nv_dev *nv_open(int fd);
int nv_speed(nv_dev *d);
int nv_start(nv_dev *d, const nv_params *p);   /* 0 or -errno */
int nv_write(nv_dev *d, const uint8_t *in, int len, int wait_ms);   /* bytes consumed (may be < len), -errno when the stream died */
int nv_write_dop(nv_dev *d, const uint8_t *dsd, int len, int wait_ms);
void nv_pause(nv_dev *d, int paused);
void nv_flush(nv_dev *d);
int nv_drain(nv_dev *d, int wait_ms);          /* bytes left */
void nv_gain(nv_dev *d, int32_t q16);
int nv_stats(nv_dev *d, int32_t *out, int n);  /* err, underruns, fb_q16, fb_count, ring_ms, running */
void nv_stop(nv_dev *d);
void nv_close(nv_dev *d);
#endif
