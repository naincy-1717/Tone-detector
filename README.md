# Tone Detector (Android — Gemini AI)

An Android application built with **Kotlin** and **Jetpack Compose** that uses the **Google Gemini API (`gemini-3.5-flash-lite`)** to analyze text messages and chat logs, uncover emotional subtext, explain linguistic cues, and suggest clearer or warmer replies.

---

## Why Tone Detector?

Text messages strip away vocal tone, facial expressions, and body language—making short replies (`"Sure."`, `"Fine."`, `"k"`), trailing periods, and emojis easy to misread. Unlike basic sentiment tools that only label text as *Positive* or *Negative*, **Tone Detector** evaluates conversation context and relationship dynamics to decode what the sender really meant.

---

## Key Features

* **Contextual Tone Analysis:** Evaluates messages using relationship context (**Friend**, **Partner**, **Work / Boss**, or **Family**) to detect nuanced tones such as *Warm, Passive-Aggressive, Sarcastic, Defensive, Urgent, Anxious,* or *Dismissive*.
* **Structured AI Insights:** Uses Gemini's `responseSchema` to return clean, predictable JSON containing:
  * **Primary Tone Badge** (color-coded by sentiment) & **Confidence Score**
  * **Why It Sounds This Way:** Breakdown of punctuation, word choice, brevity, and emoji cues
  * **Clearer / Warmer Alternative:** Context-aware rewrite suggestion
* **Dual Input Modes:**
  * **Paste Message:** Paste a single text or a back-and-forth exchange (includes a 1-tap **Try Sample** button).
  * **Upload Chat (`.txt`):** Import exported WhatsApp or text chat logs directly from phone storage.
* **AMOLED Pitch-Black UI:** Full edge-to-edge `#000000` dark interface paired with a custom adaptive vector speech-bubble and soundwave launcher icon.

---

## Architecture & Gemini API Pipeline

```text
+------------------------------------------------------------------+
| 1. UI LAYER (MainActivity.kt - Jetpack Compose)                  |
|    - Paste Message / .txt File Picker (Storage Access Framework) |
|    - Relationship Context Chips (Friend, Partner, Work, Family)  |
|    - Color-Coded Tone Badge, Explanation & Rewrite Card          |
+--------------------------------+---------------------------------+
                                 |
                                 v
+------------------------------------------------------------------+
| 2. NETWORK & INFERENCE LAYER (Kotlin Coroutines + REST API)      |
|    - Sends systemInstruction + user message + relationship       |
|    - Endpoint: [generativelanguage.googleapis.com/v1beta/](https://generativelanguage.googleapis.com/v1beta/)         |
|      models/gemini-3.5-flash-lite:generateContent                |
|    - Enforces strict JSON via responseMimeType & responseSchema  |
+--------------------------------+---------------------------------+
                                 |
                                 v
+------------------------------------------------------------------+
| 3. SECURITY LAYER (local.properties + BuildConfig)               |
|    - Reads GEMINI_API_KEY at compile time without hardcoding     |
|    - local.properties is excluded from Git via .gitignore        |
+------------------------------------------------------------------+
```

---

## Tech Stack

* **Language:** Kotlin
* **UI Framework:** Jetpack Compose (Material 3, Edge-to-Edge Dark Theme)
* **AI Model:** Google Gemini Developer API (`gemini-3.5-flash-lite`)
* **Networking & Async:** Android `HttpURLConnection`, `org.json`, Kotlin Coroutines (`Dispatchers.IO`)
* **Build System:** Gradle Kotlin DSL (`build.gradle.kts`), Min SDK 26 (Android 8.0+)

---

## Project Structure

```text
Tone-detector/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/tonedetector/
│   │   │   └── MainActivity.kt        # Compose UI, file picker & Gemini REST integration
│   │   ├── res/
│   │   │   ├── drawable/              # Custom vector speech-bubble & soundwave icon
│   │   │   └── mipmap-anydpi-v26/     # Adaptive launcher icon XMLs
│   │   └── AndroidManifest.xml        # INTERNET permission & MainActivity declaration
│   └── build.gradle.kts               # Compose dependencies & BuildConfig API key setup
├── gradle/
├── .gitignore                         # Keeps local.properties and build artifacts private
└── README.md
```

---

## Setup & Installation

### 1. Prerequisites
* **Android Studio** (latest stable version) with JDK 17+
* A physical Android device (Android 8.0+) or Android Emulator
* A free **Gemini API Key** from [Google AI Studio](https://aistudio.google.com)

### 2. Clone the Repository
```bash
git clone [https://github.com/naincy-1717/Tone-detector.git](https://github.com/naincy-1717/Tone-detector.git)
cd Tone-detector
```

### 3. Configure Your Gemini API Key
1. Open or create the `local.properties` file in the root directory of the project (this file is automatically ignored by Git).
2. Add your Google AI Studio API key on a new line:
   ```properties
   GEMINI_API_KEY=your_actual_google_ai_studio_api_key_here
   ```
3. In Android Studio, click **Sync Project with Gradle Files** so `BuildConfig.GEMINI_API_KEY` is generated.

### 4. Build & Run
1. Connect your Android phone via USB (with **USB Debugging** enabled in Developer Options) or launch an emulator.
2. Select your device in the top toolbar and click **Run (`▶`)**.
