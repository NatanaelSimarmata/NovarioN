


#ifndef FLOWGRAPH_MULTI_TO_MONO_CONVERTER_H
#define FLOWGRAPH_MULTI_TO_MONO_CONVERTER_H

#include <unistd.h>
#include <sys/types.h>

#include "FlowGraphNode.h"

namespace FLOWGRAPH_OUTER_NAMESPACE::flowgraph {


    class MultiToMonoConverter : public FlowGraphNode {
    public:
        explicit MultiToMonoConverter(int32_t inputChannelCount);

        virtual ~MultiToMonoConverter();

        int32_t onProcess(int32_t numFrames) override;

        const char *getName() override {
            return "MultiToMonoConverter";
        }

        FlowGraphPortFloatInput input;
        FlowGraphPortFloatOutput output;
    };

}

#endif
