NovarioN optional AI vocal removal - NOT inside the APK.
The AI models are downloaded only on request (Settings > Storage > AI tools) from the GitHub pre-releases "nvai-pack-2"
(and the older "nvai-pack-1") of NatanaelSimarmata/NovarioN, stored in app-private storage, SHA-256 checked, and can be deleted again.
- SCNet (fast, default) and SCNet-large (balanced): Tong et al., "SCNet: Sparse Compression Network for Music Source Separation",
  ICASSP 2024, https://github.com/starrytong/SCNet, MIT License (LICENSE-scnet.txt); weights MIT per the author (starrytong/SCNet#35).
  int8 ONNX exports by audiojs (https://huggingface.co/audiojs/scnet, https://huggingface.co/audiojs/scnet-large, MIT).
- Mel-Band RoFormer vocals (best, slower): weights by Kimberley Jensen (https://huggingface.co/KimberleyJSN/melbandroformer, MIT).
  ONNX export by audiojs (https://huggingface.co/audiojs/mel-roformer, MIT; LICENSE-mel-roformer.txt is downloaded with the model).
  The int8 quantization was made for NovarioN from that export.
- "Combine" (Gabungkan) mode runs the downloaded models one after another and combines their results per frequency bin.
- Runtime: ONNX Runtime 1.32.0 for Android (com.microsoft.onnxruntime:onnxruntime-android), MIT License
  (LICENSE-onnxruntime.txt, ThirdPartyNotices-onnxruntime.txt).
