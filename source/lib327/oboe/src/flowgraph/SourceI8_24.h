


#ifndef FLOWGRAPH_SOURCE_I8_24_H
#define FLOWGRAPH_SOURCE_I8_24_H

#include <stdint.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

class SourceI8_24 : public FlowGraphSourceBuffered {
public:
    explicit SourceI8_24(int32_t channelCount);
    ~SourceI8_24() override = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SourceI8_24";
    }
private:
    static constexpr float kScale = 1.0 / (1UL << 23);
};

}

#endif
