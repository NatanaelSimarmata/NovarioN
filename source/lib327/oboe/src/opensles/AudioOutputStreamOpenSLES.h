


#ifndef AUDIO_OUTPUT_STREAM_OPENSL_ES_H_
#define AUDIO_OUTPUT_STREAM_OPENSL_ES_H_


#include "oboe/Oboe.h"
#include "EngineOpenSLES.h"
#include "AudioStreamOpenSLES.h"

namespace oboe {


class AudioOutputStreamOpenSLES : public AudioStreamOpenSLES {
public:
    AudioOutputStreamOpenSLES();
    explicit AudioOutputStreamOpenSLES(const AudioStreamBuilder &builder);

    virtual ~AudioOutputStreamOpenSLES() = default;

    Result open() override;
    Result close() override;

    Result requestStart() override;
    Result requestPause() override;
    Result requestFlush() override;
    Result requestStop() override;

protected:
    Result requestPause_l();

    void setFramesRead(int64_t framesRead);

    Result updateServiceFrameCounter() override;

    void updateFramesRead() override;

private:

    SLuint32 channelCountToChannelMask(int chanCount) const;

    Result onAfterDestroy() override;

    Result requestFlush_l();

    Result requestStop_l();


    Result setPlayState_l(SLuint32 newState);

    SLPlayItf      mPlayInterface = nullptr;

};

}

#endif
