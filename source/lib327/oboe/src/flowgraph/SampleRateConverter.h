


#ifndef FLOWGRAPH_SAMPLE_RATE_CONVERTER_H
#define FLOWGRAPH_SAMPLE_RATE_CONVERTER_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"
#include "resampler/MultiChannelResampler.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

class SampleRateConverter : public FlowGraphFilter {
public:
    explicit SampleRateConverter(int32_t channelCount,
                                 resampler::MultiChannelResampler &mResampler);

    virtual ~SampleRateConverter() = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SampleRateConverter";
    }

    void reset() override;

private:


    bool isInputAvailable();


    const float *getNextInputFrame();

    resampler::MultiChannelResampler &mResampler;

    int32_t mInputCursor = 0;
    int32_t mNumValidInputFrames = 0;


    int64_t mInputCallCount = kInitialCallCount;

};

}

#endif
