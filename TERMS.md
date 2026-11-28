# Zonk-Core Terms of Service

Version 1.5.0. Plain-language terms; they are also inside the app (Settings > About > Terms of Service).
These are not legal advice.

1. **What Zonk-Core is.** An app that runs open AI models on your phone and can talk to an AI server you point it at. Free software published at https://github.com/karolek13245/zonk-core.
2. **AI can be wrong.** Replies are written by an AI model and can be wrong, out of date or made up. Don't rely on them for medical, legal, financial or safety decisions.
3. **Your messages and privacy.**
   - On-device mode: messages are processed on your phone and are not sent anywhere.
   - Cloud mode: messages go to the server address you set. That server's owner decides how they are handled.
   - Shared relays: if you pick "Shared relays" in the model menu, the app asks a relay list for phones that other people share, picks one that works and sends your messages to it. If the relay list can't be reached, the app tries the relay you set under "Share this phone" and then the relay built into the app (zonk-relay.karol-zeczek2914.workers.dev). That relay, the phone behind it and its owner can read your messages and the replies, and they can see your internet address. The relay list can see your internet address too. Never send passwords, ID numbers or other sensitive information that way. Pictures are never sent.
   - Pictures you send to a picture model stay on your phone. They are not uploaded anywhere, and deleting a chat deletes its pictures. Pictures are not sent in Cloud mode.
   - Voice typing (the microphone button) uses your phone's own speech service and only listens while you have tapped the button. Zonk-Core does not record or keep your voice. On some phones that speech service sends your voice to its provider (for example Google); Zonk-Core shows a notice when that may happen. The words appear in the message box and are only sent when you send them.
   - Web search (off until you turn it on in Settings): when the AI needs to look something up, or you ask it to, the app sends the search words to DuckDuckGo (or to Wikipedia if DuckDuckGo can't answer), and to Apple's music search when it is about a song. Those services can see the words and your internet address. Your chat, your pictures and your keys are never sent. The AI reads the text it finds, which can be wrong or out of date, and the links under its answer are the search results themselves. Don't ask about private things you wouldn't type into a search engine.
   - Chat history is stored only on your phone; delete or archive chats in the Chats screen.
   - The server address you enter is stored in the app's private storage. The API key and the host token are stored encrypted; the lock for them is kept in Android's secure storage (the Keystore), not in the app's files.
   - Update check: when the app opens (at most every 6 hours) it asks GitHub for the newest release of Zonk-Core. GitHub can see your internet address. No chats or personal data are sent. You can turn this off in Settings.
4. **If you share your phone.** If you turn on sharing in the Host tab, your phone connects to the relay you set up and answers chats from other people through it. Their messages are processed by your phone, which uses its battery and can slow it down, and you are responsible for how you run your relay (a public relay can be used by strangers). Keep your host token and keys secret and don't use sharing to run anything illegal.
5. **Acceptable use.** Don't use Zonk-Core to break the law, to harass or deceive people, or to create sexual content involving minors or intimate images of real people without their consent.
6. **Models and licenses.** Models belong to their makers and have their own licenses, which you agree to when you download them. The list is in the app.
7. **Open-source software.** Zonk-Core's own code is under the MIT License (the LICENSE file at https://github.com/karolek13245/zonk-core). It is built with llama.cpp (MIT License, Copyright (c) 2023-2026 The ggml authors) and with Android Jetpack, Jetpack Compose, Kotlin and kotlinx.coroutines (Apache License 2.0). The full notices are in THIRD_PARTY_NOTICES.md in the same place.
8. **No warranty.** The app is provided "as is". To the extent the law allows, the makers are not responsible for losses from using it.
9. **Changes and contact.** These terms may change with updates. Questions: https://github.com/karolek13245/zonk-core/issues
