# Tint

A design system for Android (Compose), and a reference app that uses every part of it.

- `tint/` is the library: tokens, theme and components. It depends on Compose foundation only (no Material), so it can move to its own repo later without changes.
- `app/` is the reference app, `dev.tint.reference`. It covers the main patterns an app needs: home with a featured row, grouped lists, an object page, inbox with swipe to archive, settings, privacy with a PIN lock, a calendar agenda, charts, chat, create and pay sheets, and a gallery of all 22 components.
- `design/` holds the HTML showcase where the design was chosen (`design/showcase/index.html`, plain HTML; `scripts/shoot-showcase.sh` and `scripts/shoot-lab.sh` screenshot it), and `design/BRIEF.md` lists every pick. The showcase stops at round 4: later picks are in `design/BRIEF.md` and `TintConfig`.
- `.tastelab/` holds Tint's colours, phone styles and sketches for comparing variants in the browser (the `pick-design` skill).

## The design in one paragraph

Neutral surfaces, with colour coming from each object's own hue: one number generates its whole palette in OKLCH, so every hue has the same lightness. Capsule buttons, 28dp cards, roomy spacing, thin line icons, Funnel Display titles over Inter text, and snappy springs (stiffness 700, damping 0.82). Defaults are the user's locked picks (listed in `design/BRIEF.md`). Every pick can be changed live in the app under You → Appearance, and the app remembers the choice.

## Using the library

```kotlin
TintTheme(TintConfig()) {            // defaults = the locked picks
    Page(title = "Today") {
        item { Group { ListRow("Trip to Lisbon", subtitle = "12–18 March") } }
    }
}
```

Read tokens with `Tint.colors`, `Tint.type`, `Tint.shapes`, `Tint.spacing` and `Tint.motion`. Colour for an object comes from `Tint.colors.hue(h)`.

Motion has two springs: `Tint.motion.page()` moves whole surfaces (pages, sheets, dialogs, notices, expanding content) and never overshoots; `Tint.motion.spec()` is the character spring for small things (indicators, toggles) and may bounce, depending on the motion style.

| File | What is in it |
|---|---|
| `Color.kt` | `oklch()`, hue palettes, neutral sets for light and the three dark styles |
| `Theme.kt` | `TintConfig` (every pick), `TintTheme`, type, shapes, density, springs (`motionFor`) |
| `Icons.kt` | Line icons drawn from path data; stroke weight follows the theme. `TintIcon(name, paths)` draws an app's own icon the same way |
| `Basics.kt` | Text, `pressable` (spring scale, no ripple), buttons (Solid, Soft, Outline; a loading state), switch, segmented, chips, avatar, hue mark |
| `Structure.kt` | Page with a collapsing title and a top bar in four styles (`TopBarStyle`: Solid, Fade, Float, Tuck), `Group` (one card with dividers, for settings), rows, object card with icon chip, dock |
| `DockLine.kt` | `DockWork`: jobs still running line up in the dock (`Dock(work = ...)`), fill with their progress, tick and leave |
| `Scenes.kt` | `Stage`: a card that plays its own job, one picture per step: `TransferScene` with `TransferMeter` (bytes and speed), `ChecksScene`, `MarkScene`, `StopScene` |
| `Sections.kt` | `section` for lists: the stack look (separate tiles, count in the header, fold, "Show n more"); `StackColumn` for short non-lazy lists; the pinned capsule that names the section under the top bar |
| `Menu.kt` | `PopupMenu` anchored to the thing pressed (items, dividers, a choice row, colour swatches); `rememberMenuAnchor` |
| `Overlays.kt` | Heads-up notice (Pill) with Undo that swipes away, full-screen sheet, bottom dialog, action sheet, pull to refresh |
| `Inputs.kt` | Outlined field and expanding search (both on `TextFieldState`), inline and menu select, chip tabs, thin slider, stepper row, time input, PIN pad |
| `Feedback.kt` | Inline message, empty state, permission card, badges, gauge, steps bar, update button, task row, checkbox, timer, flashcard |
| `Data.kt` | Line chart with scrubbing, stat tiles, agenda calendar, bar chart |
| `Micro.kt` | `appear` (fade and lift in, staggered), `popOn` (swell when something is ticked or chosen), `RollingText` (digits roll when a count changes) |
| `Gestures.kt` | Hold to confirm, swipe a row, `bleed` for edge-to-edge carousels |
| `Stack.kt` | `PageStack` (push, pop, `popToRoot`) and `StackHost`: pages slide over, predictive back, and the card morph with the picked close |
| `Morph.kt` | `morphOrigin` and `morphFrom`: a page grows out of the card that opened it and shrinks back on Back |
| `Loading.kt` | `Blank` (a gap that says what it is waiting for), `Skeleton` and `SkeletonRows` (Frost, Focus or Glow while content loads), `LoadingBar` for a wait that can't be described |
| `Choice.kt` | `CheckRow` and `RadioRow` (Filled, Tinted or Row style), `RadioGroup`, `RatingNumbers` |
| `Fields.kt` | `PasswordField` with a strength meter, `CodeField` (capsule), `NoteField` (grows), `TagsField` with suggestions; all on `TextFieldState` |
| `Dates.kt` | `DatePicker`: a month grid with today ringed |
| `Steps.kt` | `PageDots` (stretch), `StepsHeader` (bar and "Step x of n"), `AccordionItem` (opens into a card) |
| `Selection.kt` | Selection mode (`rememberSelection`, header, floating action bar) and `ReorderColumn` (drag by the handle, Move up/down for TalkBack) |
| `Tooltip.kt` | `TooltipCard`: a first-run tip pointing at a control |
| `StopsSheet.kt` | `StopsSheet`: a bottom sheet that settles at Peek, Half or Full |
| `People.kt` | `AvatarStack`, compact activity feed rows |
| `Media.kt` | `MediaCard` (text on the picture), `FileTile` and `AddFileTile`, `DrawnPicture` placeholder |
| `Chat.kt` | `ChatMessage` in the flat style |
| `Details.kt` | `DetailsList` with dotted leaders |
| `RichText.kt` | Outlined `CodeBlock` and `Quote`, `codeSpan` for inline code |

## Build, test, run

Needs JDK 17 and the Android SDK with platform 37.1 (the Compose BOM requires it).

```bash
./gradlew :app:assembleDebug -PtintLocal   # debug APK, built against the tint/ sources
./gradlew :tint:testDebugUnitTest     # colour, motion, menu placement and section tests
scripts/ui-test.sh                    # instrumented UI tests (app/src/androidTest) in apksim
scripts/run-app.sh                    # build and open in apksim
scripts/run-app.sh release            # minified build: judge motion here, not in debug
scripts/motion-frames.sh /tmp/open "tap 179 300" 0.3 0.8   # slow animations 10x, act, capture frames; --reset restores speed
DEVICE="320x640@2" FONT=1.3 scripts/run-app.sh   # small screen, large text
```

### Tint as a package

Tint is published as `dev.tint:tint` to GitHub Packages (private). The app depends on the published version, `tint` in `gradle/libs.versions.toml`, the way any other app does; `-PtintLocal` switches it to the `tint/` sources (the scripts above pass it).

- **Release Tint:** bump `tint` in `gradle/libs.versions.toml` and push to main. CI tests and publishes that version, makes the release `tint-v<version>` with the AAR, then builds the APK against it. A version can be published only once.
- **Use it in another app:** add the repository and the dependency. Parcel's `settings.gradle.kts` is a complete, tested example (token from `TINT_PACKAGES_TOKEN`, `gpr.key` or `gh`, and `-PtintLocal`); the `tint` agent skill walks through it.

  ```kotlin
  // settings.gradle.kts, in dependencyResolutionManagement.repositories
  maven("https://maven.pkg.github.com/muthhukumar/tint") {
      content { includeGroup("dev.tint") }
      credentials { username = "muthhukumar"; password = System.getenv("GITHUB_TOKEN") ?: providers.gradleProperty("gpr.key").get() }
  }
  // app/build.gradle.kts
  implementation("dev.tint:tint:1.2.0")   // the `tint` version in gradle/libs.versions.toml
  ```

  Reading the package needs a token with `read:packages`: locally `gh auth refresh -h github.com -s read:packages` (this repo's settings read `gh auth token`); in another repo's CI, a classic token with `read:packages` saved as a secret.
- Library releases are marked pre-release so Parcel doesn't offer them as app updates.

Fonts (Funnel Display, Funnel Sans, Inter) are bundled under the SIL Open Font License; see `licenses/OFL-fonts.txt`.
