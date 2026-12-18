


#ifndef FLOWGRAPH_RAMP_LINEAR_H
#define FLOWGRAPH_RAMP_LINEAR_H

#include <atomic>
#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class RampLinear : public FlowGraphFilter {
public:
    explicit RampLinear(int32_t channelCount);

    virtual ~RampLinear() = default;

    int32_t onProcess(int32_t numFrames) override;


    void setLengthInFrames(int32_t frames);

    int32_t getLengthInFrames() const {
        return mLengthInFrames;
    }


    void setTarget(float target);

    float getTarget() const {
        return mTarget.load();
    }


    void forceCurrent(float level) {
        mLevelFrom = level;
        mLevelTo = level;
    }

    const char *getName() override {
        return "RampLinear";
    }

private:

    float interpolateCurrent();

    std::atomic<float>  mTarget;

    int32_t             mLengthInFrames  = 48000.0f / 100.0f ;
    int32_t             mRemaining       = 0;
    float               mScaler          = 0.0f;
    float               mLevelFrom       = 0.0f;
    float               mLevelTo         = 0.0f;
};

}

#endif
