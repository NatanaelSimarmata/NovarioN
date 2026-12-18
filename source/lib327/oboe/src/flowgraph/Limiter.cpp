


#include <algorithm>
#include <math.h>
#include <unistd.h>
#include "FlowGraphNode.h"
#include "Limiter.h"

using namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph;

Limiter::Limiter(int32_t channelCount)
        : FlowGraphFilter(channelCount) {
}

int32_t Limiter::onProcess(int32_t numFrames) {
    const float *inputBuffer = input.getBuffer();
    float *outputBuffer = output.getBuffer();

    int32_t numSamples = numFrames * output.getSamplesPerFrame();


    float lastValidOutput = mLastValidOutput;

    for (int32_t i = 0; i < numSamples; i++) {

        if (!isnan(*inputBuffer)) {
            lastValidOutput = processFloat(*inputBuffer);
        }
        inputBuffer++;
        *outputBuffer++ = lastValidOutput;
    }
    mLastValidOutput = lastValidOutput;

    return numFrames;
}

float Limiter::processFloat(float in)
{
    float in_abs = fabsf(in);
    if (in_abs <= 1) {
        return in;
    }
    float out;
    if (in_abs < kXWhenYis3Decibels) {
        out = (kPolynomialSplineA * in_abs + kPolynomialSplineB) * in_abs + kPolynomialSplineC;
    } else {
        out = M_SQRT2;
    }
    if (in < 0) {
        out = -out;
    }
    return out;
}
