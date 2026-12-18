


#include <stdint.h>

#include "FifoController.h"

namespace oboe {

FifoController::FifoController(uint32_t numFrames)
        : FifoControllerBase(numFrames)
{
    setReadCounter(0);
    setWriteCounter(0);
}

}
