


#ifndef RESAMPLER_HYPERBOLIC_COSINE_WINDOW_H
#define RESAMPLER_HYPERBOLIC_COSINE_WINDOW_H

#include <math.h>

#include "ResamplerDefinitions.h"

namespace RESAMPLER_OUTER_NAMESPACE::resampler {


class HyperbolicCosineWindow {
public:
    HyperbolicCosineWindow() {
        setStopBandAttenuation(60);
    }


    double setStopBandAttenuation(double attenuation) {
        double alpha = ((-325.1e-6 * attenuation + 0.1677) * attenuation) - 3.149;
        setAlpha(alpha);
        return alpha;
    }

    void setAlpha(double alpha) {
        mAlpha = alpha;
        mInverseCoshAlpha = 1.0 / cosh(alpha);
    }


    double operator()(double x) {
        double x2 = x * x;
        if (x2 >= 1.0) return 0.0;
        double w = mAlpha * sqrt(1.0 - x2);
        return cosh(w) * mInverseCoshAlpha;
    }

private:
    double mAlpha = 0.0;
    double mInverseCoshAlpha = 1.0;
};

}

#endif
