


#include <unistd.h>
#include "FlowGraphNode.h"
#include "MultiToMonoConverter.h"

using namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph;

MultiToMonoConverter::MultiToMonoConverter(int32_t inputChannelCount)
        : input(*this, inputChannelCount)
        , output(*this, 1) {
}

MultiToMonoConverter::~MultiToMonoConverter() = default;

int32_t MultiToMonoConverter::onProcess(int32_t numFrames) {
    const float *inputBuffer = input.getBuffer();
    float *outputBuffer = output.getBuffer();
    int32_t channelCount = input.getSamplesPerFrame();
    for (int i = 0; i < numFrames; i++) {

        *outputBuffer++ = *inputBuffer;
        inputBuffer += channelCount;
    }
    return numFrames;
}

