# Islam Basics — اسلام کی بنیادی باتیں

An Android app that teaches the basics of Islam step by step, in **Arabic with Urdu translation**:

| Topic | What you get |
|---|---|
| وضو Wudu | Every step with an animated figure, duas before and after |
| غسل Ghusl | Sunnah method and the 3 fard (Hanafi) |
| نماز Namaz | Full 2-rakat namaz, posture by posture, plus a rakat table for the 5 prayers |
| نمازِ جنازہ Janaza | 4 takbeers, sana, durood, and the duas for adults, boys and girls |
| نمازِ عید Eid | The 6 extra takbeers explained rakat by rakat |
| دعائیں اور کلمے | Duas library, the six Kalimas, Dua-e-Qunoot, and more |

### Memorising duas faster
* **Listen** — every dua is read aloud in Arabic (speed slider: slow → normal).
* **Listen & repeat** — the dua is split into short lines. Each line is read 1, 3 or 5 times, with a pause so you can repeat it aloud. The current line is highlighted.
* **Self-test** — words are hidden step by step (all words → every 2nd word → first word only → nothing). Tap a line to check yourself, then mark it ✓ memorised.

### Animations
The figure is drawn in code (`core/PoseFigure.kt`). It moves smoothly between postures: qiyam, ruku, sajdah, jalsa, tashahhud, salam, and the wudu/ghusl actions with water effects.

---

## Get the APK (no Android Studio needed)

1. Create a new repository on GitHub and push this folder:
   ```bash
   git init && git add . && git commit -m "Islam Basics app"
   git branch -M main
   git remote add origin https://github.com/<you>/IslamBasics.git
   git push -u origin main
   ```
2. Open the **Actions** tab. The *Build APK* workflow starts by itself (about 5 minutes).
3. Open the finished run and download **IslamBasics-apk**. Inside, `app-release.apk` installs on any phone running Android 7.0 or newer (allow "install unknown apps").
4. Optional: push a tag such as `v1.0.0` (`git tag v1.0.0 && git push --tags`). The APK is then attached to a GitHub Release.

## Build locally
Open the folder in Android Studio (Ladybug or newer, JDK 17) and press Run, or run `./gradlew assembleDebug`.

## Voice
The app uses the phone's Text-to-Speech engine. If you hear nothing for Arabic, install the Arabic voice:
**Settings → Accessibility/System → Text-to-speech → Google → Install voice data → العربية**. The app shows a button for this on the home screen.

**Adding a real Qari's recitation:** put an MP3 named after the dua id into `app/src/main/assets/audio/` (for example `audio/surah_fatiha.mp3` or `audio/janaza_dua_adult.mp3`). The app plays the recording instead of the synthetic voice automatically. Use only recordings you have permission to share.

## Content
All text is in `app/src/main/assets/content/`:
* `duas.json` — every dua: Arabic with harakat, transliteration, Urdu, English, source, and the memorisation lines
* `topics.json` — the step-by-step guides (each step names a posture and the duas to read)

You can edit these files without touching any code. The rulings follow **Hanafi fiqh**, which most people in Pakistan follow; where other schools differ, a note says so.

> ⚠️ Please have a qualified scholar or qari review the Arabic and the rulings before you publish the app publicly.

## Project structure
```
app/src/main/java/com/islambasics/app/
  MainActivity.kt
  core/   Models, ContentRepository (JSON loader), Reciter (voice), PoseFigure (animation), Fonts
  ui/     Theme, navigation, Home, Topic step player, Dua list, Dua detail / memorise
app/src/main/assets/
  content/  duas.json, topics.json
  fonts/    Amiri (Arabic), Noto Nastaliq Urdu  — SIL Open Font License
docs/UX_DESIGN.md   screen flow and learning sequence
```

Tech: Kotlin, Jetpack Compose, Material 3, Android TextToSpeech. Works fully offline and needs no special permissions.
