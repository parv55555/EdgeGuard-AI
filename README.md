# EdgeGuard AI: On-Device Real-Time Scam, Link & Behavioral Threat Protection

[![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-0095D5?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![TensorFlow Lite](https://img.shields.io/badge/TensorFlow%20Lite-FF6F00?style=for-the-badge&logo=tensorflow&logoColor=white)](https://www.tensorflow.org/lite)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg?style=for-the-badge)](./LICENSE)

An edge-computing Android security application engineered strictly for **on-device inference**, **User Behavior Analysis (UBA)**, **Scam Message Detection**, **LinkShield Pre-Click + Accessibility Web Inspection**, and **Multilingual Real-Time Alerting**. EdgeGuard AI delivers **sub-millisecond heuristic triage and local neural classification with zero cloud upload of user messages, URLs, or telemetry**.

Unlike conventional anti-fraud tools that stream user messages and browsing activity to remote servers, **EdgeGuard AI performs message classification, URL forensics, behavioral correlation, and alert generation entirely on-device**.

---

## 📑 Table of Contents

- [Download Release APKs](#-download-release-apks)
- [Key Architectural Features](#-key-architectural-features)
- [System Architecture](#-system-architecture)
- [User Behavior Analysis (UBA) & Multi-App Funnels](#-user-behavior-analysis-uba--multi-app-funnels)
- [Scam Message Detection Pipeline](#-scam-message-detection-pipeline)
- [False & Phishing Website Detection (LinkShield + Accessibility WebGuard)](#-false--phishing-website-detection-linkshield--accessibility-webguard)
- [Multilingual Alerting & User Sovereignty Controls](#-multilingual-alerting--user-sovereignty-controls)
- [Scam Vectors Protected](#-scam-vectors-protected)
- [Performance & Privacy Guarantees](#-performance--privacy-guarantees)
- [Prerequisites & Environment Variables](#-prerequisites--environment-variables)
- [Step-by-Step Setup & Build Guide](#-step-by-step-setup--build-guide)
- [Device Permissions & Onboarding](#-device-permissions--onboarding)
- [Running Automated Tests](#-running-automated-tests)
- [Sample Data & Test Cases](#-sample-data--test-cases)
- [Technical Design Document](#-technical-design-document)
- [Privacy Policy & Zero-Cloud Guarantee](#-privacy-policy--zero-cloud-guarantee)
- [License & Attribution](#-license--attribution)

---

## 📲 Download Release APKs

Pre-built signed universal release APKs are tracked in [`releases/`](./releases/):

| Build Variant | APK File | Key Capabilities |
| :--- | :--- | :--- |
| **Accessibility + LinkShield (Full Edition)** | [`releases/EdgeGuard-AI-accessibility.apk`](./releases/EdgeGuard-AI-accessibility.apk) | Full Accessibility screen/chat & live browser DOM/URL inspection (`MessageReaderAccessibilityService`), Cross-App UBA Funnels, Pre-Click `LinkShield`, Notification & Call/OTP monitoring, Feature-Grouped Guided Permissions |
| **Notification Listener (Lite Edition)** | [`releases/EdgeGuard-AI-beta.apk`](./releases/EdgeGuard-AI-beta.apk) | Notification-based scam & download detection (`ScamDetectionService`), Pre-Click `LinkShield`, Call/OTP/RAT/Sextortion/Digital-Arrest monitoring, Feature-Grouped Guided Permissions (without Accessibility Service) |

---

## ⚡ Key Architectural Features

* **Zero-Cloud Data Sovereignty:** User messages, notifications, call states, and behavioral telemetry never leave the device.
* **Four-Pillar Defense Engine:**
  * **Pillar 1 — Scam Message Detection (`ScamDetectionService` + `MessageReaderAccessibilityService` + `ScamAnalyzer`):** Deterministic multilingual rules across 8 Indian languages (`< 0.1 ms`), safe-link bypass for bare social/short links (`Reels`, `Shorts`, etc.), and an on-device quantized TFLite transformer (`A0908I.tflite`).
  * **Pillar 2 — User Behavior Analysis (`MessageReaderAccessibilityService` + `AppInstallReceiver` + `AppPhoneStateReceiver` + `OtpManager`):** Cross-app ad-to-chat funnel tracking (Browser/Meta Ads → Telegram/WhatsApp), OTP-to-unknown-call correlation, unknown video call sextortion guard, RAT installation watchdog, Digital Arrest banking guard, pre-install APK shield, and pre-emptive search intent alerts.
  * **Pillar 3 — Dual Web & Link Protection (`LinkShield` + Live Accessibility Web Inspection):** Pre-click interception via `LinkInterceptorActivity` + `LinkShieldScanner` (redirect resolution, `Jsoup` HTML parsing, headless `WebView` JS extraction, Chrome Custom Tabs handoff via `SafeBrowserLauncher`, and `ScanOverlayActivity` share/scan sheet) paired with live in-browser DOM/URL inspection in `MessageReaderAccessibilityService` — both powered by `FraudDetectionEngine` and `LinkShieldAllowlist`.
  * **Pillar 4 — Multilingual Alerting & Controls (`OverlayUtils` + `AlertCardBuilder` + `AlertTranslationManager`):** Non-blocking warning overlays and fallback notifications localized into **English, Hindi, Marathi, Kannada, Tamil, and Telugu**, with `UNKNOWN WEBSITE` amber payment advisories and false-positive/trust controls.
* **Transient Local Persistence:** Local Room SQLite database (`AppDatabase`) with automatic 6-day cleanup in `ScamDetectionService` and in-memory deduplication/false-positive caching in `ScamAnalyzer`.

---

## 🚀 System Architecture

```mermaid
flowchart TB
    subgraph INGESTION["1. Multi-Modal On-Device Ingestion"]
        A1["📱 Messaging & Screen UI<br/>WhatsApp, Telegram, SMS"] --> B1[MessageReaderAccessibilityService]
        A2["🔔 Incoming Notifications & Downloads<br/>SMS, Messaging Apps, Browser Spam, DownloadManager"] --> B2[ScamDetectionService]
        A3["🔗 Tapped Links & Shared Text<br/>ACTION_VIEW & ACTION_SEND"] --> B3[LinkInterceptorActivity / ScanOverlayActivity]
        A4["📦 Package Installs & Telephony<br/>APK Sideloads & Unknown Calls"] --> B4[AppInstallReceiver / AppPhoneStateReceiver / OtpManager]
    end

    subgraph ENGINE["2. EdgeGuard Threat Engines"]
        subgraph MSG_ENGINE["Scam Message Detection (ScamAnalyzer)"]
            C1["Tier 1: Multilingual Deterministic Rules<br/>8 Indian Languages + .apk + URL Scoring"]
            C2["Safe-Link Bypass<br/>Bare Reels / Shorts / Allowlisted Links → Safe"]
            C3["Tier 2: On-Device TFLite SLM<br/>A0908I.tflite Transformer"]
            C1 --> C2 --> C3
        end

        subgraph WEB_ENGINE["False Website & Link Detection"]
            D1["LinkShieldScanner + LinkShieldAllowlist<br/>Pre-Click Redirects, Jsoup HTML, Headless WebView"]
            D2["Live Accessibility Browser Scanner<br/>DOM & URL Bar Inspection in Chrome/Brave/Firefox/Samsung"]
            D3["FraudDetectionEngine<br/>@ Masking, .gov.in Spoof, Bank, Typosquatting, Payment Advisory"]
            D1 & D2 --> D3
        end

        subgraph UBA_ENGINE["User Behavior Analysis (UBA) Funnels"]
            E1["📈 Ad-to-Group / Ad-to-DM Funnel Interceptor"]
            E2["📦 Pre-Install & Post-Install APK Shield"]
            E3["💻 Remote Access (RAT) On-Call Watchdog"]
            E4["🏛️ Digital Arrest Video-Call Banking Guard"]
            E5["🔐 OTP + Unknown Call (7-Min) Correlation"]
            E6["📹 Sextortion Unknown Video Call Alert"]
            E7["🔍 Pre-Emptive Search & Chat Booking QR Guard"]
        end
    end

    B1 --> MSG_ENGINE & WEB_ENGINE & UBA_ENGINE
    B2 --> MSG_ENGINE & UBA_ENGINE
    B3 --> WEB_ENGINE & MSG_ENGINE
    B4 --> UBA_ENGINE

    subgraph PERSISTENCE["3. Local Storage"]
        MSG_ENGINE & WEB_ENGINE & UBA_ENGINE --> F1[("Room Database (AppDatabase)<br/>Local History & False-Positive Cache")]
    end

    subgraph ALERTING["4. Multilingual Alerting & Intervention"]
        MSG_ENGINE & WEB_ENGINE & UBA_ENGINE -->|Risk Confirmed| G1["AlertTranslationManager + AlertCardBuilder<br/>6 Languages (EN, HI, MR, KN, TA, TE)"]
        G1 --> H1["🚨 WindowManager System Overlay / Bottom Sheet<br/>Red Scam Alert or Amber UNKNOWN WEBSITE Advisory"]
        G1 -->|Overlay Unavailable| H2["⚠️ High-Priority SCAM_ALERTS Notification"]
        D1 -->|Clean / Allowed| H3["🌐 SafeBrowserLauncher<br/>Chrome Custom Tabs + Shield Action Button"]
    end

    style INGESTION fill:#1e293b,stroke:#3b82f6,stroke-width:2px,color:#fff
    style ENGINE fill:#0f172a,stroke:#8b5cf6,stroke-width:2px,color:#fff
    style MSG_ENGINE fill:#1e1b4b,stroke:#a855f7,stroke-width:2px,color:#fff
    style WEB_ENGINE fill:#0c4a6e,stroke:#0ea5e9,stroke-width:2px,color:#fff
    style UBA_ENGINE fill:#14532d,stroke:#22c55e,stroke-width:2px,color:#fff
    style PERSISTENCE fill:#1e1e24,stroke:#10b981,stroke-width:2px,color:#fff
    style ALERTING fill:#311b92,stroke:#ec4899,stroke-width:2px,color:#fff
```

For full mathematical formulations and component designs, refer to the [**Technical Design Document**](./TECHNICAL_DESIGN_DOCUMENT.md).

---

## 🧠 User Behavior Analysis (UBA) & Multi-App Funnels

EdgeGuard AI monitors cross-app transitions, call telemetry, package installer events, and search intent using strictly read-only accessibility inspection (no gesture or input injection) paired with telephony and install receivers:

```mermaid
graph TD
    subgraph Behavioral Threat Funnels
        T1["📈 1. Ad-to-Group & Ad-to-DM Scam Funnel<br/>Browser / Facebook / Instagram Ads &rarr; Telegram / WhatsApp<br/>Flags VIP Trading, Task & Betting Groups/DMs within 60s"]
        T2["📦 2. Pre-Install & Post-Install APK Shield<br/>PackageInstaller Screen + DownloadManager + ACTION_PACKAGE_ADDED<br/>Severe Alert When Sideloading During Unknown Call"]
        T3["📹 3. Sextortion Video Call Watchdog<br/>Unsaved VoIP Video Call Notification<br/>Immediate Camera Caution Before Answering"]
        T4["🔐 4. OTP Snatching & Call Correlation<br/>High-Value Bank/Govt OTP + Unknown Call within 7m (or 1h window)<br/>Pop-Up Warning Over Call Screen"]
        T5["💻 5. Remote Access Trojan (RAT) Watchdog<br/>AnyDesk / TeamViewer / RustDesk / AirDroid / RealVNC<br/>Flags Installs During or Within 1h of Unknown Call"]
        T6["🏛️ 6. Digital Arrest Video-Call Banking Guard<br/>Unknown Video Call &gt; 15m + Banking/UPI App Launch<br/>Breaks Coerced Transfer Paralysis"]
        T7["🔍 7. Pre-Emptive Search & Chat Booking QR Guard<br/>Helplines, Instant Loans, Travel Bookings, Jobs, VIP Trading<br/>Links Booking Search (30m) to Unsaved Chat QR Requests"]
    end
```

### 1. Social Ad-to-Group & Ad-to-DM Funnel Interceptor
* **Attack Scenario:** Users tap sponsored Meta/Instagram ads or scam web pages promising guaranteed stock returns, crypto doubling, or easy part-time tasks and get redirected straight into a WhatsApp/Telegram group invite or private 1-on-1 chat with an unsaved number.
* **EdgeGuard Intervention:** `MessageReaderAccessibilityService` detects transitions within 60 seconds from browsers/Facebook/Instagram (`com.instagram.android`, `com.facebook.katana`, Chrome, etc.) into WhatsApp/Telegram group-join screens (`checkForJoinGroupUI`) or unsaved-number DMs (`checkForDMScamKeywords`) and pops `SUSPICIOUS GROUP INVITE` or `UNVERIFIED CHAT CAUTION`.

### 2. Universal APK Fraud Gatekeeper (Pre-Install, Download, File Manager & Post-Install)
* **Attack Scenario:** Attackers send fake `.apk` trojans (`echallan.apk`, `Wedding_Card.apk`, `PM_Kisan.apk`) via WhatsApp, Telegram, or Chrome downloads.
* **EdgeGuard Intervention:**
  * **Click & File Manager Shield:** `MessageReaderAccessibilityService` catches clicks on `.apk` elements, browser "Harmful file / Download anyway" prompts, and visible `.apk` items in file managers.
  * **Notification & DownloadManager Shield:** `ScamDetectionService` flags `.apk` attachments and `ACTION_DOWNLOAD_COMPLETE` APK files.
  * **Pre-Install Shield:** Detects `PackageInstaller` install/update screens for non-Play packages and triggers `HIGH-RISK INSTALL WARNING` (if on an unknown call) or `UNVERIFIED APP WARNING` with `[CANCEL INSTALL]` / `[INSTALL ANYWAY]`.
  * **Post-Install Watchdog:** `AppInstallReceiver` inspects `getInstallSourceInfo` on `ACTION_PACKAGE_ADDED` and flags untrusted sideloads (`UNVERIFIED APP INSTALLED`).

### 3. Sextortion Video Call Watchdog
* **Attack Scenario:** Fraudsters place unsolicited VoIP video calls (WhatsApp, Telegram, Meet, Zoom) from unsaved numbers to record the victim's face for extortion.
* **EdgeGuard Intervention:** `ScamDetectionService` intercepts incoming VoIP video call notifications when the caller is not in contacts (`ContactUtils.isContactExists`), triggering `UNKNOWN VIDEO CALL CAUTION`.

### 4. Temporal OTP + Unknown Call Correlation
* **Attack Scenario:** Right after an SMS or chat OTP arrives, an unknown caller impersonates bank support or police to extract the OTP verbally.
* **EdgeGuard Intervention:** `OtpManager` records sensitive OTP timestamps; `AppPhoneStateReceiver` and `ScamDetectionService` trigger `OTP SAFETY REMINDER` whenever an unknown call overlaps an active OTP or arrives within 7 minutes (or when an OTP arrives during/within 1 hour of an unknown call).

### 5. Remote Access Trojan (RAT) Watchdog
* **Attack Scenario:** Scammers talk victims into installing AnyDesk, TeamViewer QuickSupport, RustDesk, AirDroid, RealVNC, Apowersoft Mirror, Microsoft RDC, or Chrome Remote Desktop while on a phone call.
* **EdgeGuard Intervention:** `AppInstallReceiver` immediately warns with `HIGH-RISK SCREEN-SHARE ALERT` if a screen-sharing package is installed during or within 1 hour of an unknown call (and `REMOTE ACCESS CAUTION` otherwise).

### 6. Digital Arrest Video-Call Banking Guard
* **Attack Scenario:** Impersonated CBI/Police/NCB officers keep the victim on a long unknown video call and force them to open UPI/banking apps to transfer savings.
* **EdgeGuard Intervention:** `ScamDetectionService.startDigitalArrestWatchdog()` tracks unknown VoIP video calls exceeding 15 minutes; if `UsageStatsManager` shows an Indian banking/UPI app moving to the foreground, `OverlayUtils.showDigitalArrestWarningOverlay()` alerts `POSSIBLE DIGITAL ARREST SCAM`.

### 7. Pre-Emptive Browser Search & Chat-Linked Booking QR Guard
* **Attack Scenario:** Fraudulent numbers appear in web searches for customer care, instant loans, hotel/pilgrimage bookings, part-time jobs, or VIP trading; or a fake booking agent asks for advance payment via WhatsApp QR code.
* **EdgeGuard Intervention:** `MessageReaderAccessibilityService` inspects search queries for `BOOKING`, `HELPLINE`, `LOAN`, `JOB`, and `TRADING` patterns (1-hour cooldown) and logs booking searches for 30 minutes so opening an unsaved chat containing `qr code` / `upi` / `advance` triggers `SUSPICIOUS BOOKING INQUIRY`.

---

## 💬 Scam Message Detection Pipeline

Incoming SMS, WhatsApp, Telegram, and browser push notifications are processed locally in [`ScamAnalyzer.kt`](./app/src/main/java/com/parv/safetexts/ScamAnalyzer.kt), fed from both [`ScamDetectionService.kt`](./app/src/main/java/com/parv/safetexts/ScamDetectionService.kt) and [`MessageReaderAccessibilityService.kt`](./app/src/main/java/com/parv/safetexts/MessageReaderAccessibilityService.kt):

1. **Sender & Noise Filtering:**
   * Ignores messages sent by the user (accessibility bubble side/quote filtering), trusted senders, saved contacts (for standard chat text), WhatsApp verified business accounts/groups (for regular text, while still scanning for `.apk` & scam URLs), DLT promotional/service SMS (`-P`, `-S`, `-G`), legitimate carrier missed-call/balance notices (`isTelecomServiceMessage`), and WhatsApp system UI/call/reaction strings.
   * For transactional bank SMS senders (`-T`), extracts OTPs for `OtpManager` call-correlation without flagging legitimate bank alerts.
2. **Tier 1 — Deterministic Multilingual Rule Matrix (`checkFastDeterministicScam`):**
   * Evaluates text across **8 Indian languages** (English, Hinglish, Hindi, Marathi, Tamil, Telugu, Kannada, Malayalam) for `.apk` payloads, electricity disconnection threats, Bank/KYC/PAN/SIM blocks, KBC/lottery prizes, part-time/YouTube task scams (ignoring `youtube`/`telegram` inside URLs), traffic e-Challan frauds, CBI/Police/Digital Arrest threats, India Post/courier redelivery phishing, remote-access/OTP coercion, pre-approved loan/cashback phishing links, and embedded malicious URLs (`FraudDetectionEngine.findHighestRiskUrlInText`).
   * **Browser Push Spam Detection (`isBrowserSpam`):** Catches fake antivirus, virus infection, memory-full, and lottery notifications from browsers.
   * **Reverse-Credit Scam Detection (`isFakeCredit`):** Flags simulated bank-credit SMS sent from raw phone numbers or non-bank chat senders (`UNVERIFIED CREDIT MESSAGE`).
3. **Safe-Link Bypass for Bare Social & Clean URLs:**
   * Before invoking the neural model (which masks URLs to a generic `URL` token), `shouldBypassTfliteForSafeLinkMessage()` verifies whether a message is just a bare link or short caption (`<= 3` non-URL words / `< 25` non-URL chars) whose URLs are allowlisted (`Instagram Reels`, `YouTube Shorts`, `youtu.be`, `instagr.am`, `ig.me`, `fb.watch`, `t.me`, `t.co`, etc.) or score `0` in `FraudDetectionEngine`. Those resolve cleanly as `Safe` without false alarms.
4. **Tier 2 — On-Device Neural SLM (`TFLiteScamClassifier`):**
   * Evaluates novel or ambiguous multi-word messages locally via SentencePiece Viterbi tokenization (`vocab.txt`) and the quantized `A0908I.tflite` transformer (`optimalThreshold = 0.70f`). When all URLs in a longer message are already allowlisted, URLs are stripped before neural inference so the `URL` placeholder cannot bias the score.

---

## 🌐 False & Phishing Website Detection (LinkShield + Accessibility WebGuard)

EdgeGuard AI provides **dual-layer protection** covering links both **before they open** and **live inside browsers**:

### Layer A — Pre-Click Link Interception (`LinkShield`)
* **`LinkInterceptorActivity` (Default Browser Role):** Intercepts tapped `http`/`https` links before any browser renders them.
* **`LinkShieldAllowlist`:** Instant zero-latency pass-through for verified safe platforms, banks, `.gov.in`/`.nic.in` portals, search engines, payment gateways, and official shortlinks (`youtube.com`, `youtu.be`, `instagram.com`, `instagr.am`, `ig.me`, `facebook.com`, `fb.watch`, `t.me`, `t.co`, `lnkd.in`, `spotify.com`, etc.).
* **`LinkShieldScanner` Multi-Stage Inspection:**
  1. Runs `FraudDetectionEngine` heuristics on the initial URL.
  2. Resolves redirects with `OkHttp` (3s timeout), blocks dangerous executable downloads (`.apk`, `.zip`, `.exe`, `.dex`, `.iso`), and re-checks `LinkShieldAllowlist` on the final destination URL.
  3. Parses HTML titles, headings, forms, buttons, and OpenGraph tags (`Jsoup`), falling back to a hardened off-screen `WebView` (`2s` timeout, cookies/storage/file access disabled) for JS-rendered pages.
  4. Runs `FraudDetectionEngine.analyze(finalUrl, cleanText)` plus corroborated TFLite classification (requiring `pageAnalysis.score >= 20` and `prob >= 0.85f` to prevent false positives on ordinary websites).
* **`SafeBrowserLauncher` & `ScanOverlayActivity`:** Hands off cleared URLs to Chrome Custom Tabs (or fallback browser) with an embedded **"Scan with EdgeGuard"** toolbar shield action button (`ACTION_SEND` also scans any shared link or message text inside a bottom sheet).

### Layer B — Live Accessibility Browser Protection (`MessageReaderAccessibilityService.checkBrowserFraudWebsite`)
* Monitors active browsers (`Chrome`, `Samsung Internet`, `Firefox`, `Brave`, `Opera`, `Edge`, `DuckDuckGo`, `Vivaldi`, `UC Browser`, plus in-app WebViews in Facebook/Instagram).
* Extracts the active address bar URL (`extractBrowserUrl`), skips trusted domains and `LinkShieldAllowlist` hosts, collects visible rendered page text, and runs `FraudDetectionEngine.analyze(url, renderedText)` continuously as pages load or navigate.

### `FraudDetectionEngine` — 9-Layer Offline Forensic Scoring
1. **`@` Credential-Masking Traps (`CHECK 0`):** Detects `https://flipkart.com@evil-host.xyz` Basic-Auth URL masking (`+75`).
2. **Government Subdomain & TLD Spoofing (`CHECK 1–2`):** Flags fake `.gov`/`.nic` labels (`parivahan.gov.in.scam.com`) and spoofed Indian government services (Parivahan, e-Challan, PM-Kisan, UIDAI, Income Tax, EPFO, DigiLocker) outside `.gov.in` / `.nic.in` (`GOVERNMENT`, `+85`–`95`).
3. **Master Indian Bank Registry & Zero-Day NetBanking Traps (`CHECK 3–4`):** Protects 12 Public Sector, major Private, Payments, and Small Finance banks against unauthorized lookalikes and credential-harvesting forms asking for `MPIN`, `CVV`, `Customer ID`, or `Profile Password` (`BANK`, `+90`).
4. **Punycode / Homograph Spoofing (`CHECK 5`):** Flags `xn--` internationalized domain attacks (`+60`).
5. **Brand Hijacking, Compound Spoofing & Levenshtein Typosquatting (`CHECK 6`):** Detects exact embedded tokens, prefix/suffix lure combinations (`amazonsale.shop`, `flipkart:priyashopping.xyz`), URL path brand spoofing, and Levenshtein edit-distance lookalikes while protecting natural/generic words (`delivery`, `tomato`, `aroma`, `chroma`, `amazonia`, etc.).
6. **High-Risk Burner TLDs & E-Commerce Scam Signals (`CHECK 7–8`):** Combines disposable TLDs (`.top`, `.xyz`, `.shop`, `.click`, `.buzz`, etc.), brand-to-text mismatches, 95%–99% implausible discounts, unofficial Gmail/Yahoo support emails, and direct `@upi` payment traps.
7. **Unknown Website Payment Page Advisory (`CHECK 9`):** When an unfamiliar website presents checkout paths (`/checkout`, `/pay`, `/billing`) or payment fields (`Proceed to pay`, `Enter UPI ID`, `Card number`, `CVV`) without bank/brand/government spoofing, EdgeGuard surfaces an amber **`UNKNOWN WEBSITE`** advisory instead of falsely calling it a confirmed scam:
   > *"Unknown website, verify the originality of website before paying. Check for the originality of the website before making any payment."*

---

## 🔔 Multilingual Alerting & User Sovereignty Controls

Handled by [`AlertTranslationManager.kt`](./app/src/main/java/com/parv/safetexts/AlertTranslationManager.kt), [`AlertCardBuilder.kt`](./app/src/main/java/com/parv/safetexts/AlertCardBuilder.kt), and [`OverlayUtils.kt`](./app/src/main/java/com/parv/safetexts/OverlayUtils.kt):

* **6 Native Languages:** Every alert title, warning explanation, behavioral alarm, and action button is localized in **English, Hindi (हिंदी), Marathi (मराठी), Kannada (ಕನ್ನಡ), Tamil (தமிழ்), and Telugu (తెలుగు)**.
* **Visual Severity Distinction:**
  * **High-Risk Red Alert Cards / Overlays:** Used for confirmed scams, fake banks, counterfeit government portals, malicious APKs, RATs, Digital Arrest, and OTP theft (`#FF5252` / `#D32F2F`).
  * **Amber Payment Advisory (`UNKNOWN WEBSITE`):** Used for unverified storefronts/checkout pages (`#FFA000` / `#D97706`) in both live accessibility overlays and `LinkInterceptorActivity` / `ScanOverlayActivity`.
* **Fallback Notifications:** If overlay permission is not granted, `ScamAnalyzer` dispatches high-priority `SCAM_ALERTS` system notifications.
* **User Sovereignty Actions:**
  * `[DISMISS]` — Closes the alert without mutating rules.
  * `[LOOKS SAFE]` — Marks the message/URL as `FALSE_POSITIVE` in local Room DB and cache.
  * `[TRUST THIS SENDER]` / `[TRUST THIS SITE]` — Permanently whitelists trusted contacts or domains locally.
  * `[CANCEL INSTALL]` / `[INSTALL ANYWAY]` — Aborts rogue sideloads or grants a 60-second developer bypass window.
  * `[Go Back Safely]` / `[Looks Safe / Open Anyway]` — Pre-click browser handoff controls in `LinkInterceptorActivity`.

---

## 🛡️ Scam Vectors Protected

| Threat Category | Attack Vector Description | Primary Detection Layer |
| :--- | :--- | :--- |
| **Fake Instagram / Meta Ads Funnels** | Sponsored ads redirecting within 60s to Telegram/WhatsApp VIP trading or task groups/DMs. | UBA (`MessageReaderAccessibilityService`) |
| **Universal APK Trojans** | `echallan.apk`, `Wedding_Card.apk`, or sideloaded malware in chats, browsers, file managers, or downloads. | UBA + `ScamDetectionService` + `AppInstallReceiver` |
| **Counterfeit Govt Portals** | Fake Parivahan, e-Challan, PM-Kisan, UIDAI, Tax portals outside `.gov.in` / `.nic.in`. | `LinkShield` + Accessibility WebGuard (`FraudDetectionEngine`) |
| **Fake Bank / NetBanking Phishing** | Typosquatted or credential-harvesting banking pages requesting MPIN/CVV/User ID. | `LinkShield` + Accessibility WebGuard (`FraudDetectionEngine`) |
| **Unknown Checkout Websites** | Unfamiliar stores or payment pages requesting card/UPI payment. | `LinkShield` + Accessibility WebGuard (`UNKNOWN WEBSITE`) |
| **Brand Impersonation & `@` URL Tricks** | `flipkart.com@evil.xyz`, `amazonsale.shop`, subdomain/path spoofing, extreme discounts. | `FraudDetectionEngine` + `LinkShieldScanner` |
| **Electricity Disconnection** | Urgent power-cut threats demanding calls/payments to private numbers. | `ScamAnalyzer` (8 languages) |
| **Bank / KYC / PAN / SIM Block** | Urgent suspension threats urging users to click KYC links. | `ScamAnalyzer` (8 languages) |
| **Fake Lottery & Task Jobs** | KBC prize claims and YouTube like/subscribe prepaid task scams. | `ScamAnalyzer` + UBA Search Guard |
| **Digital Arrest & Law Enforcement** | CBI/Police/NCB arrest threats + banking app launch during >15m unknown video calls. | `ScamAnalyzer` + `ScamDetectionService` (`UsageStats`) |
| **Fake Transaction / Reverse-Credit** | Spoofed credit SMS from non-bank senders asking victims to "refund" via UPI. | `ScamDetectionService` + `MessageReaderAccessibilityService` |
| **Remote Access (RAT) & OTP Theft** | AnyDesk/TeamViewer installs or unknown calls correlated within 7m/1h of sensitive OTPs. | `AppInstallReceiver` + `AppPhoneStateReceiver` + `OtpManager` |
| **Sextortion Video Calls** | Incoming unsaved VoIP video calls before user exposes camera. | `ScamDetectionService` (`Notification.CATEGORY_CALL`) |
| **Courier / Loan / Helpline Traps** | India Post ₹5 redelivery links, 7-day loan APKs, fake Google search helpline & booking QR traps. | `ScamAnalyzer` + UBA Search Intent Scanner |

---

## ⚙️ Performance & Privacy Guarantees

* **Tier 1 (Deterministic Heuristics) Latency:** `< 0.1 ms`
* **Tier 2 (TFLite `A0908I.tflite`) Latency:** On-device INT8 quantized IndicBERT transformer (`maxLen = 128`)
* **Network Footprint:** `0 Bytes` telemetry/message upload (`LinkShieldScanner` fetches only the destination URL explicitly tapped or shared by the user via `LinkInterceptorActivity` / `ScanOverlayActivity` to inspect page headers and HTML locally)

---

## 🛠️ Prerequisites & Environment Variables

### 1. Development Prerequisites
* **Operating System:** Windows 10/11, macOS, or Linux
* **JDK:** Version **17**
* **Android Studio:** Ladybug (2024.2.1) or higher
* **Android SDK:** `compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`
* **Android NDK:** `26.0.10792818`

### 2. `local.properties` Configuration
Create or verify `local.properties` in the project root:
```properties
sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk
ndk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk\\ndk\\26.0.10792818
```

---

## 📦 Step-by-Step Setup & Build Guide

### 1. Clone the Repository
```bash
git clone https://github.com/parv55555/EdgeGuard-AI.git
cd EdgeGuard-AI
```

### 2. Build via Gradle Wrapper
```bash
# Windows
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease

# macOS / Linux
./gradlew assembleDebug
./gradlew assembleRelease
```
*Universal signed release APK output:* `app/build/outputs/apk/release/app-universal-release.apk`

---

## 📱 Device Permissions & Onboarding

For full protection across messaging, web links, calls, and behavioral funnels:

1. **Accessibility Service (`MessageReaderAccessibilityService`):** Enables live screen/chat reading, browser DOM/URL inspection, search intent warnings, pre-install APK interception, and cross-app scam funnel blocking.
2. **Notification Access (`ScamDetectionService`):** Monitors incoming SMS, WhatsApp, Telegram, VoIP calls, DownloadManager, and browser push spam notifications in real time.
3. **Default Browser Role (`LinkInterceptorActivity` — Link Shield):** Intercepts tapped `http`/`https` links before external browsers load them, scans via `LinkShieldScanner`, and safely hands off via `SafeBrowserLauncher`.
4. **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`):** Renders warning cards and `UNKNOWN WEBSITE` advisories directly over active apps.
5. **Usage Access (`PACKAGE_USAGE_STATS`):** Detects banking/UPI app launches during long unknown video calls for Digital Arrest protection.
6. **Phone State & Contacts (`READ_PHONE_STATE`, `READ_CONTACTS`):** Correlates unknown callers with sensitive OTPs and RAT installations while automatically skipping trusted saved contacts.

---

## 🧪 Running Automated Tests

```bash
# Run local JVM unit tests (ScamDetectionUnitTest, LinkShieldUnitTest, TokenizerUnitTest, TFLiteTest)
.\gradlew.bat testDebugUnitTest

# Run instrumentation tests on connected device/emulator
.\gradlew.bat connectedDebugAndroidTest
```

---

## 📂 Sample Data & Test Cases

Standardized evaluation datasets live in [`sample_data/`](./sample_data/):
* [`sample_data/scam_test_cases.json`](./sample_data/scam_test_cases.json)
* [`sample_data/scam_test_cases.csv`](./sample_data/scam_test_cases.csv)
* [`sample_data/README.md`](./sample_data/README.md)

---

## 📖 Technical Design Document

Full architectural specifications are available in:
👉 [**Technical Design Document (`TECHNICAL_DESIGN_DOCUMENT.md`)**](./TECHNICAL_DESIGN_DOCUMENT.md)

---

## 🔒 Privacy Policy & Zero-Cloud Guarantee

EdgeGuard AI runs **100% of message classification, behavioral tracking, and alert generation on-device**. No private messages, contacts, OTPs, or call logs are transmitted to external servers.

👉 **[Read the Full Privacy Policy](https://parv55555.github.io/EdgeGuard-AI-website/privacy-policy.html)**

---

## 📄 License & Attribution

Licensed under the **Apache License, Version 2.0**. See [`LICENSE`](./LICENSE) for details.

**Architected & Engineered by:** [Parv Khandelwal](https://github.com/parv55555)
