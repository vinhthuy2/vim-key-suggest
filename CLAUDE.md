# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

JetBrains IDE plugin that provides a key suggestion popup for Vim actions and movements. Designed as a companion to the [IdeaVim](https://github.com/JetBrains/ideavim) plugin — when a user starts a Vim key sequence, this plugin shows possible next keys and what they do (e.g., after pressing `d`, suggest `w` for delete word, `d` for delete line, `$` for delete to end of line, etc.).

## Tech Stack

- **Language**: Kotlin 2.1.0 (JVM 21)
- **Build**: Gradle 8.13 with IntelliJ Platform Gradle Plugin 2.11.0
- **Platform**: IntelliJ IDEA Community 2025.1 (build 251+)
- **Dependency**: IdeaVim plugin 2.27.2 (required)

## Build Commands

```bash
./gradlew build              # Build the plugin
./gradlew runIde             # Launch a sandbox IDE with the plugin installed
./gradlew test               # Run all tests
./gradlew test --tests "com.github.vimkeysuggest.model.VimKeyTreeTest.testName"  # Run a single test
./gradlew buildPlugin        # Package plugin as .zip for distribution
./gradlew verifyPlugin       # Verify plugin compatibility
```

**Note:** `instrumentCode` and `instrumentTestCode` tasks are disabled due to a Microsoft JDK compatibility issue (missing `Packages` dir). If switching to a JetBrains or Adoptium JDK, these can be re-enabled in `build.gradle.kts`.

## Architecture Notes

This plugin needs to:
1. **Listen to IdeaVim keystrokes** — Hook into IdeaVim's key handling to detect partial Vim command sequences
2. **Maintain a Vim key tree** — A data structure mapping partial key sequences to possible completions with descriptions
3. **Display suggestions** — Two UI surfaces:
   - **Status bar widget** (bottom bar) — compact, always-visible hint showing the most likely next keys
   - **Side tool window panel** — detailed view with full list of possible continuations, descriptions, and current mode context
4. **Handle modes** — Suggestions should be context-aware (Normal, Visual, Operator-pending modes have different valid continuations)

### Key Components

- **`model/VimKeyTree`** — Tree data structure mapping partial key sequences → possible completions. Core lookup: `getSuggestions(mode, typedKeys)` returns the list of next possible `VimKeyNode`s.
- **`model/VimMode`** — Enum of Vim modes (NORMAL, VISUAL, INSERT, OPERATOR_PENDING, etc.)
- **`keymap/VimKeyMaps`** — `buildDefaultKeyTree()` populates the tree with all standard Vim bindings for Normal, Visual, and Operator-pending modes. This is where new keys/combos are added.
- **`service/VimKeySuggestService`** — Application-level singleton that tracks current mode + typed keys, queries the key tree, and notifies UI listeners on state change.
- **`listener/VimKeySuggestEditorListener`** — FileEditorManagerListener that attaches AWT KeyListeners to editors, feeds keystrokes to the service. Uses reflection to detect IdeaVim mode.
- **`ui/VimKeySuggestWidgetFactory`** — Status bar widget showing compact suggestions (bottom bar).
- **`ui/VimKeySuggestToolWindowFactory`** — Side panel with full suggestion table, grouped by category, with mode indicator.

Key integration point: IdeaVim mode detection uses reflection to access `com.maddyhome.idea.vim` classes, so the plugin degrades gracefully if the API changes.
