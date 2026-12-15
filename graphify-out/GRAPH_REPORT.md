# Graph Report - claude-ai-intellij  (2026-12-15)

## Corpus Check
- 51 files · ~44,558 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 9 file(s) not represented in the graph (top: .properties 2, .xml 2, (none) 1)

## Summary
- 844 nodes · 1765 edges · 102 communities (19 shown, 83 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 97 edges (avg confidence: 0.89)
- Token cost: 45,394 input · 0 output

## Graph Freshness
- Built from commit: `e182576b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- DependencyScanner.kt
- renderSubTabs
- Plugin Concepts & Docs
- SelectionActions.kt
- ClaudeAiConfigurable.kt
- DiffPreview.kt
- SelectionTracker.kt
- ChatPanel
- IdeTools.kt
- CLAUDE.md
- IdeMcpServer.kt
- with
- steps
- .decide
- .send
- CI/CD و انتشار نسخه (GitHub Actions)
- chat
- PluginLog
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
- toIde
- .get
- jsonparser
- chat.js
- receive
- .run
- file
- SlashCommands

## God Nodes (most connected - your core abstractions)
1. `ChatPanel` - 45 edges
2. `chat()` - 38 edges
3. `receive()` - 38 edges
4. `esc()` - 27 edges
5. `toIde()` - 24 edges
6. `PluginLog` - 23 edges
7. `renderInfo()` - 19 edges
8. `setLang()` - 19 edges
9. `IdeMcpServer` - 19 edges
10. `PermissionBroker` - 19 edges

## Surprising Connections (you probably didn't know these)
- `رفتار` --references--> `syncBusyUi()`  [INFERRED]
  docs/user-message-actions.md → src/main/resources/webview/chat.js
- `مهاجرت تنظیمات قدیمی` --references--> `setMode()`  [INFERRED]
  docs/plan-agent-modes.md → src/main/resources/webview/chat.js
- `فایل‌ها` --references--> `LocalProvider`  [INFERRED]
  docs/local-model-subagents.md → src/main/kotlin/ir/claudeai/settings/ClaudeAiSettings.kt
- `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` --references--> `esc()`  [INFERRED]
  .claude/rules/plugin-donts.md → src/main/resources/webview/chat.js
- `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` --references--> `markdown()`  [INFERRED]
  .claude/rules/plugin-donts.md → src/main/resources/webview/chat.js

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Chat webview UI regions** — src_main_resources_webview_chat_topbar, src_main_resources_webview_chat_messages, src_main_resources_webview_chat_status, src_main_resources_webview_chat_composer [EXTRACTED 1.00]
- **Persian text rendering support** — readme_rtl_bidi_rendering, readme_vazirmatn_font, readme_jcef_html_panel, src_main_resources_webview_vazirmatn_ofl_sil_open_font_license [INFERRED 0.85]

## Communities (102 total, 83 thin omitted)

### Community 0 - "DependencyScanner.kt"
Cohesion: 0.10
Nodes (4): LocalModelClient, LocalModelException, Dep, DependencyScanner

### Community 1 - "renderSubTabs"
Cohesion: 0.17
Nodes (27): حذف تب, فایل‌ها, فایل‌ها, addTool(), addUser(), agentWaiting(), applyLocalAgent(), displayName() (+19 more)

### Community 2 - "Plugin Concepts & Docs"
Cohesion: 0.11
Nodes (22): ChatPanel.kt (JCEF browser + JS-Kotlin bridge), Claude Code CLI (@anthropic-ai/claude-code), Claude Farsi IntelliJ Plugin, Code Block Copy / Insert-into-Editor Buttons, Editor Context Menu Actions (Send Selection / Explain / Review), Future Ideas (permission-prompt-tool MCP, IDE diff viewer, session history, auto-send IDE problems), Gradle Build (buildPlugin / runIde), Headless Claude CLI (claude -p --output-format stream-json) (+14 more)

### Community 5 - "SelectionActions.kt"
Cohesion: 0.09
Nodes (7): ExplainSelectionAction, OpenChatAction, ReviewSelectionAction, SelectionToClaudeAction, SendSelectionAction, ChatPanelHolder, ChatToolWindowFactory

### Community 7 - "ClaudeAiConfigurable.kt"
Cohesion: 0.05
Nodes (6): ClaudeAiConfigurable, ColumnInfo, ClaudeAiSettings, State, LocalProvider, LocalProviderSecret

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
Cohesion: 0.07
Nodes (19): امنیت, راه‌اندازی, رفتار, زیرعامل‌های مدل لوکال (Local Model Sub-agents), فایل‌ها, نمای کلی, چک‌لیست دیباگ, Action (+11 more)

### Community 29 - "CI/CD و انتشار نسخه (GitHub Actions)"
Cohesion: 0.05
Nodes (31): CD: انتشار نسخهٔ جدید, CI/CD و انتشار نسخه (GitHub Actions), CI: بیلد روی هر تغییر, فایل‌ها, فایل‌های مرتبط, نمای کلی, چک‌لیست debug, امنیت (+23 more)

### Community 31 - "chat"
Cohesion: 0.19
Nodes (20): chat(), chatModeMenu(), chatStatus(), firstPendingCard(), handleToolResults(), modeOf(), onClaude(), planAct() (+12 more)

### Community 36 - "PluginLog"
Cohesion: 0.11
Nodes (13): 1. Analyze & plan (strong model), 2. Explain the plan and wait for approval, 3. Delegate to cheaper coding models, 4. Review the subagents' code, 5. Document the work, 6. Report, Task workflow: plan → approve → delegate → review → document, Build (+5 more)

### Community 37 - "esc"
Cohesion: 0.21
Nodes (14): 4. Webview, codeBlock(), countLines(), diffHtml(), editDiff(), esc(), inline(), markdown() (+6 more)

### Community 38 - "ClaudeAi — Claude Code chat for JetBrains IDEs with Persian/RTL support"
Cohesion: 0.20
Nodes (9): ClaudeAi — Claude Code chat for JetBrains IDEs with Persian/RTL support, Features, Install, Permission modes, Project structure, Requirements, Tech stack, Usage (+1 more)

### Community 86 - "New feature checklist"
Cohesion: 0.25
Nodes (7): 1. Backend / state, 2. IDE integration, 3. Bridge (`ui/ChatPanel.kt`), 5. Registration, Build order, New feature checklist, New feature scaffold

### Community 87 - "refreshChatUi"
Cohesion: 0.16
Nodes (18): چک‌لیست دیباگ, activate(), agentFor(), alertNotice(), clearChat(), closeChat(), fillWelcome(), freshUsage() (+10 more)

### Community 88 - "toIde"
Cohesion: 0.27
Nodes (11): فایل‌ها, filteredLog(), renderGuard(), renderLogBody(), renderLogView(), renderView(), renderVulns(), requestUsage() (+3 more)

### Community 93 - "chat.js"
Cohesion: 0.10
Nodes (36): acceptMention(), acceptSlash(), autoGrow(), cap(), closeMention(), closeSlash(), estTok(), findLocalAgent() (+28 more)

### Community 94 - "receive"
Cohesion: 0.15
Nodes (25): فایل‌ها, attachMenu(), closeMenu(), effortMenu(), guardTabCount(), insertInput(), langMenu(), menuItem() (+17 more)

## Knowledge Gaps
- **9 isolated node(s):** `BLOCK`, `WARN`, `Composer (RTL textarea, Send/Stop buttons)`, `Claude Code CLI (@anthropic-ai/claude-code)`, `Code Block Copy / Insert-into-Editor Buttons` (+4 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 260 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **83 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` connect `PluginLog` to `esc`, `ChatPanel`?**
  _High betweenness centrality (0.151) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `receive()` (e.g. with `4. Webview` and `New feature scaffold`) actually correct?**
  _`receive()` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BLOCK`, `WARN`, `Composer (RTL textarea, Send/Stop buttons)` to the rest of the system?**
  _9 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `DependencyScanner.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09986504723346828 - nodes in this community are weakly interconnected._
- **Why does `PluginLog` connect `PluginLog` to `DependencyScanner.kt`, `file`, `.get`, `ChatPanel.kt`, `SelectionActions.kt`, `ClaudeCliRunner.kt`, `ClaudeAiConfigurable.kt`, `LocalAgentRunner.kt`, `ChatPanel`, `.decide`, `jsonparser`, `.add`?**
  _High betweenness centrality (0.138) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `esc()` (e.g. with `Plugin don'ts (IntelliJ plugin, Kotlin + JCEF webview)` and `4. Webview`) actually correct?**
  _`esc()` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `Plugin Concepts & Docs` be split into smaller, more focused modules?**
  _Cohesion score 0.1067193675889328 - nodes in this community are weakly interconnected._