


#ifndef FLOWGRAPH_SINK_FLOAT_H
#define FLOWGRAPH_SINK_FLOAT_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class SinkFloat : public FlowGraphSink {
public:
    explicit SinkFloat(int32_t channelCount);
    ~SinkFloat() override = default;

    int32_t read(void *data, int32_t numFrames) override;

    const char *getName() override {
        return "SinkFloat";
    }
};

}

#endif
