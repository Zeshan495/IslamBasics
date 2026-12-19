# Islam Basics — اسلام کی بنیادی باتیں · UX Design

Audience: Urdu-speaking children and adults in Pakistan, many not used to apps.
Goals: learn each act of worship **in the right order**, **see** it (animated figure),
**hear** it (Arabic voice), and **memorise** the duas quickly through listening and repeating aloud.

## 1. Learning sequence

Home shows a numbered path. Each lesson depends on the one before it:

| # | Lesson | Why this order |
|---|--------|----------------|
| 1 | وضو (Wudu) | Needed before every namaz |
| 2 | غسل (Ghusl) | Complete purity, needed in some situations |
| 3 | نماز (Namaz) | Uses the wudu; teaches Sana, Fatiha, Tashahhud, Durood, and other duas |
| 4 | میت کا غسل (Ghusl-e-Mayyit) | Builds on ghusl; comes before the funeral prayer, with the kafan |
| 5 | نمازِ جنازہ (Janaza) | Builds on namaz: 4 takbeers, no ruku or sajdah |
| 6 | عید کی نماز (Eid) | Builds on namaz: extra takbeers |
| 7 | تسبیح / دعائیں اور کلمے | Library: memorise every dua and kalima by voice |

Order comes from `topic.order` in `topics.json`. The first unfinished lesson shows the badge
"یہاں سے شروع کریں" (start here) or "جاری رکھیں" (continue).

## 2. Screen map & navigation

```mermaid
flowchart TD
    H[Home<br/>بسم اللہ header · voice banner · learning path 1→6] -->|tap lesson card| T
    H -->|دعائیں یاد کریں| L[Dua list<br/>category chips · ✓ badges]
    T[Lesson / step player<br/>tabs: طریقہ · مسائل و معلومات] -->|swipe or پچھلا / اگلا| T
    T -->|خودکار| A((Auto-play:<br/>recite → wait → next step))
    T -->|tap dua card| D
    T -->|یاد کریں| M
    T -->|last step → مسائل tab → اگلا سبق| T2[Next lesson]
    L -->|tap card| D
    D[Dua detail<br/>tab 1: مکمل دعا] --> M[tab 2: یاد کریں<br/>listen & repeat line by line]
    M --> X[tab 3: خود کو آزمائیں<br/>hide words · tap to reveal · ✓ memorised]
```

Routes: `home`, `topic/{id}`, `duas`, `dua/{id}` (opens on the full view), `memorise/{id}` (same screen, opens on the memorise tab).

```
Home ─┬─ 1 Wudu ─┐
      ├─ 2 Ghusl │   Step player  ──▶ Dua detail ─▶ Memorise ─▶ Self-test
      ├─ 3 Namaz ├──▶ (pager)      ──▶ مسائل tab ──▶ Next lesson
      ├─ 4 Ghusl-e-Mayyit
      ├─ 5 Janaza│
      ├─ 6 Eid ──┘
      └─ Duas & Kalimas library ──▶ Dua detail …
```

## 3. Screens

**Home**
- Green gradient header with 8-point stars, Arabic Bismillah in gold, the app name in Urdu, and an "Aa" button that switches text size between 1.0×, 1.15× and 1.3×.
- If the phone has no Arabic TTS voice, a "آواز کی ترتیب" banner appears. Its button calls `openVoiceInstaller()`.
- Learning path: one numbered star per lesson, joined by a gold line, with a card beside it showing the Urdu title, English subtitle and a progress bar (steps viewed / total). The star turns gold and a ✓ appears when the lesson is complete.
- Card for the dua library, showing how many duas the user has memorised.

**Lesson (step player)**: the main screen of the app
- Tabs: `طریقہ` (steps) and `مسائل و معلومات` (intro, rakat table, rulings, source, next-lesson button).
- Fixed strip: "مرحلہ 3 / 14" with a gold progress bar.
- HorizontalPager with one page per step:
  - The 260 dp `PoseFigure`. A page that is sliding in keeps the previous pose, then animates into its own pose once the swipe settles, so the figure "moves" from one step to the next.
  - A pill with the pose name, the numbered step title (Urdu, with English below), the Urdu instruction at 18 sp, a gold repeat chip (e.g. "3 بار"), and the English instruction in small text.
  - A card for each dua in the step: Arabic, transliteration, Urdu meaning, ▶ سنیں, and یاد کریں.
- Bottom bar: `پچھلا` · `خودکار` (auto play) · `اگلا`. On the last step, `اگلا` becomes `مسائل` and opens the notes tab.
- Auto play: recite each dua in the step, wait until `playing` is null, pause 1.5 s, then go to the next step. A step with no duas waits 4 s. Auto play stops at the last step, on manual navigation (it restarts on the new step), or when the user switches tabs.

**Dua detail**: three tabs
1. `مکمل دعا`: "when to read" pill, Arabic at 30 sp, transliteration, ▶ play the whole dua, speed slider (آہستہ ↔ تیز, 0.5–1.2), Urdu and English translations, category and source. Duas without Arabic (niyyah) show the Urdu text only.
2. `یاد کریں`: listen and repeat (see §5).
3. `خود کو آزمائیں`: self-test (see §5).

**Dua list**: category chips (`سب` plus `Categories.titleUr`), cards with the title, English name and category, a one-line Arabic preview, a ▶ quick-listen button, and a ✓ badge for memorised duas.

## 4. Visual language

| Token | Value | Use |
|---|---|---|
| Green | `#0F4C3A` | primary, headers, buttons, titles |
| Green dark | `#0A3628` | gradients |
| Green soft | `#DCEDE5` | info cards, auto-play off |
| Gold | `#E9C46A` | accent, progress, active line border, stars |
| Gold soft | `#F8EDCB` | chips, active line background, voice banner |
| Cream | `#FBF7EE` | background |
| White | `#FFFFFF` | cards |
| Ink / Muted | `#1F2A26` / `#66736E` | text |
| Stop red | `#B5542F` | "روکیں" button |

- Cards have 20 dp corners and a 1 dp beige border. The playing card has a 2 dp gold border.
- Islamic geometry: an 8-point star (two overlapping squares) drawn with Canvas, used in headers, section titles, path numbers and note bullets. The app has no image assets.

**Typography**
- Arabic: Amiri at 26–30 sp, line height 1.9×, its own `Text` with `TextDirection.Rtl`, centred.
- Urdu: Noto Nastaliq at 15–21 sp, line height 2.0×. Every Material typography style is switched to Nastaliq with a 1.9× line height so that buttons and tabs do not clip it.
- English sub-labels and transliteration: system sans at 11–15 sp. Transliteration is italic and LTR.

## 5. Memorisation interaction

1. **Listen & repeat**: choose how many times each line repeats (1 / 3 / 5), set the speed, then press "سنیں اور دہرائیں". This calls `speakLines(dua.id, lines, ARABIC, repeatEach, pauseMs = 1500)`. The 1.5 s silence after each line is for the learner to repeat it aloud.
   - While a line plays, its card turns gold with a larger font, shows a "دہرائیں 2/3" pill, and the list scrolls to it.
   - Each line also has its own ▶ button (key `id#index`) to drill that line alone.
2. **Self-test (active recall)**: there are four levels: show all → hide every 2nd word → first word only → hide all. Hidden words are replaced by tatweel blanks (ـــــ). Tapping a line reveals it; tapping again hides it. "مشکل کریں" moves to the next level. The ▶ button on each line gives a spoken hint.
3. **"میں نے یاد کر لیا"** marks the dua as memorised (in memory). It shows a ✓ in the list and on the step cards, along with an encouragement to revise daily.

## 6. Accessibility & comfort

- The whole UI is RTL (`LocalLayoutDirection = Rtl`). Back and forward arrows are auto-mirrored. Pager direction follows RTL.
- Large text: the system font scale is respected, and the in-app "Aa" button multiplies it by up to 1.3×.
- Slow speech: the default rate is 0.8, and the slider goes down to 0.5.
- Big tap targets of at least 48 dp. The bottom navigation is reachable with one thumb.
- Every label is Urdu first, with English as a small secondary line, so the app works for non-readers of English.
- Audio stops whenever the user leaves a screen or switches tabs (`DisposableEffect` → `reciter.stop()`).
- Empty or missing content shows a friendly message with a star instead of crashing.

## 7. Code map (`app/src/main/java/com/islambasics/app/ui/`)

| File | Contents |
|---|---|
| `App.kt` | `IslamBasicsApp()` (theme, RTL, text scale, NavHost), `Routes` |
| `Theme.kt` | `AppColors`, `IslamTheme`, `LearningProgress` (viewed steps, memorised set, text scale) |
| `Components.kt` | `ArabicText`, `UrduText`, `LatinText`, `EightPointStar`, `AppHeader`, `SectionTitle`, `AppCard`, `Pill`, `VoiceSetupBanner`, `SpeedControl`, `PlayButton`, `DuaCard`, `EmptyMessage` |
| `HomeScreen.kt` | header, learning path, library card |
| `TopicScreen.kt` | step pager, auto play, step controls, notes tab, `InfoTableView` |
| `DuaScreen.kt` | full view, memorise tab, self-test tab |
| `DuaListScreen.kt` | category filter and list |

Progress is kept in memory only. It could later be persisted with DataStore (a new dependency) or SharedPreferences.
