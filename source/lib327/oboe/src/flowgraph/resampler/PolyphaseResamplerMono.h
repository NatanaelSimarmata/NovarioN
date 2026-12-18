


#ifndef RESAMPLER_POLYPHASE_RESAMPLER_MONO_H
#define RESAMPLER_POLYPHASE_RESAMPLER_MONO_H

#include <sys/types.h>
#include <unistd.h>

#include "PolyphaseResampler.h"
#include "ResamplerDefinitions.h"

namespace RESAMPLER_OUTER_NAMESPACE::resampler {

class PolyphaseResamplerMono : public PolyphaseResampler {
public:
    explicit PolyphaseResamplerMono(const MultiChannelResampler::Builder &builder);

    virtual ~PolyphaseResamplerMono() = default;

    void writeFrame(const float *frame) override;

    void readFrame(float *frame) override;
};

}

#endif
