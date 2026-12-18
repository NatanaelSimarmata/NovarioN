


#ifndef FLOWGRAPH_MONO_TO_MULTI_CONVERTER_H
#define FLOWGRAPH_MONO_TO_MULTI_CONVERTER_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


class MonoToMultiConverter : public FlowGraphNode {
public:
    explicit MonoToMultiConverter(int32_t outputChannelCount);

    virtual ~MonoToMultiConverter() = default;

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "MonoToMultiConverter";
    }

    FlowGraphPortFloatInput input;
    FlowGraphPortFloatOutput output;
};

}

#endif
