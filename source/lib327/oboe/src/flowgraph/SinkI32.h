


#ifndef FLOWGRAPH_SINK_I32_H
#define FLOWGRAPH_SINK_I32_H

#include <stdint.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

class SinkI32 : public FlowGraphSink {
public:
    explicit SinkI32(int32_t channelCount);
    ~SinkI32() override = default;

    int32_t read(void *data, int32_t numFrames) override;

    const char *getName() override {
        return "SinkI32";
    }
};

}

#endif
