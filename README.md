# Flora Merge: Sanctuary Tycoon

A cozy merge-idle game: plant seeds, drag matching plants together, fill the Herbarium,
grow the World Tree and Rebloom your sanctuary.

- **`web/index.html`**: the whole game in one file. Open it in any browser to play.
- **`android/`**: the Android app (package `com.floramerge.sanctuary`): the same game, offline,
  in a small WebView app with no libraries and no permissions.
- **`tools/build-app-web.mjs`**: puts the game into the app (bundled fonts, the app bridge).
- **`store/`**: everything for the Google Play listing: icon, feature graphic, five phone
  screenshots, the listing text (`listing-en.md`) and the Play Console answers (`PLAY-CONSOLE.md`).
- **`PRIVACY.md`**: the privacy policy, for the Play Console.

## Building

Every push to `main` that touches the game or the app runs **Android build** on GitHub
Actions (free for a public repository). The newest build is kept on the **`builds`** branch:
the unsigned Play bundle (`.aab`) and a phone test copy (`.apk`, "Flora test", which installs
next to the Play version).

On a computer: `node tools/build-app-web.mjs`, then `cd android && ./gradlew bundleRelease`
(or open `android/` in Android Studio).

## Signing

The bundle is built **unsigned**. It is signed afterwards with the Play upload key
(`jarsigner`), and a phone test copy is made from it with `bundletool build-apks --mode=universal`.
The upload key is kept privately by the owner and never goes in this public repository.

## This version (closed test)

- No ads SDK yet: the **Sun Boost** is free, with its usual cooldown and daily limit.
- Nothing is sold: the VIP Action is bought with Eco-Gems.
- Real rewarded ads (AdMob, with the EU consent form) come in a later build, with an updated
  privacy policy.

© vbrainstorming. All rights reserved. The fonts (Poppins, Lora) are under the SIL Open Font
License: `android/app-web/fonts/OFL.txt`.
