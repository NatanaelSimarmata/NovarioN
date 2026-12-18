


#include "oboe/Version.h"

namespace oboe {


    char kVersionText[] = "OboeVersion" OBOE_VERSION_TEXT;

    const char * getVersionText(){
        return kVersionText;
    }
}
