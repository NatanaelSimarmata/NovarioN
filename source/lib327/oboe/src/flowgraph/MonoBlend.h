


#ifndef FLOWGRAPH_MONO_BLEND_H
#define FLOWGRAPH_MONO_BLEND_H

#include <sys/types.h>
#include <unistd.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class MonoBlend : public FlowGraphFilter {
public:
    explicit MonoBlend(int32_t channelCount);

    virtual ~MonoBlend() = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "MonoBlend";
    }
private:
    const float mInvChannelCount;
};

}

#endif
