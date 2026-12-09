package com.hpl.voiceoperating.i18n

/** All visible and spoken text. Column order matches [Strings.languages]. */
object Strings {
    val languages = listOf(
        "en" to "English", "hi" to "हिन्दी", "hinglish" to "Hinglish", "bn" to "বাংলা",
        "mr" to "मराठी", "gu" to "ગુજરાતી", "ta" to "தமிழ்", "te" to "తెలుగు"
    )

    private val table: Map<String, Array<String>> = mapOf(
        "home" to arrayOf("Home", "होम", "Home", "হোম", "होम", "હોમ", "முகப்பு", "హోమ్"),
        "commands" to arrayOf("My commands", "मेरे कमांड", "Mere commands", "আমার কমান্ড", "माझे कमांड", "મારા કમાન્ડ", "என் கட்டளைகள்", "నా కమాండ్‌లు"),
        "settings" to arrayOf("Settings", "सेटिंग्स", "Settings", "সেটিংস", "सेटिंग्ज", "સેટિંગ્સ", "அமைப்புகள்", "సెట్టింగ్‌లు"),
        "setup" to arrayOf("Permissions", "अनुमतियाँ", "Permissions", "অনুমতি", "परवानग्या", "પરવાનગીઓ", "அனுமதிகள்", "అనుమతులు"),
        "st_offline" to arrayOf("Off", "बंद है", "Band hai", "বন্ধ", "बंद", "બંધ", "அணைந்துள்ளது", "ఆఫ్"),
        "st_standby" to arrayOf("Say \"Himanshu\"", "\"हिमांशु\" बोलिए", "\"Himanshu\" boliye", "\"হিমাংশু\" বলুন", "\"हिमांशू\" म्हणा", "\"હિમાંશુ\" બોલો", "\"ஹிமான்ஷு\" சொல்லுங்கள்", "\"హిమాంశు\" అనండి"),
        "st_listening" to arrayOf("Listening…", "सुन रहा हूँ…", "Sun raha hoon…", "শুনছি…", "ऐकत आहे…", "સાંભળું છું…", "கேட்கிறேன்…", "వింటున్నాను…"),
        "st_processing" to arrayOf("Working…", "काम कर रहा हूँ…", "Kaam kar raha hoon…", "কাজ করছি…", "काम करत आहे…", "કામ કરું છું…", "செய்கிறேன்…", "పని చేస్తున్నాను…"),
        "st_speaking" to arrayOf("Speaking…", "बोल रहा हूँ…", "Bol raha hoon…", "বলছি…", "बोलत आहे…", "બોલું છું…", "பேசுகிறேன்…", "మాట్లాడుతున్నాను…"),
        "start" to arrayOf("Start", "चालू करें", "Chalu karein", "চালু করুন", "सुरू करा", "ચાલુ કરો", "தொடங்கு", "ప్రారంభించు"),
        "stop" to arrayOf("Stop", "बंद करें", "Band karein", "বন্ধ করুন", "बंद करा", "બંધ કરો", "நிறுத்து", "ఆపు"),
        "you_said" to arrayOf("You said", "आपने कहा", "Aapne kaha", "আপনি বললেন", "तुम्ही म्हणालात", "તમે કહ્યું", "நீங்கள் சொன்னது", "మీరు అన్నది"),
        "reply" to arrayOf("Reply", "जवाब", "Jawab", "উত্তর", "उत्तर", "જવાબ", "பதில்", "జవాబు"),
        "heard" to arrayOf("Mic hears", "माइक ने सुना", "Mic ne suna", "মাইক শুনল", "माइकने ऐकले", "માઇકે સાંભળ્યું", "மைக் கேட்டது", "మైక్ విన్నది"),
        "type_here" to arrayOf("Or type a command", "या कमांड लिखें", "Ya command likhein", "বা কমান্ড লিখুন", "किंवा कमांड लिहा", "અથવા કમાન્ડ લખો", "அல்லது கட்டளை எழுதவும்", "లేదా కమాండ్ రాయండి"),
        "run" to arrayOf("Run", "चलाएँ", "Chalayein", "চালান", "चालवा", "ચલાવો", "இயக்கு", "నడుపు"),
        "add" to arrayOf("New command", "नया कमांड", "Naya command", "নতুন কমান্ড", "नवीन कमांड", "નવો કમાન્ડ", "புதிய கட்டளை", "కొత్త కమాండ్"),
        "phrase" to arrayOf("What you will say", "आप क्या बोलेंगे", "Aap kya bolenge", "আপনি কী বলবেন", "तुम्ही काय बोलाल", "તમે શું બોલશો", "நீங்கள் சொல்வது", "మీరు ఏమంటారు"),
        "action" to arrayOf("What it should do (e.g. torch on)", "क्या काम हो (जैसे torch चालू करो)", "Kya kaam ho (jaise torch on)", "কী কাজ হবে (যেমন torch on)", "काय काम व्हावे (उदा. torch on)", "શું કામ થાય (જેમ torch on)", "என்ன செய்ய வேண்டும் (torch on)", "ఏం చేయాలి (ఉదా. torch on)"),
        "choose_app" to arrayOf("Or choose an app", "या ऐप चुनें", "Ya app chunein", "বা অ্যাপ বেছে নিন", "किंवा ॲप निवडा", "અથવા ઍપ પસંદ કરો", "அல்லது ஆப் தேர்வு", "లేదా యాప్ ఎంచుకోండి"),
        "teach" to arrayOf("Teach by voice", "बोलकर सिखाएँ", "Bolkar sikhayein", "বলে শেখান", "बोलून शिकवा", "બોલીને શીખવો", "பேசி கற்றுக்கொடு", "మాట్లాడి నేర్పండి"),
        "teaching" to arrayOf("Speak now…", "अभी बोलिए…", "Abhi boliye…", "এখন বলুন…", "आता बोला…", "હવે બોલો…", "இப்போது பேசுங்கள்…", "ఇప్పుడు మాట్లాడండి…"),
        "learned" to arrayOf("Learned: %s", "सीख लिया: %s", "Seekh liya: %s", "শিখেছি: %s", "शिकलो: %s", "શીખ્યું: %s", "கற்றது: %s", "నేర్చుకున్నాను: %s"),
        "not_heard" to arrayOf("Nothing clear heard, try again", "साफ़ सुनाई नहीं दिया, दोबारा बोलें", "Saaf nahi suna, dobara bolein", "শোনা যায়নি, আবার বলুন", "ऐकू आले नाही, पुन्हा बोला", "સંભળાયું નહીં, ફરી બોલો", "கேட்கவில்லை, மீண்டும் சொல்லுங்கள்", "వినపడలేదు, మళ్ళీ చెప్పండి"),
        "save" to arrayOf("Save", "सेव करें", "Save karein", "সেভ করুন", "सेव्ह करा", "સેવ કરો", "சேமி", "సేవ్"),
        "cancel" to arrayOf("Cancel", "रद्द", "Cancel", "বাতিল", "रद्द", "રદ", "ரத்து", "రద్దు"),
        "delete" to arrayOf("Delete", "हटाएँ", "Delete", "মুছুন", "हटवा", "કાઢો", "நீக்கு", "తొలగించు"),
        "yes" to arrayOf("Yes", "हाँ", "Haan", "হ্যাঁ", "हो", "હા", "ஆம்", "అవును"),
        "no" to arrayOf("No", "नहीं", "Nahi", "না", "नाही", "ના", "இல்லை", "కాదు"),
        "app_language" to arrayOf("App language", "ऐप की भाषा", "App ki bhasha", "অ্যাপের ভাষা", "ॲपची भाषा", "ઍપની ભાષા", "ஆப் மொழி", "యాప్ భాష"),
        "speech_language" to arrayOf("Language you speak", "आप किस भाषा में बोलेंगे", "Aap kis bhasha mein bolenge", "আপনি যে ভাষায় বলবেন", "तुम्ही बोलता ती भाषा", "તમે બોલો તે ભાષા", "நீங்கள் பேசும் மொழி", "మీరు మాట్లాడే భాష"),
        "language_note" to arrayOf("Other than Hindi and English, a free language pack downloads once (needs internet).", "हिंदी और अंग्रेज़ी के अलावा बाकी भाषाओं का पैक एक बार डाउनलोड होता है (इंटरनेट चाहिए)।", "Hindi-English ke alawa bhasha pack ek baar download hota hai (internet chahiye).", "হিন্দি-ইংরেজি ছাড়া অন্য ভাষার প্যাক একবার ডাউনলোড হয় (ইন্টারনেট লাগবে)।", "हिंदी-इंग्रजी सोडून इतर भाषा पॅक एकदा डाउनलोड होतो (इंटरनेट हवे).", "હિન્દી-અંગ્રેજી સિવાય ભાષા પૅક એક વાર ડાઉનલોડ થાય છે (ઇન્ટરનેટ જોઈએ).", "இந்தி, ஆங்கிலம் தவிர மற்ற மொழி ஒருமுறை பதிவிறக்கம் (இணையம் தேவை).", "హిందీ, ఇంగ్లీష్ కాక ఇతర భాష ప్యాక్ ఒకసారి డౌన్‌లోడ్ అవుతుంది (ఇంటర్నెట్ కావాలి)."),
        "theme" to arrayOf("Theme", "थीम", "Theme", "থিম", "थीम", "થીમ", "தீம்", "థీమ్"),
        "th_system" to arrayOf("Auto", "ऑटो", "Auto", "অটো", "ऑटो", "ઑટો", "தானியங்கு", "ఆటో"),
        "th_dark" to arrayOf("Dark", "डार्क", "Dark", "ডার্ক", "डार्क", "ડાર્ક", "இருள்", "డార్క్"),
        "th_light" to arrayOf("Light", "लाइट", "Light", "লাইট", "लाइट", "લાઇટ", "ஒளி", "లైట్"),
        "color" to arrayOf("Colour", "रंग", "Color", "রং", "रंग", "રંગ", "நிறம்", "రంగు"),
        "wake" to arrayOf("Listen for \"Himanshu\"", "\"हिमांशु\" सुनता रहे", "\"Himanshu\" sunta rahe", "\"হিমাংশু\" শুনতে থাকুক", "\"हिमांशू\" ऐकत राहा", "\"હિમાંશુ\" સાંભળતું રહે", "\"ஹிமான்ஷு\" கேட்டுக்கொண்டிரு", "\"హిమాంశు\" వింటూ ఉండు"),
        "wake_help" to arrayOf("If it does not wake up, teach it your way of saying it 2-3 times.", "अगर नहीं जागता, तो अपने तरीके से 2-3 बार बोलकर सिखाएँ।", "Nahi jaagta to 2-3 baar bolkar sikhayein.", "না জাগলে ২-৩ বার বলে শেখান।", "जागत नसेल तर २-३ वेळा बोलून शिकवा.", "ન જાગે તો ૨-૩ વાર બોલીને શીખવો.", "விழிக்கவில்லை என்றால் 2-3 முறை சொல்லிக் கற்றுக்கொடுங்கள்.", "మేల్కొనకపోతే 2-3 సార్లు చెప్పి నేర్పండి."),
        "continuous" to arrayOf("Keep listening after a command", "कमांड के बाद भी सुनता रहे", "Command ke baad bhi sune", "কমান্ডের পরও শুনুক", "कमांडनंतरही ऐका", "કમાન્ડ પછી પણ સાંભળે", "கட்டளைக்குப் பின்னும் கேள்", "కమాండ్ తర్వాత కూడా విను"),
        "voice_reply" to arrayOf("Spoken replies", "बोलकर जवाब", "Bolkar jawab", "বলে উত্তর", "बोलून उत्तर", "બોલીને જવાબ", "பேசி பதில்", "మాటలతో జవాబు"),
        "locked_calls" to arrayOf("Allow calls while locked", "लॉक में कॉल करने दें", "Lock mein call karne dein", "লক অবস্থায় কল", "लॉकमध्ये कॉल", "લૉકમાં કૉલ", "பூட்டில் அழைப்பு அனுமதி", "లాక్‌లో కాల్స్ అనుమతి"),
        "locked_note" to arrayOf("Anyone who says the wake word can then call your contacts.", "तब wake word बोलने वाला कोई भी आपके contacts को कॉल कर सकेगा।", "Tab koi bhi wake word bolkar call kar sakega.", "তখন যে কেউ কল করতে পারবে।", "मग कोणीही कॉल करू शकेल.", "પછી કોઈ પણ કૉલ કરી શકશે.", "அப்போது யாரும் அழைக்கலாம்.", "అప్పుడు ఎవరైనా కాల్ చేయగలరు."),
        "granted" to arrayOf("On", "चालू", "On", "চালু", "चालू", "ચાલુ", "உள்ளது", "ఆన్"),
        "allow" to arrayOf("Allow", "दें", "Dein", "দিন", "द्या", "આપો", "அனுமதி", "ఇవ్వు"),
        "continue" to arrayOf("Continue", "आगे बढ़ें", "Aage badhein", "এগিয়ে যান", "पुढे", "આગળ", "தொடரவும்", "కొనసాగించు"),
        "p_mic" to arrayOf("Microphone (required)", "माइक (ज़रूरी)", "Microphone (zaroori)", "মাইক (জরুরি)", "माइक (आवश्यक)", "માઇક (જરૂરી)", "மைக் (அவசியம்)", "మైక్ (అవసరం)"),
        "p_notif" to arrayOf("Notifications", "सूचनाएँ", "Notifications", "নোটিফিকেশন", "सूचना", "સૂચનાઓ", "அறிவிப்புகள்", "నోటిఫికేషన్‌లు"),
        "p_overlay" to arrayOf("Display over other apps (required)", "दूसरे ऐप के ऊपर दिखें (ज़रूरी)", "Display over other apps (zaroori)", "অন্য অ্যাপের উপরে (জরুরি)", "इतर ॲपवर दाखवा (आवश्यक)", "અન્ય ઍપ ઉપર (જરૂરી)", "பிற ஆப் மேல் காட்டு (அவசியம்)", "ఇతర యాప్‌లపై (అవసరం)"),
        "p_access" to arrayOf("Accessibility: control any screen", "Accessibility: पूरी स्क्रीन कंट्रोल", "Accessibility: poori screen control", "Accessibility: স্ক্রিন নিয়ন্ত্রণ", "Accessibility: स्क्रीन नियंत्रण", "Accessibility: સ્ક્રીન કંટ્રોલ", "Accessibility: திரை கட்டுப்பாடு", "Accessibility: స్క్రీన్ నియంత్రణ"),
        "p_battery" to arrayOf("No battery restriction (needed in background)", "बैटरी रोक हटाएँ (बैकग्राउंड के लिए)", "Battery restriction hatayein", "ব্যাটারি সীমা সরান", "बॅटरी मर्यादा काढा", "બૅટરી મર્યાદા હટાવો", "பேட்டரி கட்டுப்பாடு நீக்கு", "బ్యాటరీ పరిమితి తీసివేయండి"),
        "p_settings" to arrayOf("Change brightness", "ब्राइटनेस बदलना", "Brightness badalna", "উজ্জ্বলতা বদল", "ब्राइटनेस बदलणे", "બ્રાઇટનેસ બદલવી", "பிரகாசம் மாற்ற", "ప్రకాశం మార్చడం"),
        "p_dnd" to arrayOf("Do Not Disturb", "डू नॉट डिस्टर्ब", "Do Not Disturb", "ডু নট ডিস্টার্ব", "डू नॉट डिस्टर्ब", "ડુ નોટ ડિસ્ટર્બ", "தொந்தரவு செய்யாதே", "డూ నాట్ డిస్టర్బ్"),
        "p_contacts" to arrayOf("Contacts", "कॉन्टैक्ट", "Contacts", "কন্টাক্ট", "संपर्क", "સંપર્કો", "தொடர்புகள்", "కాంటాక్ట్‌లు"),
        "p_call" to arrayOf("Phone calls", "फ़ोन कॉल", "Phone calls", "ফোন কল", "फोन कॉल", "ફોન કૉલ", "தொலைபேசி அழைப்பு", "ఫోన్ కాల్స్"),
        "p_camera" to arrayOf("Camera", "कैमरा", "Camera", "ক্যামেরা", "कॅमेरा", "કૅમેરા", "கேமரா", "కెమెరా"),
        "restricted" to arrayOf("If a switch is greyed out: App info → ⋮ → Allow restricted settings. On Xiaomi/Vivo/Oppo also allow Autostart and \"Show on lock screen\".", "Switch धूसर हो तो: App info → ⋮ → Allow restricted settings. Xiaomi/Vivo/Oppo में Autostart और \"Show on lock screen\" भी चालू करें।", "Switch grey ho to: App info → ⋮ → Allow restricted settings. Xiaomi/Vivo/Oppo mein Autostart aur \"Show on lock screen\" bhi on karein.", "সুইচ ধূসর হলে: App info → ⋮ → Allow restricted settings.", "स्विच राखाडी असल्यास: App info → ⋮ → Allow restricted settings.", "સ્વિચ રાખોડી હોય તો: App info → ⋮ → Allow restricted settings.", "ஸ்விட்ச் மங்கினால்: App info → ⋮ → Allow restricted settings.", "స్విచ్ బూడిద రంగులో ఉంటే: App info → ⋮ → Allow restricted settings."),
        "app_info" to arrayOf("Open App info", "App info खोलें", "App info kholein", "App info খুলুন", "App info उघडा", "App info ખોલો", "App info திற", "App info తెరవండి"),
        "greeting" to arrayOf("Yes, tell me.", "जी, बताइए।", "Ji, bataiye.", "হ্যাঁ, বলুন।", "हो, सांगा.", "હા, બોલો.", "சொல்லுங்கள்.", "చెప్పండి."),
        "stopping" to arrayOf("Okay, stopping.", "ठीक है, बंद कर रहा हूँ।", "Theek hai, band kar raha hoon.", "ঠিক আছে, বন্ধ করছি।", "ठीक आहे, बंद करतो.", "ભલે, બંધ કરું છું.", "சரி, நிறுத்துகிறேன்.", "సరే, ఆపుతున్నాను."),
        "done" to arrayOf("Done.", "हो गया।", "Ho gaya.", "হয়ে গেছে।", "झाले.", "થઈ ગયું.", "ஆயிற்று.", "అయింది."),
        "failed" to arrayOf("That did not work.", "यह काम नहीं हो सका।", "Yeh kaam nahi ho saka.", "কাজটি হল না।", "हे काम झाले नाही.", "આ કામ ન થયું.", "அது முடியவில்லை.", "అది కాలేదు."),
        "not_understood" to arrayOf("Sorry, please say that again.", "समझ नहीं आया, दोबारा बोलिए।", "Samajh nahi aaya, dobara boliye.", "বুঝিনি, আবার বলুন।", "समजले नाही, पुन्हा बोला.", "સમજાયું નહીં, ફરી બોલો.", "புரியவில்லை, மீண்டும் சொல்லுங்கள்.", "అర్థం కాలేదు, మళ్ళీ చెప్పండి."),
        "opening" to arrayOf("Opening %s.", "%s खोल रहा हूँ।", "%s khol raha hoon.", "%s খুলছি।", "%s उघडतो.", "%s ખોલું છું.", "%s திறக்கிறேன்.", "%s తెరుస్తున్నాను."),
        "not_installed" to arrayOf("That app is not on this phone.", "यह ऐप फ़ोन में नहीं है।", "Yeh app phone mein nahi hai.", "এই অ্যাপ ফোনে নেই।", "हे ॲप फोनमध्ये नाही.", "આ ઍપ ફોનમાં નથી.", "அந்த ஆப் இல்லை.", "ఆ యాప్ లేదు."),
        "need_permission" to arrayOf("Please allow this permission: %s", "यह अनुमति दें: %s", "Yeh permission dein: %s", "এই অনুমতি দিন: %s", "ही परवानगी द्या: %s", "આ પરવાનગી આપો: %s", "இந்த அனுமதி தேவை: %s", "ఈ అనుమతి ఇవ్వండి: %s"),
        "unlock_now" to arrayOf("Please unlock the phone.", "फ़ोन अनलॉक कीजिए।", "Phone unlock kijiye.", "ফোন আনলক করুন।", "फोन अनलॉक करा.", "ફોન અનલૉક કરો.", "போனைத் திறக்கவும்.", "ఫోన్ అన్‌లాక్ చేయండి."),
        "unlocked" to arrayOf("The phone is open.", "फ़ोन खुल गया।", "Phone khul gaya.", "ফোন খুলেছে।", "फोन उघडला.", "ફોન ખૂલ્યો.", "போன் திறந்தது.", "ఫోన్ తెరుచుకుంది."),
        "still_locked" to arrayOf("The phone is still locked.", "फ़ोन अभी लॉक है।", "Phone abhi lock hai.", "ফোন এখনও লক।", "फोन अजून लॉक आहे.", "ફોન હજી લૉક છે.", "போன் இன்னும் பூட்டில்.", "ఫోన్ ఇంకా లాక్‌లో ఉంది."),
        "volume" to arrayOf("Volume %s percent.", "आवाज़ %s प्रतिशत।", "Volume %s percent.", "ভলিউম %s শতাংশ।", "आवाज %s टक्के.", "અવાજ %s ટકા.", "ஒலி %s சதவீதம்.", "వాల్యూమ్ %s శాతం."),
        "brightness" to arrayOf("Brightness %s percent.", "रोशनी %s प्रतिशत।", "Brightness %s percent.", "উজ্জ্বলতা %s শতাংশ।", "ब्राइटनेस %s टक्के.", "બ્રાઇટનેસ %s ટકા.", "பிரகாசம் %s சதவீதம்.", "ప్రకాశం %s శాతం."),
        "battery" to arrayOf("Battery %s percent.", "बैटरी %s प्रतिशत है।", "Battery %s percent hai.", "ব্যাটারি %s শতাংশ।", "बॅटरी %s टक्के आहे.", "બૅટરી %s ટકા છે.", "பேட்டரி %s சதவீதம்.", "బ్యాటరీ %s శాతం."),
        "charging" to arrayOf("Charging.", "चार्ज हो रहा है।", "Charge ho raha hai.", "চার্জ হচ্ছে।", "चार्ज होत आहे.", "ચાર્જ થાય છે.", "சார்ஜ் ஆகிறது.", "ఛార్జ్ అవుతోంది."),
        "not_charging" to arrayOf("Not charging.", "चार्ज नहीं हो रहा।", "Charge nahi ho raha.", "চার্জ হচ্ছে না।", "चार्ज होत नाही.", "ચાર્જ થતું નથી.", "சார்ஜ் ஆகவில்லை.", "ఛార్జ్ కావడం లేదు."),
        "time" to arrayOf("The time is %s.", "समय %s है।", "Time %s hai.", "সময় %s।", "वेळ %s आहे.", "સમય %s છે.", "நேரம் %s.", "సమయం %s."),
        "date" to arrayOf("Today is %s.", "आज %s है।", "Aaj %s hai.", "আজ %s।", "आज %s आहे.", "આજે %s છે.", "இன்று %s.", "ఈ రోజు %s."),
        "confirm_call" to arrayOf("Call %s?", "%s को कॉल करूँ?", "%s ko call karun?", "%s কে কল করব?", "%s ला कॉल करू?", "%s ને કૉલ કરું?", "%s ஐ அழைக்கவா?", "%s కి కాల్ చేయనా?"),
        "calling" to arrayOf("Calling %s.", "%s को कॉल कर रहा हूँ।", "%s ko call kar raha hoon.", "%s কে কল করছি।", "%s ला कॉल करतो.", "%s ને કૉલ કરું છું.", "%s ஐ அழைக்கிறேன்.", "%s కి కాల్ చేస్తున్నాను."),
        "no_contact" to arrayOf("Contact not found: %s", "कॉन्टैक्ट नहीं मिला: %s", "Contact nahi mila: %s", "কন্টাক্ট পাইনি: %s", "संपर्क सापडला नाही: %s", "સંપર્ક ન મળ્યો: %s", "தொடர்பு இல்லை: %s", "కాంటాక్ట్ దొరకలేదు: %s"),
        "ask_message" to arrayOf("What is the message?", "क्या मैसेज भेजना है?", "Kya message bhejna hai?", "কী মেসেজ পাঠাব?", "काय मेसेज पाठवू?", "શું મેસેજ મોકલું?", "என்ன செய்தி?", "ఏం సందేశం?"),
        "confirm_message" to arrayOf("Prepare this message for %s?", "%s के लिए यह मैसेज तैयार करूँ?", "%s ke liye yeh message banaun?", "%s এর জন্য এই মেসেজ?", "%s साठी हा मेसेज?", "%s માટે આ મેસેજ?", "%s க்கு இந்த செய்தியா?", "%s కి ఈ సందేశమా?"),
        "message_ready" to arrayOf("Message ready. Press Send.", "मैसेज तैयार है, Send दबाएँ।", "Message ready hai, Send dabayein.", "মেসেজ তৈরি, Send চাপুন।", "मेसेज तयार, Send दाबा.", "મેસેજ તૈયાર, Send દબાવો.", "செய்தி தயார், Send அழுத்தவும்.", "సందేశం సిద్ధం, Send నొక్కండి."),
        "confirm_tap" to arrayOf("Tap this button?", "यह बटन दबाऊँ?", "Yeh button dabaun?", "এই বোতাম চাপব?", "हे बटण दाबू?", "આ બટન દબાવું?", "இந்த பொத்தானை அழுத்தவா?", "ఈ బటన్ నొక్కనా?"),
        "yes_no" to arrayOf("Say yes or no.", "हाँ या नहीं बोलिए।", "Haan ya nahi boliye.", "হ্যাঁ বা না বলুন।", "हो किंवा नाही म्हणा.", "હા કે ના બોલો.", "ஆம் அல்லது இல்லை.", "అవును లేదా కాదు."),
        "help" to arrayOf("Say: open WhatsApp, torch on, volume down, call Papa.", "बोलिए: WhatsApp खोलो, torch चालू करो, आवाज़ कम करो, Papa को call करो।", "Boliye: WhatsApp kholo, torch on, volume kam karo.", "বলুন: open WhatsApp, torch on।", "म्हणा: open WhatsApp, torch on.", "બોલો: open WhatsApp, torch on.", "சொல்லுங்கள்: open WhatsApp, torch on.", "అనండి: open WhatsApp, torch on."),
        "no_speech" to arrayOf("Speech recognition is not available. Install or enable the Google app.", "Speech recognition उपलब्ध नहीं। Google app चालू करें।", "Speech recognition nahi hai. Google app enable karein.", "Google app চালু করুন।", "Google app सुरू करा.", "Google app ચાલુ કરો.", "Google app இயக்கவும்.", "Google app ఆన్ చేయండి."),
        "speech_error" to arrayOf("Could not hear you. Check internet and the chosen language.", "सुन नहीं पाया। इंटरनेट और भाषा जाँचें।", "Sun nahi paya. Internet aur bhasha check karein.", "শুনতে পাইনি। ইন্টারনেট দেখুন।", "ऐकू आले नाही. इंटरनेट तपासा.", "સાંભળ્યું નહીં. ઇન્ટરનેટ તપાસો.", "கேட்கவில்லை. இணையம் சரிபார்.", "వినలేకపోయాను. ఇంటర్నెట్ చూడండి."),
        "no_model" to arrayOf("Offline voice model is missing from this APK.", "इस APK में voice model नहीं है।", "Is APK mein voice model nahi hai.", "এই APK তে ভয়েস মডেল নেই।", "या APK मध्ये व्हॉइस मॉडेल नाही.", "આ APK માં વૉઇસ મોડલ નથી.", "இந்த APK இல் குரல் மாடல் இல்லை.", "ఈ APK లో వాయిస్ మోడల్ లేదు."),
        "mic_busy" to arrayOf("The microphone is not available.", "माइक उपलब्ध नहीं है।", "Mic available nahi hai.", "মাইক পাওয়া যাচ্ছে না।", "माइक उपलब्ध नाही.", "માઇક ઉપલબ્ધ નથી.", "மைக் கிடைக்கவில்லை.", "మైక్ అందుబాటులో లేదు."),
        "pack_failed" to arrayOf("Language pack could not be downloaded.", "भाषा पैक डाउनलोड नहीं हुआ।", "Language pack download nahi hua.", "ভাষা প্যাক নামেনি।", "भाषा पॅक डाउनलोड झाला नाही.", "ભાષા પૅક ડાઉનલોડ ન થયું.", "மொழி பதிவிறக்கம் தோல்வி.", "భాష ప్యాక్ డౌన్‌లోడ్ కాలేదు.")
    )

    fun get(language: String, key: String, arg: String = ""): String {
        val row = table[key] ?: return key
        val index = languages.indexOfFirst { it.first == language }.coerceAtLeast(0)
        return row[index].replace("%s", arg)
    }

    /** Locale tag used for spoken replies and dates. */
    fun localeTag(language: String): String = when (language) {
        "en", "hinglish" -> "en-IN"
        else -> "$language-IN"
    }
}
