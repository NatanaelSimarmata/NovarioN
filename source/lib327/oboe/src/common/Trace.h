


#ifndef OBOE_TRACE_H
#define OBOE_TRACE_H

#include <cstdint>

namespace oboe {


class Trace {

public:
    static Trace &getInstance() {
        static Trace instance;
        return instance;
    }


    bool isEnabled() const;


    void beginSection(const char *format, ...);


    void endSection() const;


    void setCounter(const char *counterName, int64_t counterValue) const;

private:
    Trace();

    void *(*ATrace_beginSection)(const char *sectionName) = nullptr;

    void *(*ATrace_endSection)() = nullptr;

    void *(*ATrace_setCounter)(const char *counterName, int64_t counterValue) = nullptr;

    bool *(*ATrace_isEnabled)(void) = nullptr;
};

}
#endif
