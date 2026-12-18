


#include <unistd.h>

#include "MonoBlend.h"

using namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph;

MonoBlend::MonoBlend(int32_t channelCount)
        : FlowGraphFilter(channelCount)
        , mInvChannelCount(1. / channelCount)
{
}

int32_t MonoBlend::onProcess(int32_t numFrames) {
    int32_t channelCount = output.getSamplesPerFrame();
    const float *inputBuffer = input.getBuffer();
    float *outputBuffer = output.getBuffer();

    for (size_t i = 0; i < numFrames; ++i) {
        float accum = 0;
        for (size_t j = 0; j < channelCount; ++j) {
            accum += *inputBuffer++;
        }
        accum *= mInvChannelCount;
        for (size_t j = 0; j < channelCount; ++j) {
            *outputBuffer++ = accum;
        }
    }

    return numFrames;
}
