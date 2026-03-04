# Vim Key Suggest

A JetBrains IDE plugin that shows possible next keys and their actions as you type Vim command sequences. Designed as a companion to [IdeaVim](https://github.com/JetBrains/ideavim) — press `d` and instantly see `w` (delete word), `d` (delete line), `$` (delete to end), and every other valid continuation.

## Features

### Which-Key Floating Popup
A non-intrusive popup appears near the bottom of the editor when you begin a key sequence, showing all valid next keys with descriptions. It updates on each keystroke and disappears when the command completes or is canceled.

### Side Panel (Tool Window)
A detailed "Vim Keys" panel on the right side of the IDE with:
- **Mode indicator** — color-coded pill showing the current Vim mode (Normal, Visual, Insert, Operator-Pending, Replace, Command-Line)
- **Key suggestions table** — all valid next keys with category badges (Operator, Motion, Text Object, Search, Scroll, Mark, Fold, Window) and descriptions
- **Search/filter** — real-time filtering by key, description, or category
- **Registers viewer** — collapsible section showing Vim register contents (named, numbered, special) with type indicators (charwise, linewise, blockwise, macro)

### Status Bar Widget
A compact one-liner in the bottom status bar showing the current mode and any partially typed keys (e.g., `NORMAL ▸ d`).

### Mode-Aware Suggestions
Suggestions adapt to the current Vim mode. Normal mode shows operators and motions, Operator-Pending mode shows motions and text objects, Visual mode shows visual-specific commands.

## Requirements

- IntelliJ IDEA 2025.1+ (or compatible JetBrains IDE)
- [IdeaVim](https://plugins.jetbrains.com/plugin/164-ideavim) plugin 2.27.2+
- Java 21

## Installation

### From Source

```bash
git clone https://github.com/your-username/vim-key-suggest.git
cd vim-key-suggest
./gradlew buildPlugin
```

The built plugin zip will be at `build/distributions/vim-key-suggest-0.1.0.zip`. Install it via **Settings → Plugins → Install Plugin from Disk**.

### Sandbox Testing

```bash
./gradlew runIde
```

This launches a sandboxed IDE instance with the plugin pre-installed.

## Build Commands

| Command | Description |
|---------|-------------|
| `./gradlew build` | Build and run tests |
| `./gradlew test` | Run unit tests only |
| `./gradlew runIde` | Launch sandbox IDE with plugin |
| `./gradlew buildPlugin` | Package plugin as `.zip` |
| `./gradlew verifyPlugin` | Verify plugin compatibility |

## Architecture

```
src/main/kotlin/com/github/vimkeysuggest/
├── model/
│   ├── VimMode.kt              # Vim mode enum (Normal, Visual, Insert, etc.)
│   ├── VimKeyNode.kt           # Tree node with key, description, category
│   ├── VimKeyTree.kt           # Core lookup: partial keys → suggestions
│   ├── CommandRecord.kt        # Command history entry
│   └── SuggestionsFilter.kt    # Filtering logic
├── keymap/
│   └── VimKeyMaps.kt           # All standard Vim bindings
├── service/
│   ├── VimKeySuggestService.kt # Main state: mode, key buffer, suggestions
│   ├── CommandHistoryService.kt# Persistent command history
│   └── RegisterService.kt      # IdeaVim register reader
├── listener/
│   └── VimKeySuggestEditorListener.kt  # IdeaVim integration bridge
└── ui/
    ├── VimKeySuggestToolWindowFactory.kt  # Side panel
    ├── VimKeySuggestWidgetFactory.kt      # Status bar widget
    ├── WhichKeyPopup.kt                   # Floating popup manager
    └── WhichKeyPopupPanel.kt              # Popup rendering
```

### How It Works

1. A global `KeyEventPostProcessor` captures keystrokes after normal dispatch, building an internal key buffer
2. IdeaVim's `ModeChangeListener` and `CommandListener` detect mode transitions and command completions
3. The `VimKeyTree` is queried with the current mode and typed keys to produce suggestions
4. All three UI surfaces (popup, side panel, status bar) update via listener callbacks

The plugin uses IdeaVim's public API where available and degrades gracefully if internals change.

## Tech Stack

- **Language:** Kotlin 2.1.0
- **Build:** Gradle 8.13 with IntelliJ Platform Gradle Plugin 2.11.0
- **Target:** IntelliJ IDEA Community 2025.1 (build 251+)
- **Dependency:** IdeaVim 2.27.2

## License

MIT
