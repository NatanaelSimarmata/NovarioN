


#include <stdint.h>

#include "FifoControllerIndirect.h"

namespace oboe {

FifoControllerIndirect::FifoControllerIndirect(uint32_t numFrames,
                                               std::atomic<uint64_t> *readCounterAddress,
                                               std::atomic<uint64_t> *writeCounterAddress)
        : FifoControllerBase(numFrames)
        , mReadCounterAddress(readCounterAddress)
        , mWriteCounterAddress(writeCounterAddress)
{
}

}
