


#ifndef FLOWGRAPH_SINK_I24_H
#define FLOWGRAPH_SINK_I24_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class SinkI24 : public FlowGraphSink {
public:
    explicit SinkI24(int32_t channelCount);

    int32_t read(void *data, int32_t numFrames) override;

    const char *getName() override {
        return "SinkI24";
    }
};

}

#endif
