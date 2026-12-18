


#ifndef RESAMPLER_POLYPHASE_RESAMPLER_H
#define RESAMPLER_POLYPHASE_RESAMPLER_H

#include <memory>
#include <vector>
#include <sys/types.h>
#include <unistd.h>

#include "MultiChannelResampler.h"
#include "ResamplerDefinitions.h"

namespace RESAMPLER_OUTER_NAMESPACE::resampler {


class PolyphaseResampler : public MultiChannelResampler {
public:


    explicit PolyphaseResampler(const MultiChannelResampler::Builder &builder);

    virtual ~PolyphaseResampler() = default;

    void readFrame(float *frame) override;

protected:

    int32_t                mCoefficientCursor = 0;

};

}

#endif
