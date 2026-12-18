


#ifndef FLOWGRAPH_SOURCE_I32_H
#define FLOWGRAPH_SOURCE_I32_H

#include <stdint.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

class SourceI32 : public FlowGraphSourceBuffered {
public:
    explicit SourceI32(int32_t channelCount);
    ~SourceI32() override = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SourceI32";
    }
private:
    static constexpr float kScale = 1.0 / (1UL << 31);
};

}

#endif
