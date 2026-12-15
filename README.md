# Prism OS Launcher

Prism is an Android launcher and desktop-style Home experience. The launcher currently includes Prism Modes, Home Studio, widget placement, notification and Control Centre surfaces, wallpaper themes, and Prism AI.

## Build

Requirements: Android SDK for API 36, JDK 17, and the Gradle wrapper included in this repository.

```bash
./gradlew testDebugUnitTest assembleDebug --console=plain
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Prism AI

Prism AI is local-first. Its built-in intent engine, learned shortcuts, and routine parser work on-device. An optional cloud engine can translate less rigid natural-language requests into Prism commands.

### Enable optional cloud mode

1. Create a GroqCloud account and an API key in the Groq console.
2. Open Prism AI, then **AI Engine**.
3. Enter the API key and keep the default model `openai/gpt-oss-20b`, then choose **Test**.
4. Choose **Save & enable**. Cloud mode can be turned off at any time with **Local only**.

Prism uses Groq's OpenAI-compatible Chat Completions endpoint. The default model is OpenAI's open-weight GPT-OSS 20B model hosted by Groq; it is not the proprietary ChatGPT service. Groq account eligibility and free-tier limits are controlled by Groq and may change. The application itself has no paid backend or subscription.

### Privacy and control boundary

- Cloud mode is off by default. In local-only mode, chat requests are not sent to Groq.
- When cloud mode is enabled, the current message, a short in-memory chat window, the active Prism mode/theme, basic device status, and a limited list of installed app labels are sent to Groq to interpret the request.
- The API key is encrypted at rest using AES-GCM with a key held by Android Keystore. It is never embedded in source code. No client-side storage can make a key impossible to extract from a rooted or compromised device.
- Model output is treated as untrusted data. Every proposed action must exactly match a strict local allowlist and is converted into a typed Prism command before execution; raw model text is never passed to the general natural-language parser. The model cannot run shell commands, arbitrary intents, scripts, or privileged settings writes.
- Only supported launcher actions are exposed: launching an installed app, opening Prism screens or Android settings pages, changing a built-in Prism theme/mode, and reading basic device status. **Every action proposed by cloud AI is shown in the chat and requires an explicit `confirm` or `cancel` response before execution.** Local Prism commands continue to use their existing local confirmation rules.
- Cloud history is kept only in memory for the active Prism AI session. Learned aliases remain on-device in the existing local memory store.
- If the cloud request fails, Prism reports the issue and falls back to the local command engine.

For production deployments, route provider requests through a trusted backend rather than distributing a long-lived provider key in a client application.

## Project scope

Prism remains a launcher app at this stage. ROM integration, privileged controls, full-device OTA, and device flashing are separate workstreams and are not performed by this launcher build.
