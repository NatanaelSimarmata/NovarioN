// NovarioN 1.23 (vc23) C15 — Audio 3D engine 0: Google Resonance Audio (Apache-2.0).
// 4 sound objects rendered with 3rd-order ambisonics -> SADIE binaural decoder, light shoebox room (reflections + reverb).
#include "nva3d_core.h"
#include <math.h>
#include <string.h>
#include "api/resonance_audio_api.h"
#include "platforms/common/room_properties.h"
#include "platforms/common/room_effects_utils.h"

namespace nva3d {

using namespace vraudio;

class ResonanceEngine : public Engine {
public:
    explicit ResonanceEngine(int rate) : api(nullptr) {
        for (int i = 0; i < 4; i++) id[i] = -1;
        api = CreateResonanceAudioApi(2, B, rate);
        if (!api) return;
        const Layout& L = layout();
        for (int i = 0; i < 4; i++) {
            id[i] = api->CreateSoundObjectSource(RenderingMode::kBinauralHighQuality);
            if (id[i] < 0) { good = false; return; }
            float az = L.az[i] * (float)M_PI / 180.f, el = L.el[i] * (float)M_PI / 180.f, d = L.dist[i];
            // Resonance world: -z forward, +x right, +y up (see SphericalAngle::FromWorldPosition)
            api->SetSourcePosition(id[i], d * sinf(az) * cosf(el), d * sinf(el), -d * cosf(az) * cosf(el));
            api->SetSourceDistanceModel(id[i], DistanceRolloffModel::kNone, 0.f, 0.f);
            api->SetSourceDistanceAttenuation(id[i], 1.f);
            api->SetSourceVolume(id[i], 1.f);
            api->SetSoundObjectNearFieldEffectGain(id[i], 0.f);
            api->SetSoundObjectSpread(id[i], i < 2 ? 20.f : 60.f);
            api->SetSourceRoomEffectsGain(id[i], i < 2 ? 0.35f : 0.5f);
        }
        // light living-room sized space: wood + curtains, short tail
        RoomProperties rp;
        rp.dimensions[0] = 5.0f; rp.dimensions[1] = 3.0f; rp.dimensions[2] = 6.0f;
        rp.material_names[0] = MaterialName::kWoodPanel;
        rp.material_names[1] = MaterialName::kWoodPanel;
        rp.material_names[2] = MaterialName::kParquetOnConcrete;
        rp.material_names[3] = MaterialName::kAcousticCeilingTiles;
        rp.material_names[4] = MaterialName::kCurtainHeavy;
        rp.material_names[5] = MaterialName::kWoodPanel;
        rp.reflection_scalar = 0.55f;
        rp.reverb_gain = 0.30f;
        rp.reverb_time = 0.70f;
        rp.reverb_brightness = -0.1f;
        api->SetReflectionProperties(ComputeReflectionProperties(rp));
        api->SetReverbProperties(ComputeReverbProperties(rp));
        api->EnableRoomEffects(true);
        api->SetMasterVolume(1.f);
        good = true;
    }
    ~ResonanceEngine() override {
        if (api) { for (int i = 0; i < 4; i++) if (id[i] >= 0) api->DestroySource(id[i]); delete api; }
    }
    bool ok() const override { return api && good; }
    void block(const float* const* in, float* outL, float* outR) override {
        for (int i = 0; i < 4; i++) { const float* p = in[i]; api->SetPlanarBuffer(id[i], &p, 1, B); }
        float* o[2] = { outL, outR };
        if (!api->FillPlanarOutputBuffer(2, B, o)) { memset(outL, 0, sizeof(float) * B); memset(outR, 0, sizeof(float) * B); }
    }
    int status() const override { return ok() ? 1 : 0; }
private:
    ResonanceAudioApi* api;
    SourceId id[4];
    bool good = false;
};

Engine* makeResonance(int rate) { return new (std::nothrow) ResonanceEngine(rate); }

}  // namespace nva3d
