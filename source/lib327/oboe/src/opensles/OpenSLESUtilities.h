


#ifndef OBOE_OPENSLES_OPENSLESUTILITIES_H
#define OBOE_OPENSLES_OPENSLESUTILITIES_H

#include <SLES/OpenSLES_Android.h>
#include "oboe/Oboe.h"

namespace oboe {

const char *getSLErrStr(SLresult code);


SLAndroidDataFormat_PCM_EX OpenSLES_createExtendedFormat(SLDataFormat_PCM format,
                                                         SLuint32 representation);

SLuint32 OpenSLES_ConvertFormatToRepresentation(AudioFormat format);

}

#endif
