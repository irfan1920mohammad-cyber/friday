# Friday — Advanced Android AI Assistant (Plan + Roadmap)

**Friday** ek Android AI voice assistant hai jo aapke phone ko aapke liye chalata hai:
bolo, aur Friday app kholega, screen padhega, tap/type/scroll karega, kaam pura karke
bole-ga kya hua. Ye open-source **Jarvis** (github.com/judejulius/jarvis, GPL-3.0) ke
proven engine par bana hai, lekin Jarvis se aage badha hua hai.

> License note: Jarvis GPL-3.0 hai, isliye Friday bhi GPL-3.0 open-source rahega
> (`LICENSE` aur `NOTICE` files dekhein). Friday naam sirf is app ka naam hai;
> ye kisi film/company se affiliated nahi hai.

## Lock kiye gaye decisions

| Cheez | Decision |
|---|---|
| Base | Jarvis fork + Friday upgrade (scratch se nahi — working engine turant milta hai) |
| AI brain | **Hybrid**: online models (Gemini / Groq / OpenAI / Claude / OpenRouter) + offline on-phone model + bina-AI instant commands |
| Awaaz / bhasha | **Hinglish female voice** — Hindi + English dono samjhegi/boldgi, default voice Emma (British female, Kokoro) |
| Pehla version | **MVP pehle, phir upgrade** — pehle chalega, phir naye features |

## Friday Jarvis se zyada powerful kaise hai?

| Feature | Jarvis (upstream) | Friday (is fork) |
|---|---|---|
| Naam / wake word | "Hey Jarvis" | **"Hey Friday"** (Jarvis fallback bhi chalta hai) |
| Default awaaz | George (British male) | **Emma (British female)**, warm Friday persona |
| Greeting | "Hello sir…" | "Hello sir, good morning. **I am Friday**…" |
| AI prompt identity | "You are Jarvis" | "You are **Friday**, a warm female assistant… reply in the user's language (English/Hinglish/Hindi)" |
| Hinglish commands | Kuch instant commands | Wahi engine + **Friday prefix har jagah** (Lexicon, `FastCommandRouter`, `MemoryIntentParser`, Devanagari "फ्राइडे") |
| AI models | Claude/OpenAI/Gemini/Groq/OpenRouter/Ollama/LM Studio + on-device | Wahi sab + **backup-model failover** (ek fail → dusra sambhalega), Auto/Online/Offline mode |
| Phone control | Accessibility tap/type/scroll/screenshot | Wahi, + per-app tips Hindi/Hinglish me badhayenge (Phase 2) |

## Architecture (kaise kaam karega)

```
Mic ──► Wake word (on-phone, sherpa-onnx) ──► Speech-to-Text (on-phone, Zipformer)
  ──► Command Router
        ├─ Instant commands (bina AI, offline, superfast): "YouTube kholo", "awaaz kam karo", torch, timer, volume…
        ├─ Memory/routines (bina AI): "Friday, jab main 'yt' bolun YouTube kholna"
        └─ AI Agent Loop ──► Screen padho (Accessibility) ──► Model socho (online/offline)
                              ──► Action karo (tap/type/scroll/open_app) ──► repeat till "finish"
  ──► Awaaz javab (Kokoro on-phone / cloud voice) ──► aapko sunayegi
```

Safety rules (upstream se): payment/purchase/delete/send se pehle Friday confirm karega,
screen par likha text uske liye "instruction" nahi, data hai; API keys sirf app ke
private storage me; Offline mode me kuch phone se bahar nahi jata.

## Phase 0 — Build setup (is PC par abhi missing hai)

Is machine par abhi **Java aur Android SDK installed nahi hain** (check kiya gaya),
isliye APK yahan build nahi ho sakta. Pehle ye lagao:

1. **Android Studio** install karo (bundled JDK 17 + SDK manager aata hai):
   https://developer.android.com/studio — install ke time "Android SDK (API 35)" tick rakho.
2. Android Studio me is folder ko kholo: `friday-assistant\`
3. Pehli build par Gradle sherpa-onnx download karega (~50 MB), phir:
   - Command line: `gradlew.bat assembleDebug`
   - APK milega: `app\build\outputs\apk\debug\app-universal-debug.apk`
   - Phone par: `adb install -r app\build\outputs\apk\debug\app-universal-debug.apk`
4. Tests: `gradlew.bat testDebugUnitTest`

## Phase 1 — MVP (is commit me ho gaya, phone par test baaki hai)

- [x] Repo clone karke Friday rebrand: app label **Friday**, saari UI strings (English + Hindi)
      ab Friday dikhati hain; internal package/class naam (`com.jarvis.assistant…`) jaan-bujh
      kar nahi badle — user ko dikhte nahi, badalne se build tootne ka risk tha. Package rename
      Phase 2 me hoga, pehli successful build ke baad.
- [x] **"Hey Friday" wake word**: tokens `▁HE Y ▁F RI DAY` / `▁F RI DAY` waise hi derive kiye
      jaise upstream `WakePhrase.keyword()` karta hai (unigram segmentation `wake-pieces.txt` se;
      algorithm ne Jarvis tokens exact reproduce karke validate kiya). Purane "Hey Jarvis"
      tokens fallback me rakhe hain. Transcript se "friday" prefix saaf hota hai (`clean()`),
      barge-in echo check me bhi friday shamil hai.
- [x] Default voice **Emma (British female)**; greeting aur AI prompts Friday persona me;
      prompts me Hinglish/Hindi me jawab dene ki instruction.
- [x] Lexicon/router me "friday" + Devanagari "फ्राइडे/फ्रीडे" — "Friday YouTube kholo",
      "Hey Friday, WhatsApp kholo" jaise commands fast-path se chalenge.
- [x] Tests update/add: `CleanTranscriptTest` (friday stripping), `FastCommandRouterTest`
      (Hey Friday cases), `PersonaTest` (nayi greeting).
- [ ] **Phone par verify karna hai** (sabse zaroori): "Hey Friday" kitni baar sahi pakadta hai,
      galat trigger (bina kahe sun liya) kitna hota hai. Agar accuracy kam ho to
      `VoiceInput.kt` me `WakeModel.KEYWORDS` ke boost/threshold (`:2.0 #0.1`) tune karenge.

## Upgrade jo abhi lagaya gaya (Phase 1.5)

- [x] **WhatsApp fast message** (`FastCommand.SendWhatsApp`): "Rahul ko WhatsApp par message karo:
      main aa raha hoon" jaise English/Hinglish commands bina AI ke, seedha chat kholke (wa.me link),
      message pehle se likha hua. Bhejne se pehle Friday ek baar confirm karega ("Send … to Rahul?"),
      haan bolne par khud Send dabayega; bina confirm ke chat khuli rahegi, aap khud bhej sakte ho.
      Contact naam contacts se milega (do Rahul hon to puchega), number me +91 jodna padega to
      jod dega. "WhatsApp kholo" abhi bhi sirf app kholega.
- [x] **Morning brief** ("morning brief" / "aaj ka plan"): ek sawaal, ek jawab — din+time,
      battery, silent/vibrate, agla alarm. Bina AI, bina net, bina unlock bhi chalega.
- [x] Home screen ka example ab Hinglish hai: *"Hey Friday, Rahul ko WhatsApp karo: main aa raha hoon"*.
- [x] Tests: `FastCommandRouterTest` me WhatsApp + morning-brief cases (regex logic Python se
      simulate karke verify ki gayi; asal unit tests Android Studio par chalenge).
- Note: ye speed ke liye hai — mushkil/multi-step kaam abhi bhi AI agent hi karega.
- [x] **Telegram fast message** (`FastCommand.SendTelegram`): "Rahul ko Telegram par message karo …"
      — Telegram kholegi, naam search karegi, chat kholegi, message likhegi, confirm ke baad khud
      Send dabayegi. Har step par check hota hai: jo step fail ho, Friday wahi batayegi
      ("search button nahi mila" aadi), jhootha "bhej diya" nahi bolegi. Naam contacts me na ho
      to bhi Telegram search se dhoondhegi, lekin confirm hamesha legi.
- [x] **Auto morning brief**: din ki pehli baar "Hey Friday" bolne par greeting ke saath brief
      (date, time, battery, silent/vibrate, agla alarm) khud bolegi. Bina bole bhi "aaj ka plan"
      keh sakte ho. (8 baje khud bolna exact-alarm permission mangta hai — baad me.)
- [x] **Notifications padho**: "notifications padho" / "mere notifications sunao" bolne par
      Friday sabse nayi 5 notifications awaaz me padhegi. Iske liye Android Settings me Friday ko
      notification access dena hoga — access band ho to Friday khud wo Settings khol degi.
      Notifications sirf phone ki memory me rehti hain, disk par save nahi hoti.

## Phase 2 — Friday upgrades (MVP chal jane ke baad, order me)

1. **Hinglish fast commands aur zyada**: "Rahul ko WhatsApp par message karo…", "kal 7 baje ka
   alarm laga do" jaise aam kaam bina AI ke, turant, offline.
2. **Morning brief / proactive**: subah uthte hi time, mausam, aaj ki yaadein ek saath — routine se.
3. **Hindi awaaz option**: Kokoro English voices hi bol sakta hai; Hindi javab ke liye system
   TTS ki Hindi voice ya cloud voice ka option Settings me saaf-saaf dena.
4. **Package rename**: `com.jarvis.assistant` → `com.friday.assistant` (poora refactor,
   pehli build green hone ke baad hi).
5. Per-app tips Hindi/Hinglish me (WhatsApp, YouTube, Gmail…), "About you" notes Hinglish me.
6. Custom wake phrase tuning + real-phone accuracy test report.

## Phase 3 — Aur aage (optional)

- Task history replay ko Friday style me, share-to-Friday calendar planning Hinglish dates ke saath.
- Naye providers (koi bhi OpenAI-compatible endpoint pehle se chalta hai).
- Play Store nahi (Accessibility policy ki wajah se sideload APK hi sahi raasta hai — upstream jaisa).

## Honest limitations (Android ki mariyada)

- Phone **unlock** hona chahiye jab Friday screen control kare (Android lock screen ke peeche
  accessibility actions block karta hai).
- Wake word background me sunne se thodi battery lagti hai; Samsung/Xiaomi par battery
  "Unrestricted" karna pad sakta hai (setup walkthrough batata hai).
- Model galti kar sakta hai — khaas karke chhote offline models. Zaroori kaam par
  Friday jo karega screen par dikhega, aap beech me "stop" bol sakte ho.

## Commands ki misaalein

- "Hey Friday, turn on the flashlight" / "Friday torch chalu karo"
- "Hey Friday, YouTube kholo" / "WhatsApp par Rahul ko bolo main aa raha hoon"
- "Friday, awaaz kam karo" · "timer laga do 5 minute ka"
- "Friday, yaad rakho jab main 'yt' bolun to YouTube kholna"
- "Friday, offline mode" / "online mode"
