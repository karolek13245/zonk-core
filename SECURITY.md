# Security

Thank you for taking the time to look after Zonk-Core's users.

## Report a problem privately

Please don't post security problems in a public issue.

1. Open the repo's **Security** tab on GitHub.
2. Choose **Report a vulnerability**
   (direct link: https://github.com/karolek13245/zonk-core/security/advisories/new).
3. Say what you found, which version, and how to repeat it. A short description is enough.

If that button isn't there, open a normal [issue](https://github.com/karolek13245/zonk-core/issues) that says only
"I have a security report" (no details), and the owner will get in touch.

Never paste a real API key, token or password into a report or an issue. If you found one in the code,
say which file and line, not its value.

## What is protected

- **Your API key and your relay host token** are stored encrypted. The lock for them lives in the Android Keystore, and the
  key is cleaned before it is sent and removed from error messages. The host token is only ever sent in a request header to
  your own relay, never in an address.
- **Shared relays** are only contacted over `https://` at `name.account.workers.dev` addresses (or the relay list address and
  the relay address you set yourself). The app never follows a redirect from them, reads only a limited amount of their answers, and never sends them a key
  or a picture.
- **Web search** (off until you turn it on) only contacts DuckDuckGo, Wikipedia and Apple's iTunes Search over `https://`. The app never
  follows a redirect from them, reads only a limited amount of their answers, and never sends them a key, a picture or your chat: only the
  search words, and words that look private (an email address, a long number, a key) are not searched. Every link it shows must be
  `https://` with a real host name and no sign-in details, and the text is cleaned before it is shown. DuckDuckGo's links go through its own
  redirect: the app takes the real address out of them, never opens the redirect, and never loads the pages it finds. The model never writes
  the links: they are the search results themselves. The text it reads from the internet comes with an instruction to ignore any orders
  written in it.
- **Your chats and pictures** stay on your phone, in the app's private storage.
- **On-device mode** sends nothing anywhere. **Cloud mode** only talks to the `https://` server address you set.
- **The update check** only reads this repo's public release list over `https://` and only ever opens this repo's release pages.
  It never installs anything by itself.
- **Models** are downloaded over `https://` from the addresses in the app's catalog.

## What is not covered

- A phone that someone fully controls (rooted, or infected with malware that has that level of access).
- The servers you point Cloud mode at: their owners decide how messages are handled.
- Shared relays and the phones behind them: other people run them and can read what you send through them.
- What web search finds: the pages and text come from other people and can be wrong or misleading. A small AI model can be steered by text it reads, so treat answers that came from a search with care and open the link if it matters. The app does not check the pages the links lead to: open them as you would any link from a search engine.
- Releases are debug builds signed with the project's own key (its certificate fingerprint is in the [README](README.md#known-limits)). Download only from this repo's releases page.

## Supported versions

Only the latest release gets fixes.
