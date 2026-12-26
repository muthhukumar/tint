# Tint

A design system for Android (Compose), and a reference app that uses every part of it.

- `tint/` is the library: tokens, theme and components. It depends on Compose foundation only (no Material), so it can move to its own repo later without changes.
- `app/` is the reference app, `dev.tint.reference`. It covers the main patterns an app needs: home with a featured row, grouped lists, an object page, inbox with swipe to archive, settings, privacy with a PIN lock, a calendar agenda, charts, chat, create and pay sheets, and a gallery of all 22 components.
- `design/` holds the HTML showcase where the design was chosen (`design/showcase/index.html`, plain HTML; `scripts/shoot-showcase.sh` and `scripts/shoot-lab.sh` screenshot it), and `design/BRIEF.md` lists every pick. The showcase stops at round 4: later picks are in `design/BRIEF.md` and `TintConfig`.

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

Needs JDK 17 or newer and the Android SDK with platform 37.1 (the Compose BOM requires it).

```bash
./gradlew :app:assembleDebug          # debug APK, built against the tint/ sources
./gradlew :tint:testDebugUnitTest     # colour, motion, menu placement and section tests
scripts/ui-test.sh                    # instrumented UI tests (app/src/androidTest) in apksim
scripts/run-app.sh                    # build and open in apksim
scripts/run-app.sh release            # minified build: judge motion here, not in debug
scripts/motion-frames.sh /tmp/open "tap 179 300" 0.3 0.8   # slow animations 10x, act, capture frames; --reset restores speed
DEVICE="320x640@2" scripts/run-app.sh # small screen
```

The scripts in `scripts/` use the author's local `apksim` / `kit emu` tooling and are optional; building the library and reference app needs only the Android SDK.

### Using it from source or a release

The version is `tint` in `gradle/libs.versions.toml`. Pushing to `main` tests and publishes `dev.tint:tint` to GitHub Packages and attaches `tint-<version>.aar` to a GitHub Release `tint-v<version>` (a pre-release, so update apps don't offer it as an app update).

- **Fork or clone this repo:** `app/` already builds against the `tint/` sources. To use the library in another project, include this repo as a composite build:

  ```kotlin
  // settings.gradle.kts
  includeBuild("../tint") {
      dependencySubstitution { substitute(module("dev.tint:tint")).using(project(":tint")) }
  }
  // app/build.gradle.kts
  implementation("dev.tint:tint:1.5.2")   // the `tint` version in gradle/libs.versions.toml
  ```

- **Use a release:** download `tint-<version>.aar` from [Releases](https://github.com/muthhukumar/tint/releases) and add it to your project's dependencies.
- **GitHub Packages:** `dev.tint:tint` is also published there, but reading it needs a token with `read:packages`.

## License

MIT. See [LICENSE](LICENSE). Fonts (Funnel Display, Funnel Sans, Inter) are bundled under the SIL Open Font License; see `licenses/OFL-fonts.txt`.
