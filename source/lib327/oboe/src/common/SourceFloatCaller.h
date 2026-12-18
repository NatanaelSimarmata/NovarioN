


#ifndef OBOE_SOURCE_FLOAT_CALLER_H
#define OBOE_SOURCE_FLOAT_CALLER_H

#include <unistd.h>
#include <sys/types.h>

#include "flowgraph/FlowGraphNode.h"
#include "AudioSourceCaller.h"
#include "FixedBlockReader.h"

namespace oboe {


class SourceFloatCaller : public AudioSourceCaller {
public:
    SourceFloatCaller(int32_t channelCount, int32_t framesPerCallback)
    : AudioSourceCaller(channelCount, framesPerCallback, (int32_t)sizeof(float)) {}

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SourceFloatCaller";
    }
};

}
#endif
