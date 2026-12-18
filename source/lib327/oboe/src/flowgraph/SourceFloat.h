


#ifndef FLOWGRAPH_SOURCE_FLOAT_H
#define FLOWGRAPH_SOURCE_FLOAT_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class SourceFloat : public FlowGraphSourceBuffered {
public:
    explicit SourceFloat(int32_t channelCount);
    ~SourceFloat() override = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SourceFloat";
    }
};

}

#endif
