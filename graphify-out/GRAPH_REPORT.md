# Graph Report - claude-ai-intellij  (2026-12-15)

## Corpus Check
- 51 files · ~43,178 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 9 file(s) not represented in the graph (top: .properties 2, .xml 2, (none) 1)

## Summary
- 834 nodes · 1712 edges · 104 communities (20 shown, 84 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 93 edges (avg confidence: 0.89)
- Token cost: 45,394 input · 0 output

## Graph Freshness
- Built from commit: `8758a662`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- DependencyScanner.kt
- chat
- Plugin Concepts & Docs
- SelectionActions.kt
- ClaudeCliRunner.kt
- ClaudeAiConfigurable.kt
- DiffPreview.kt
- SelectionTracker.kt
- ChatPanel
- IdeTools
- CLAUDE.md
- IdeMcpServer.kt
- with
- steps
- .decide
- .send
- CI/CD و انتشار نسخه (GitHub Actions)
- chat.js
- .add
- esc
- ClaudeAi — Claude Code chat for JetBrains IDEs with Persian/RTL support
- Confirm before edit
- plugin-git.md
- debug-hypotheses/SKILL.md
- explore-feature/SKILL.md
- senior-review/SKILL.md
- LocalAgentRunner.kt
- .post
- New feature checklist
- refreshChatUi
- moreMenu
- .get
- file
- LocalProvider
- ProjectFileSearch
- chat.js
- receive
- .run
- SlashCommands

## God Nodes (most connected - your core abstractions)
1. `ChatPanel` - 44 edges
2. `chat()` - 38 edges
3. `receive()` - 37 edges
4. `esc()` - 27 edges
5. `toIde()` - 23 edges
6. `PluginLog` - 22 edges
7. `renderInfo()` - 19 edges
8. `IdeMcpServer` - 19 edges
9. `PermissionBroker` - 19 edges
10. `renderSubTabs()` - 18 edges

## Surprising Connections (you probably didn't know these)
- `رفتار` --references--> `syncBusyUi()`  [INFERRED]
  docs/user-message-actions.md → src/main/resources/webview/chat.js
- `مهاجرت تنظیمات قدیمی` --references--> `setMode()`  [INFERRED]
  docs/plan-agent-modes.md → src/main/resources/webview/chat.js
- `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` --references--> `esc()`  [INFERRED]
  .claude/rules/plugin-donts.md → src/main/resources/webview/chat.js
- `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` --references--> `markdown()`  [INFERRED]
  .claude/rules/plugin-donts.md → src/main/resources/webview/chat.js
- `فایل‌ها` --references--> `renderSubTabs()`  [INFERRED]
  docs/subagent-tabs.md → src/main/resources/webview/chat.js

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Chat webview UI regions** — src_main_resources_webview_chat_topbar, src_main_resources_webview_chat_messages, src_main_resources_webview_chat_status, src_main_resources_webview_chat_composer [EXTRACTED 1.00]
- **Persian text rendering support** — readme_rtl_bidi_rendering, readme_vazirmatn_font, readme_jcef_html_panel, src_main_resources_webview_vazirmatn_ofl_sil_open_font_license [INFERRED 0.85]

## Communities (104 total, 84 thin omitted)

### Community 0 - "DependencyScanner.kt"
Cohesion: 0.10
Nodes (4): LocalModelClient, LocalModelException, Dep, DependencyScanner

### Community 1 - "chat"
Cohesion: 0.19
Nodes (28): addTool(), applyLocalAgent(), chat(), chatStatus(), estTok(), handleAssistant(), handleResult(), handleStream() (+20 more)

### Community 2 - "Plugin Concepts & Docs"
Cohesion: 0.11
Nodes (22): ChatPanel.kt (JCEF browser + JS-Kotlin bridge), Claude Code CLI (@anthropic-ai/claude-code), Claude Farsi IntelliJ Plugin, Code Block Copy / Insert-into-Editor Buttons, Editor Context Menu Actions (Send Selection / Explain / Review), Future Ideas (permission-prompt-tool MCP, IDE diff viewer, session history, auto-send IDE problems), Gradle Build (buildPlugin / runIde), Headless Claude CLI (claude -p --output-format stream-json) (+14 more)

### Community 5 - "SelectionActions.kt"
Cohesion: 0.07
Nodes (14): 1. Analyze & plan (strong model), 2. Explain the plan and wait for approval, 3. Delegate to cheaper coding models, 4. Review the subagents' code, 5. Document the work, 6. Report, Task workflow: plan → approve → delegate → review → document, ExplainSelectionAction (+6 more)

### Community 7 - "ClaudeAiConfigurable.kt"
Cohesion: 0.06
Nodes (9): امنیت, دکمهٔ Gateway, راه‌اندازی, رفتار, نمای کلی, چک‌لیست دیباگ, ClaudeAiConfigurable, GatewaySecret (+1 more)

### Community 13 - "SelectionTracker.kt"
Cohesion: 0.13
Nodes (5): SelectionTracker, CaretListener, FileEditorManagerListener, SelectionListener, Snapshot

### Community 22 - "with"
Cohesion: 0.08
Nodes (23): runs-on, steps, concurrency, cancel-in-progress, group, jobs, build, name (+15 more)

### Community 23 - "steps"
Cohesion: 0.11
Nodes (18): GH_TOKEN, jobs, release, name, on, push, permissions, contents (+10 more)

### Community 25 - ".decide"
Cohesion: 0.08
Nodes (19): امنیت, راه‌اندازی, رفتار, زیرعامل‌های مدل لوکال (Local Model Sub-agents), فایل‌ها, نمای کلی, چک‌لیست دیباگ, Action (+11 more)

### Community 29 - "CI/CD و انتشار نسخه (GitHub Actions)"
Cohesion: 0.08
Nodes (24): CD: انتشار نسخهٔ جدید, CI/CD و انتشار نسخه (GitHub Actions), CI: بیلد روی هر تغییر, فایل‌ها, فایل‌های مرتبط, نمای کلی, چک‌لیست debug, حالت‌های Plan و Agent (+16 more)

### Community 31 - "chat.js"
Cohesion: 0.21
Nodes (14): cap(), fmtInt(), fmtNum(), fmtReset(), limitLabel(), liveOut(), liveReason(), modelLabel() (+6 more)

### Community 36 - ".add"
Cohesion: 0.17
Nodes (6): Build, Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview), Preferred instead, Implement after confirm, Line, PluginLog

### Community 37 - "esc"
Cohesion: 0.17
Nodes (20): 4. Webview, codeBlock(), countLines(), diffHtml(), displayName(), editDiff(), esc(), inline() (+12 more)

### Community 38 - "ClaudeAi — Claude Code chat for JetBrains IDEs with Persian/RTL support"
Cohesion: 0.20
Nodes (9): ClaudeAi — Claude Code chat for JetBrains IDEs with Persian/RTL support, Features, Install, Permission modes, Project structure, Requirements, Tech stack, Usage (+1 more)

### Community 86 - "New feature checklist"
Cohesion: 0.25
Nodes (7): 1. Backend / state, 2. IDE integration, 3. Bridge (`ui/ChatPanel.kt`), 5. Registration, Build order, New feature checklist, New feature scaffold

### Community 87 - "refreshChatUi"
Cohesion: 0.14
Nodes (21): چک‌لیست دیباگ, فایل‌ها, activate(), addUser(), agentFor(), clearChat(), closeChat(), fillWelcome() (+13 more)

### Community 88 - "moreMenu"
Cohesion: 0.27
Nodes (11): حذف تب, فایل‌ها, agentWaiting(), alertNotice(), gitAsk(), moreMenu(), openSearch(), removeAgent() (+3 more)

### Community 91 - "LocalProvider"
Cohesion: 0.15
Nodes (4): ColumnInfo, ClaudeAiSettings, State, LocalProvider

### Community 93 - "chat.js"
Cohesion: 0.12
Nodes (28): acceptMention(), acceptSlash(), attachMenu(), autoGrow(), closeMention(), closeMenu(), closeSlash(), effortMenu() (+20 more)

### Community 94 - "receive"
Cohesion: 0.14
Nodes (28): فایل‌ها, فایل‌ها, chatModeMenu(), filteredLog(), guardTabCount(), modeMenu(), modeOf(), parseResetText() (+20 more)

## Knowledge Gaps
- **9 isolated node(s):** `BLOCK`, `WARN`, `Composer (RTL textarea, Send/Stop buttons)`, `Claude Code CLI (@anthropic-ai/claude-code)`, `Code Block Copy / Insert-into-Editor Buttons` (+4 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 260 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **84 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` connect `.add` to `esc`, `ChatPanel`?**
  _High betweenness centrality (0.156) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `receive()` (e.g. with `4. Webview` and `New feature scaffold`) actually correct?**
  _`receive()` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BLOCK`, `WARN`, `Composer (RTL textarea, Send/Stop buttons)` to the rest of the system?**
  _9 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `DependencyScanner.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.10476190476190476 - nodes in this community are weakly interconnected._
- **Why does `PluginLog` connect `.add` to `DependencyScanner.kt`, `Guard.kt`, `ChatPanel.kt`, `SelectionActions.kt`, `ClaudeCliRunner.kt`, `PermissionBroker.kt`, `LocalAgentRunner.kt`, `ChatPanel`, `file`?**
  _High betweenness centrality (0.142) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `esc()` (e.g. with `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` and `4. Webview`) actually correct?**
  _`esc()` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `Plugin Concepts & Docs` be split into smaller, more focused modules?**
  _Cohesion score 0.1067193675889328 - nodes in this community are weakly interconnected._