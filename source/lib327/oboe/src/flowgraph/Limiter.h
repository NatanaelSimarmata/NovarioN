


#ifndef FLOWGRAPH_LIMITER_H
#define FLOWGRAPH_LIMITER_H

#include <atomic>
#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

class Limiter : public FlowGraphFilter {
public:
    explicit Limiter(int32_t channelCount);

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "Limiter";
    }

private:


    static constexpr float kPolynomialSplineA = -0.6035533905;
    static constexpr float kPolynomialSplineB = 2.2071067811;
    static constexpr float kPolynomialSplineC = -0.6035533905;
    static constexpr float kXWhenYis3Decibels = 1.8284271247;


    float processFloat(float in);


    float mLastValidOutput = 0.0f;
};

}

#endif
