


#ifndef RESAMPLER_INTEGER_RATIO_H
#define RESAMPLER_INTEGER_RATIO_H

#include <sys/types.h>

#include "ResamplerDefinitions.h"

namespace RESAMPLER_OUTER_NAMESPACE::resampler {


class IntegerRatio {
public:
    IntegerRatio(int32_t numerator, int32_t denominator)
            : mNumerator(numerator), mDenominator(denominator) {}


    void reduce();

    int32_t getNumerator() {
        return mNumerator;
    }

    int32_t getDenominator() {
        return mDenominator;
    }

private:
    int32_t mNumerator;
    int32_t mDenominator;
};

}

#endif
