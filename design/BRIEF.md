# Design brief (self-prompt), round 2

Round 1 (five moon-themed systems) was rejected as **too curvy and too generic**.
"Elegant", "pretty" and the moon motif are dropped. This round is still clean-room: no
existing apps, design systems or templates on this machine were opened.

## What "good" means here
- A **concept**: each system has a clear idea that drives every decision, not a palette swap.
- **Tight geometry**: corners from 0 to 16px. Shape comes from grid, rules and type, not from roundness.
- **Real hierarchy**: big numerals and headlines, small quiet labels, generous but purposeful spacing.
- **Material-true motion**: each system moves like what it is made of (glass doesn't spring, paper doesn't bounce).
- Black, white and grey base, plus **one** accent per variant.
- Content is generic app content (dashboard, product detail, settings, components), so it works for any category.

## The five systems
| System | Concept | Type | Corners | Motion | Variants |
|---|---|---|---|---|---|
| **Grid** | Swiss utility: visible grid, hairline tables, huge tight numerals | Instrument Sans + Geist Mono | 8 / 6 / 4 | Straight to target, quint-out 260ms | Paper · Carbon · Vermilion |
| **Console** | Pro tool: dense, dark, 1px borders, mono data, command bar, keyboard hints | Geist + Geist Mono | 12 / 9 / 6 | Near-instant, 120 to 160ms | Ember · Mint · Mono |
| **Press** | Poster and newsprint: condensed headlines, thick rules, one spot colour | Archivo (condensed and normal) | 0 | Presses invert instantly, hard slides | Newsprint · Night · Highlighter |
| **Device** | Industrial hardware: keys that travel, dot-matrix display, knob, LEDs | Space Grotesk + Doto | 16 / 12 / 7 | Sprung mechanism, small fast overshoot | Aluminium · Obsidian · Lab |
| **Bit** *(wildcard)* | One-bit: two colours, dithering, hard offset shadows, pixel face | Pixelify Sans + Geist Mono | 0 | Stepped, frame by frame | Classic · Inverse · Blueprint |

## Shared token contract (unchanged, platform-neutral)
`bg, surface, surface2, ink, ink2, ink3, line, accent, onAccent, error` · `radius.lg/md/sm` ·
`font.display/body/mono` · `motion.ease/duration` · `elevation` · `press` (scale, travel or invert).

## Screens shown for each system
Home (a hero unique to the system, quick actions, an activity list, the system's own nav) ·
Product detail (colour swatches, edition picker, accordion, quantity stepper, add to cart) ·
Settings (segmented control, switches, slider, field) ·
Components (buttons, chips, tabs, checkbox and radio, a field with validation, progress, badges, skeleton, toast, sheet).

## Phase 2 is unchanged
A new Android Compose app built from scratch on the picked system, released through Parcel from a private repo.

---

# Round 3: Plain (current)
Round 2 was set aside. The user pointed at the Claude app and Google Antigravity as the target feel:
*not flashy; being normal is what makes it look good.* No branding from either app is copied.

**Plain** is one quiet system, with controls instead of five competing concepts:
- **Mode** Light / Dark · **Accent** Graphite / Blue / Orange · **Corners** 8 / 12 / 16 (default 12).
- Inter only; sizes 28, 22, 16, 15, 13 and 12; weights 400, 500 and 600.
- Neutral greys; the accent appears once per screen (the main action and selection).
- 1px borders before shadows; shadows only on floating layers (menu, sheet, dialog, composer).
- Motion: 180 to 220ms `cubic-bezier(.2,0,0,1)`; sheets 380ms `cubic-bezier(.32,.72,0,1)`; no bounce.
- Every control has hover, pressed, focus, disabled, loading and error states.
- Shown on Android phones (home, chat composer, project with tabs and menu, settings, components) and in a responsive web or desktop window.

---

# Round 4: Tint (current)
Round 3 (Plain) was rejected along with everything before it: "ignore all my constraints, build a truly new, good design system."

**Diagnosis:** rounds 1 to 3 were re-skins of one generic skeleton (a greeting, four quick-action icons, a list, a tab bar) shown as static mock-ups.
Round 4 changes the *structure and behaviour*, not just the skin.

**Tint: four ideas that drive everything**
1. **Colour means something.** Each object (project, note, trip, payment) carries its own hue. One number generates its whole palette
   (surface, surface 2, ink, ink 2, accent and on-accent, in light and dark) through OKLCH. Chrome stays neutral; colour is identity.
2. **Cards become pages.** Tapping a card expands that same card into the full page, with no jump cut. Back folds it home.
3. **Springs, not curves.** Motion tokens are physical springs (stiffness, damping ratio). They map 1:1 to Compose `spring()` and to CSS `linear()`.
4. **One dock in thumb reach.** No tab bar. A floating dock holds navigation, search and create, and steps aside when you go deeper.
5. **Two volumes of type.** Funnel Display for objects and numbers, Funnel Sans for UI. Nothing in between.

It's delivered as a working prototype: morphing cards, swipe to archive with undo, search, a create sheet that re-tints live,
and the spring tuner driving the prototype.

## Round 4, iteration 2 (Tint v2)
Feedback: likes the direction. **Approved:** the floating dock, the animations, the settings layout. **Change:** the bottom sheet (the fully tinted floating sheet).
**Add:** more iPhone feel and much more UI variety, so the user can pick and swap parts.
- New sheet: an iPhone-style page sheet (the screen behind scales back), Cancel / title / Add bar, a live preview card, grouped form rows,
  a wheel picker and drag-to-dismiss. Floating and full-screen styles are offered as variants.
- iPhone feel: Dynamic Island frame, large titles that collapse into a blurred bar, push pages with parallax and left-edge swipe back,
  long-press context menus, iPhone-style alerts and action sheets, hold-to-confirm, island notices.
- New screens: calendar (week strip and timeline), insights (bars, ring, stacked bar, heatmap), chat, pay sheet, welcome pager, privacy.
- A variant picker under the phone: Sheet, Notices, Home layout, Cards, Inbox rows, Colour strength, Shape, Type. Each pick drives the
  phone live, and the page collects the picks into a copyable line.

## Round 4, iteration 3 (Tint v3)
Feedback on v2: mixing in iPhone patterns doesn't feel good. **Prefer the Android feel of v1.** The user likes choosing between variants; do more of that.
**Picks locked as defaults:** Sheet Full screen, Notices Island (now growing from the punch-hole camera), Home Featured, Cards Quiet,
Inbox Grouped, Colour Soft, Shape Capsule, Type Mixed, dark mode.
- Remove the iPhone touches: Dynamic Island frame, labelled back buttons, centred bar titles, receding page sheet, iPhone alert and action sheet,
  wheel picker. Replace them with Android patterns: punch-hole frame, back-arrow top bar with left-aligned title, full-screen dialog, M3-style dialog,
  bottom action sheet, calendar-grid date picker, predictive back (the page shrinks as you swipe from either edge), pull to refresh.
- New variant groups (refinements of the picks): Dark style, Accent, Featured row, Quiet accent, Hold menu, Page motion, Dialogs, Loading,
  Density, Icons, Switches, Confirm pay. The picks already made stay in the picker so they can still be changed.

## Component lab (round 4, v3)

The user asked for the components their other apps share. A keyword scan of 32 apps (Android, web, Tauri, Swift; it skipped weave, weave-program and m3kit, which are design systems) found these, ordered by how many apps use them: text fields (28), switches (25), inline messages (24), dialogs and toasts (19), progress rings (19), permission asks (19), segments and tabs (17), charts (17), selects (17), calendars (16), plus search, sliders, time pickers, PIN pads, timers, flashcards, task rows, badges, empty states and update buttons. The showcase has a lab with 22 of them, each live with three variants. The picks go into the copyable line. The counts come from keyword matches, so treat them as rough.

## Locked picks (2026-12-23, after round 3)

Screens: dark style Graphite, accent Ink, featured row Peek, quiet accent Icon chip (Edge was picked, then withdrawn on 2026-12-24: no left strips or edge lines anywhere), hold menu Popup (was Sheet; changed 2026-12-24, and every options menu is now an anchored popup), page motion Slide over, dialogs Bottom, loading Blur, density Roomy, icons Thin, switches Pill, confirm pay Hold, sheet Full screen, notices Heads-up in the Pill style (2026-12-24), home Featured, cards Quiet, inbox Grouped, colour Soft, shape Capsule, type Mixed, dark mode.

Components: text field Outlined, search Icon (expands), select Inline, filter chips Solid, tabs Chips, slider Thin, stepper Settings row, time picker Type it, PIN pad Round, inline message Tinted, empty state Illustrated, permission ask Card, badges Soft, progress ring Gauge, progress bar Steps, update button Fill, task row Circle, chart Line, stat tiles Change, calendar Agenda, timer Ring, flashcard Reveal, heads-up notice Pill, profile header Centred. Base components (picked 2026-12-24, mobile only): buttons Soft, checkbox and radio Tick only, date picker Month, password Meter, code entry Capsule, long text Grows, tags Suggested, rating Numbers, selection mode Floating, page dots Stretch, accordion Card, multi-step header Bar, tooltip Card, skeleton Blur, bottom sheet with stops Stops, loading indicator Bar, avatar group Stack, activity feed Compact, media card Text on picture, chat Flat, details list Dotted, file row Tiles, rich text Outline, reorder list Handle.


Round 5 (2026-12-24, tried on the phone; these replace the round-4 picks for the same components): card close Melt (chosen after the fix for the back arrow, which had skipped the close animation), skeleton Frost (reworked on request: Glow's colour on the blurred placeholder, with one sweeping sheen and no pulsing), search Lifted, inline message Wash, permission ask Spotlight, checkbox and radio Filled, reorder list Ranked. Selection mode now animates: the header slides in, checks grow in, rows tint, removed rows shrink away.

Grouping (2026-12-24): settings keep the one-card group with dividers. Every other list uses the **stack**: each row its own tile, 3dp apart, only the outer corners fully round, a header with a count that folds the section, and "Show n more" after five rows.

Round 6 (picked 2026-12-25): top bar **Fade**. The user didn't like how the top bar looks once a page scrolls (a solid surface block with a straight edge that cuts the rows). Four styles, switched under Components → Round 6: **Solid** (the look until round 6), **Fade** (the bar keeps the page colour and fades out below its edge), **Float** (arrow, title and actions in a floating capsule like the dock), **Tuck** (Fade that slides away while scrolling down and returns on scroll up). Compared two at a time in TasteLab: Fade beat Float and Tuck, and Tuck beat Float. The sketch is `.tastelab/top-bar.html`.

Round 7, "show the work" (picked 2026-12-25). The user liked that the omp harness shows every step it takes, in a form that fits the step, where others hide it behind a spinner, and wanted that in this design language. Three moments, three versions each, compared in TasteLab on Parcel's screens:

- A job with steps: **Scenes** (the card becomes a stage of the same size, and each step is its own picture). Beat **Trail** (every step stays as a line and folds to its result) and **Ticker** (the button itself says the step).
- Looking something up: **Blanks** (the finished layout at once, each gap saying what it waits for). Beat **Answers** (questions answered one by one) and **Sentence** (a paragraph that writes itself).
- Work you walked away from: **Line-up** (the jobs' marks queue in the dock and fill up). Beat **Speak** (the tab widens to say each step) and **Perch** (a line of words over the dock).

Pictures of the work won each time; the options built on a line of text won nothing. In Tint these are `Stage` with its scenes (`Scenes.kt`), `Blank` (`Loading.kt`) and `Dock(work = ...)` (`DockLine.kt`). They have no `TintConfig` switch: only the pick was built. Frost stays for content when nothing more is known, and `LoadingBar` for a wait that really can't be described. Beyond the sketch: on phones too narrow for every mark, waiting jobs become a "+n" mark, and a 320dp phone shows the running one only. The sketches are `.tastelab/job.html`, `lookup.html` and `dock.html`.

These are the defaults in the showcase (storage key tint4-picks). The round-3 page is kept as round4-tint-v3.html.

## Android reference app (Phase 2, started 2026-12-23)

Built from scratch in `tint/` (library, Compose foundation only) and `app/` (`dev.tint.reference`). Every pick above is a `TintConfig` field; the defaults match this list, and You → Appearance switches them live. Not built yet: the card-to-page shared-element morph (pages slide over instead), and predictive back is coded but could not be tried with a real edge swipe in apksim.
