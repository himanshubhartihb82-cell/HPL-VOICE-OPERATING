# HPL VOICE OPERATING

Your Voice. Your Phone. Your Control.  (`com.hpl.voiceoperating`, Android 8.0+)

## APK कैसे बनाएँ (GitHub से)

**तरीका 1: सिर्फ ZIP upload (फोन से भी हो सकता है)**
1. github.com पर नया repository बनाएँ।
2. `Add file → Upload files` से `HPL-Voice-Operating.zip` upload करके Commit करें।
3. `Add file → Create new file`, नाम लिखें `.github/workflows/build.yml`, उसमें `build.yml` का पूरा text paste करके Commit करें।
4. `Actions` tab → `Build APK` → हरा ✓ आने तक रुकें।
5. उसी run में नीचे `Artifacts → HPL-debug-apk` download करें, unzip करके APK install करें।

**तरीका 2:** ZIP को कंप्यूटर पर खोलकर पूरा folder (`.github` सहित) push करें।

**Android Studio:** पहले `bash scripts/download_models.sh` चलाएँ, फिर project खोलें।

Build लाल ✗ हो जाए तो fail हुए step का error copy करके भेजें।

## पहली बार setup
1. Microphone, Notifications और **Display over other apps** दें (इसके बिना background से apps नहीं खुलेंगे)।
2. Back/Home/Scroll चाहिए तो Accessibility चालू करें। Switch धूसर हो तो: App info → ⋮ → Allow restricted settings।
3. फोन की battery settings में इस app को "Unrestricted" रखें।
4. Google app (speech recognition) और Hindi Text-to-Speech voice installed रखें।
5. 'हिमांशु' बोलिए।

## सीमाएँ
- WhatsApp/SMS में message तैयार होता है, Send आपको दबाना होता है।
- PIN/Pattern lock bypass नहीं होता। Lock होने पर सिर्फ समय, battery, torch, volume, DND।
- Voice से शुरू की गई video बिना sound के बनती है, ताकि "recording बंद करो" सुना जा सके।
- Voice verification पूरी सुरक्षा नहीं है।
- GitHub का हर नया build अलग debug key से sign होता है: update से पहले पुराना app uninstall करें,
  या `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` से अपनी release key दें।

## Specification से अंतर
- Settings के लिए Room की जगह SharedPreferences।
- AndroidX Security की जगह सीधे Android Keystore (AES-GCM)।
- WorkManager की जरूरत नहीं पड़ी, इसलिए शामिल नहीं।
- Media permissions नहीं माँगी जातीं; Gallery system app में खुलती है।

## Test checklist (असली फोन पर)
Install, permissions, 'हिमांशु', Hindi/English/Hinglish commands, continuous mode, Stop, apps खोलना,
volume, brightness, torch, camera, call/message confirmation, voice enrollment और दूसरे व्यक्ति की आवाज़,
custom command, mode, lock screen, कुछ घंटे background और battery।
