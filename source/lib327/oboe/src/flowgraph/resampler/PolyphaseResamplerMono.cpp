


#include <cassert>
#include "PolyphaseResamplerMono.h"

using namespace RESAMPLER_OUTER_NAMESPACE::resampler;

#define MONO  1

PolyphaseResamplerMono::PolyphaseResamplerMono(const MultiChannelResampler::Builder &builder)
        : PolyphaseResampler(builder) {
    assert(builder.getChannelCount() == MONO);
}

void PolyphaseResamplerMono::writeFrame(const float *frame) {

    if (--mCursor < 0) {
        mCursor = getNumTaps() - 1;
    }
    float *dest = &mX[mCursor * MONO];
    const int offset = mNumTaps * MONO;

    const float sample =  frame[0];

    dest[0] = sample;
    dest[offset] = sample;
}

void PolyphaseResamplerMono::readFrame(float *frame) {

    float sum = 0.0;


    const float *coefficients = &mCoefficients[mCoefficientCursor];
    float *xFrame = &mX[mCursor * MONO];
    const int numLoops = mNumTaps >> 2;
    for (int i = 0; i < numLoops; i++) {

        sum += *xFrame++ * *coefficients++;
        sum += *xFrame++ * *coefficients++;
        sum += *xFrame++ * *coefficients++;
        sum += *xFrame++ * *coefficients++;
    }

    mCoefficientCursor = (mCoefficientCursor + mNumTaps) % mCoefficients.size();


    frame[0] = sum;
}
