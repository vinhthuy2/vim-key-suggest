# VimKey Suggest — Implementation Plan

JetBrains IDE plugin that suggests next keys for Vim actions/movements, designed as a companion to IdeaVim.

## Phase 1: Project Scaffolding

- [x] **1. Initialize Gradle project** — Set up `build.gradle.kts` with `org.jetbrains.intellij.platform` plugin, Kotlin, and IdeaVim as optional dependency
- [x] **2. Create plugin.xml** — Register plugin ID, name, dependencies (`com.intellij.modules.platform`, optional `com.maddyhome.idea.vim`)
- [x] **3. Verify**: `./gradlew build` succeeds, `./gradlew runIde` launches sandbox IDE

## Phase 2: Vim Key Tree Data Model

- [x] **4. Define VimKeyNode data structure** — Tree of key sequences → action descriptions, per Vim mode (Normal, Visual, Operator-pending)
- [x] **5. Populate Normal mode key map** — Motions (`h/j/k/l`, `w/b/e`, `gg/G`, `0/$`), operators (`d/c/y`), operator-pending combos (`dw`, `dd`, `d$`)
- [x] **6. Populate Visual & Operator-pending maps**
- [x] **7. Verify**: Unit tests — given a mode + partial key sequence, returns correct list of next keys with descriptions

## Phase 3: Keystroke Interception

- [x] **8. Implement keystroke listener** — Use IdeaVim's ModeChangeListener + KeyHandler command listener + KeyEventDispatcher
- [x] **9. Track partial command state** — Own key buffer via KeyEventDispatcher, reset on command completion or ESC
- [x] **10. Detect current Vim mode** — IdeaVim's ModeChangeListener API
- [x] **11. Verify**: Log output shows correct mode + partial sequence as keys are typed in the sandbox IDE

## Phase 4: Status Bar Widget (compact suggestions)

- [x] **12. Create StatusBarWidgetFactory** — Register in plugin.xml
- [x] **13. Display top 3-5 next key suggestions** — Compact format like `w:word  e:end  $:EOL` based on current partial sequence and mode
- [x] **14. Auto-update on keystroke** — Widget refreshes as the key sequence changes
- [x] **15. Verify**: Pressing `d` shows operator-pending suggestions on the status bar; pressing `dw` clears it

## Phase 5: Side Tool Window Panel (detailed view)

- [x] **16. Create ToolWindowFactory** — Register in plugin.xml with `anchor="right"`
- [x] **17. Build panel UI** — List/table showing all possible next keys, their action name, and a short description; grouped by category (motions, operators, text objects)
- [x] **18. Show current mode indicator** — Display NORMAL / VISUAL / OP-PENDING at top of panel
- [x] **19. Auto-update on keystroke** — Panel refreshes in sync with keystroke listener
- [x] **20. Verify**: Side panel updates live as Vim key sequences are typed

## Phase 6: Search Bar

- [x] **21. Add search/filter field to the side panel** — Text input at the top of the Vim Keys tool window that filters suggestions by key or description as you type
- [x] **22. Verify**: Typing in the search bar narrows the suggestion table in real time

## Phase 7: Recent Commands List (hidden — canceled detection needs fix)

- [x] **23. Track command history in VimKeySuggestService** — Records completed commands via KeyHandler command listener
- [x] **24. Add "Recent" tab/section to the side panel** — Hidden for now; UI built but disabled
- [x] **25. Persist history across IDE restarts** — PersistentStateComponent implemented
- [ ] **26. Fix**: Canceled sequence detection — ESC mid-sequence still records as OK. Needs deeper IdeaVim integration to distinguish ESC from completed commands

## Phase 8: Polish & Packaging

- [x] **27. `./gradlew buildPlugin`** — Produces `vim-key-suggest-0.1.0.zip` (54K)
- [x] **28. `./gradlew verifyPlugin`** — Configured with recommended IDE versions
- [ ] **29. Add plugin icon and descriptions** — For marketplace listing
- [ ] **30. Handle edge cases** — Count prefixes (`3dw`), register prefixes (`"a`), macro recording (`q`)

---

### Testing Strategy

| Phase | Test Type | How to Test |
|-------|-----------|-------------|
| 1 | Build | `./gradlew build` compiles, `./gradlew runIde` launches |
| 2 | Unit | Automated tests for key tree lookups per mode |
| 3 | Integration | Log inspection in sandbox IDE during keystroke capture |
| 4 | Manual | Status bar updates in sandbox IDE |
| 5 | Manual | Side panel updates in sandbox IDE |
| 6 | Manual | Search bar filters suggestions in side panel |
| 7 | — | Hidden; canceled detection needs fix |
| 8 | E2E | Install .zip in clean IDE, full workflow test |
