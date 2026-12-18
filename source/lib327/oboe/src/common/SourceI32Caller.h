


#ifndef OBOE_SOURCE_I32_CALLER_H
#define OBOE_SOURCE_I32_CALLER_H

#include <memory.h>
#include <unistd.h>
#include <sys/types.h>

#include "flowgraph/FlowGraphNode.h"
#include "AudioSourceCaller.h"
#include "FixedBlockReader.h"

namespace oboe {


class SourceI32Caller : public AudioSourceCaller {
public:
    SourceI32Caller(int32_t channelCount, int32_t framesPerCallback)
    : AudioSourceCaller(channelCount, framesPerCallback, sizeof(int32_t)) {
        mConversionBuffer = std::make_unique<int32_t[]>(static_cast<size_t>(channelCount)
                * static_cast<size_t>(output.getFramesPerBuffer()));
    }

    int32_t onProcess(int32_t numFrames) override;

    const char *getName() override {
        return "SourceI32Caller";
    }

private:
    std::unique_ptr<int32_t[]>  mConversionBuffer;
    static constexpr float kScale = 1.0 / (1UL << 31);
};

}
#endif
