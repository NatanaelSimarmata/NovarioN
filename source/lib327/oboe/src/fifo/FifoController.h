


#ifndef NATIVEOBOE_FIFOCONTROLLER_H
#define NATIVEOBOE_FIFOCONTROLLER_H

#include <atomic>
#include <stdint.h>

#include "oboe/FifoControllerBase.h"

namespace oboe {


class FifoController : public FifoControllerBase
{
public:
    FifoController(uint32_t bufferSize);
    virtual ~FifoController() = default;

    virtual uint64_t getReadCounter() const override {
        return mReadCounter.load(std::memory_order_acquire);
    }
    virtual void setReadCounter(uint64_t n) override {
        mReadCounter.store(n, std::memory_order_release);
    }
    virtual void incrementReadCounter(uint64_t n) override {
        mReadCounter.fetch_add(n, std::memory_order_acq_rel);
    }
    virtual uint64_t getWriteCounter() const override {
        return mWriteCounter.load(std::memory_order_acquire);
    }
    virtual void setWriteCounter(uint64_t n) override {
        mWriteCounter.store(n, std::memory_order_release);
    }
    virtual void incrementWriteCounter(uint64_t n) override {
        mWriteCounter.fetch_add(n, std::memory_order_acq_rel);
    }

private:
    std::atomic<uint64_t> mReadCounter{};
    std::atomic<uint64_t> mWriteCounter{};
};

}

#endif
