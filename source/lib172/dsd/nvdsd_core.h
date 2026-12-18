


#ifndef NV_DSD_CORE_H
#define NV_DSD_CORE_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    void *opaque;

    int (*read_at)(void *opaque, int64_t pos, uint8_t *buf, int n);
    int64_t length;
} NvDsdIo;

enum { NV_DSD_CODEC_NONE = 0, NV_DSD_CODEC_DSD = 1, NV_DSD_CODEC_DST = 2 };

typedef struct {
    int codec;
    int supported;
    int64_t dsd_rate;
    int channels;
    int out_rate;
    int out_channels;
    int out_bits;
    int64_t total_frames;
    int64_t duration_us;
} NvDsdInfo;

typedef struct NvDsd NvDsd;


NvDsd *nv_dsd_open(const NvDsdIo *io);
const NvDsdInfo *nv_dsd_info(const NvDsd *d);

int nv_dsd_read(NvDsd *d, uint8_t *buf, int len);

int nv_dsd_seek(NvDsd *d, int64_t frame);
void nv_dsd_close(NvDsd *d);

#ifdef __cplusplus
}
#endif
#endif
