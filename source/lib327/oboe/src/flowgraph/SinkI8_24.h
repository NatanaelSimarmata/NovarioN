


#ifndef FLOWGRAPH_SINK_I8_24_H
#define FLOWGRAPH_SINK_I8_24_H

#include <stdint.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {

    class SinkI8_24 : public FlowGraphSink {
    public:
        explicit SinkI8_24(int32_t channelCount);
        ~SinkI8_24() override = default;

        int32_t read(void *data, int32_t numFrames) override;

        const char *getName() override {
            return "SinkI8_24";
        }
    };

}

#endif
