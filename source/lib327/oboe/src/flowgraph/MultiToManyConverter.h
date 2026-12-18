


#ifndef FLOWGRAPH_MULTI_TO_MANY_CONVERTER_H
#define FLOWGRAPH_MULTI_TO_MANY_CONVERTER_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


    class MultiToManyConverter : public FlowGraphNode {
    public:
        explicit MultiToManyConverter(int32_t channelCount);

        virtual ~MultiToManyConverter();

        int32_t onProcess(int32_t numFrames) override;

        const char *getName() override {
            return "MultiToManyConverter";
        }

        std::vector<std::unique_ptr<flowgraph::FlowGraphPortFloatOutput>> outputs;
        flowgraph::FlowGraphPortFloatInput input;
    };

}

#endif
