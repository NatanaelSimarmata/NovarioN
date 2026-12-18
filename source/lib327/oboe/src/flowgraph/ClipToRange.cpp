


#include <algorithm>
#include <unistd.h>
#include "FlowGraphNode.h"
#include "ClipToRange.h"

using namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph;

ClipToRange::ClipToRange(int32_t channelCount)
        : FlowGraphFilter(channelCount) {
}

int32_t ClipToRange::onProcess(int32_t numFrames) {
    const float *inputBuffer = input.getBuffer();
    float *outputBuffer = output.getBuffer();

    int32_t numSamples = numFrames * output.getSamplesPerFrame();
    for (int32_t i = 0; i < numSamples; i++) {
        *outputBuffer++ = std::min(mMaximum, std::max(mMinimum, *inputBuffer++));
    }

    return numFrames;
}
