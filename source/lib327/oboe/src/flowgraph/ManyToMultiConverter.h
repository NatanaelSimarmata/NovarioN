


#ifndef FLOWGRAPH_MANY_TO_MULTI_CONVERTER_H
#define FLOWGRAPH_MANY_TO_MULTI_CONVERTER_H

#include <unistd.h>
#include <sys/types.h>
#include <vector>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class ManyToMultiConverter : public flowgraph::FlowGraphNode {
public:
    explicit ManyToMultiConverter(int32_t channelCount);

    virtual ~ManyToMultiConverter() = default;

    int32_t onProcess(int numFrames) override;

    void setEnabled(bool ) {}

    std::vector<std::unique_ptr<flowgraph::FlowGraphPortFloatInput>> inputs;
    flowgraph::FlowGraphPortFloatOutput output;

    const char *getName() override {
        return "ManyToMultiConverter";
    }

private:
};

}

#endif
