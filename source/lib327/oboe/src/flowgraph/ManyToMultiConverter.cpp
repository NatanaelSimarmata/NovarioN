


#include <unistd.h>

#include "ManyToMultiConverter.h"

using namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph;

ManyToMultiConverter::ManyToMultiConverter(int32_t channelCount)
        : inputs(channelCount)
        , output(*this, channelCount) {
    for (int i = 0; i < channelCount; i++) {
        inputs[i] = std::make_unique<FlowGraphPortFloatInput>(*this, 1);
    }
}

int32_t ManyToMultiConverter::onProcess(int32_t numFrames) {
    int32_t channelCount = output.getSamplesPerFrame();

    for (int ch = 0; ch < channelCount; ch++) {
        const float *inputBuffer = inputs[ch]->getBuffer();
        float *outputBuffer = output.getBuffer() + ch;

        for (int i = 0; i < numFrames; i++) {

            float sample = *inputBuffer++;
            *outputBuffer = sample;
            outputBuffer += channelCount;
        }
    }
    return numFrames;
}

