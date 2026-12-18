# libnva3d.so — "Dol by Amura" › Audio 3D (NovarioN 1.23 vc23, C15)

`libnva3d.so` (lib149/so/<abi>/) is one shared library, statically linked from:

| Component | Version / commit | Licence | Licence file |
|---|---|---|---|
| NovarioN wrapper (`nva3d_*.cc/.h`, `build.sh`, `openal_build.sh`, `nva3d.map`) | 1.23 vc23 | GPL-3.0 (same as the app, a Metrolist fork) | — |
| Google Resonance Audio | master 4556a46afd4ffae092aa281bfd072eb0279d3a29 | Apache-2.0 | licenses/resonance-audio.LICENSE.txt |
| SADIE HRTF database (embedded in Resonance) | same | Apache-2.0 | licenses/SADIE.LICENSE.txt |
| Eigen (headers, compiled with `EIGEN_MPL2_ONLY`) | 3.4.0 | MPL-2.0 | licenses/eigen.COPYING.MPL2.txt |
| pffft (marton78) | e0bf595c98ded55cc457a371c1b29c8cab552628 | BSD-like (FFTPACK) | licenses/pffft.LICENSE.txt |
| OpenAL Soft | 1.24.3 | **LGPL-2.0-or-later** (static) | licenses/openal-soft.COPYING.LGPL.txt |
| Steam Audio (Valve) `libphonon.so` — engine "Amura", dlopen at runtime, NOT linked | 4.8.1 official SDK | Apache-2.0 | licenses/steam-audio.LICENSE.txt (+ ext/steam-audio-4.8.1/THIRDPARTY.md) |
| — fmt (bundled in OpenAL Soft) | 11.1.1 | MIT-style | licenses/fmt.LICENSE.txt |
| — OpenAL Soft BSD-3-Clause / pffft parts | 1.24.3 | BSD-3-Clause / FFTPACK | licenses/openal-soft.BSD-3Clause.txt, licenses/openal-soft.LICENSE-pffft.txt |

## LGPL source offer (OpenAL Soft)
OpenAL Soft is linked statically. To honour LGPL §6 the following are shipped with the GPL/LGPL source package:
- exact upstream tarballs in `src/` (sha256):
  - openal-soft-1.24.3.tar.gz `7e1fecdeb45e7f78722b776c5cf30bd33934b961d7fd2a11e0494e064cc631ce`
  - resonance-audio-4556a46a.tar.gz `ddd6d6a8bac4de8bff5ce11afed8d4e5df9598bdf6ae464f5028d14e915469d2`
  - eigen-3.4.0.tar.gz `8586084f71f9bde545ee7fa6d00288b264a2b7ac3607b974e54d13e7162c1c72`
  - pffft-marton78-e0bf595c.tar.gz `d80286fbbe128fcad14140d7c77e27d063c2388a898c130f7c2d63c25b55cdcd`
- all wrapper sources + `openal_build.sh` + `build.sh`, so anyone can rebuild/relink `libnva3d.so` with a modified OpenAL Soft
  (`bash openal_build.sh <abi>` then `bash build.sh <abi>`, NDK r27c). No OpenAL Soft source was modified.

## Credits text (Lisensi & kredit)
"Dol by Amura (Audio 3D) uses Google Resonance Audio (Apache-2.0, incl. SADIE HRTF), OpenAL Soft (LGPL-2.0-or-later, source available), Steam Audio 4.8.1 by Valve Corporation (Apache-2.0), Eigen (MPL-2.0), pffft (BSD-like) and fmt (MIT)."
