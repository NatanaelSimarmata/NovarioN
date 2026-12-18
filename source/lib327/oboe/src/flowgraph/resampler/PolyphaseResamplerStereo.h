


#ifndef RESAMPLER_POLYPHASE_RESAMPLER_STEREO_H
#define RESAMPLER_POLYPHASE_RESAMPLER_STEREO_H

#include <sys/types.h>
#include <unistd.h>

#include "PolyphaseResampler.h"
#include "ResamplerDefinitions.h"

namespace RESAMPLER_OUTER_NAMESPACE::resampler {

class PolyphaseResamplerStereo : public PolyphaseResampler {
public:
    explicit PolyphaseResamplerStereo(const MultiChannelResampler::Builder &builder);

    virtual ~PolyphaseResamplerStereo() = default;

    void writeFrame(const float *frame) override;

    void readFrame(float *frame) override;
};

}

#endif
