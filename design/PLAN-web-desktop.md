# Tint for web and desktop (parked)

Parked on 2026-12-24: the user asked to focus on mobile design only for now. This keeps the plan so it isn't lost. Pick it up after Tint 1.0 for Android is locked.

## Phase C: one set of tokens for mobile, web and desktop
- One tokens file (hues, neutrals, shapes, density, type, springs) generates Kotlin, CSS variables and Swift.
- A web kit (CSS and Svelte components) that matches the showcase, used by the Tauri desktop template.
- Springs in CSS through `linear()`, so motion feels the same everywhere.

## Big-screen components to design then (left out of the mobile lab)
- Side navigation for tablets, desktop and web: a rail (icons with labels), a sidebar (labels, counts and lists), and a floating vertical pill like the dock.
- A table for data-heavy screens (Ledger-like): lines, tiles or compact rows, with sortable headers and row selection.
- Breadcrumbs, hover states, keyboard focus rings and shortcuts, and resizable panes.

## Phase D for desktop and web apps
- After the Android pilot and rollout, desktop and web apps move to the web kit.

## Open questions (asked, not answered yet)
- Should the web kit be Svelte only, or plain CSS plus Svelte?
