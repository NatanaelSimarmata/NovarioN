
#ifndef NVUSB_ISO_H
#define NVUSB_ISO_H
#include <pthread.h>
#include "nvusb_core.h"

typedef struct {
    int ep_out;
    int max_packet;
    int interval_us;
    int hs;
    int fb_ep;
    int fb_max;
    int rate;
    nv_fmt fmt;
    int ring_ms, prime_ms;
    int dop;
} nv_params;

typedef struct nv_dev nv_dev;

nv_dev *nv_open(int fd);
int nv_speed(nv_dev *d);
int nv_start(nv_dev *d, const nv_params *p);
int nv_write(nv_dev *d, const uint8_t *in, int len, int wait_ms);
int nv_write_dop(nv_dev *d, const uint8_t *dsd, int len, int wait_ms);
void nv_pause(nv_dev *d, int paused);
void nv_flush(nv_dev *d);
int nv_drain(nv_dev *d, int wait_ms);
void nv_gain(nv_dev *d, int32_t q16);
int nv_stats(nv_dev *d, int32_t *out, int n);
void nv_stop(nv_dev *d);
void nv_close(nv_dev *d);
#endif
