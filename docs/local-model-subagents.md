<div dir="rtl" lang="fa">

# زیرعامل‌های مدل لوکال (Local Model Sub-agents)

Claude موقع تقسیم کار، زیرکارهای ساده را به مدل‌های لوکال یا شبکه‌ای با API سازگار با OpenAI (مثل Ollama و LM Studio) می‌سپارد. این کار از طریق ابزار MCP به اسم `local_agent` انجام می‌شود.

مرتبط: [فهرست مستندات](README.md) · [تب‌های زیرعامل](subagent-tabs.md) · [دکمهٔ Gateway](gateway-toggle.md)

---

## نمای کلی

<div dir="ltr">

```
claude CLI (Opus) ──tools/call local_agent──► IdeMcpServer (127.0.0.1, bearer token)
                                                  │  SSE + keep-alive, Stop = cancel
                                                  ▼
                                    IdeTools.localAgent(args, chatId)
                                                  │
                                                  ▼
                       LocalAgentRunner.run(task, provider, model, files)
                          ├─ LocalModelClient.chat()  ──► POST {baseUrl}/chat/completions
                          ├─ read_file / list_dir / search_text   (project only + Guard "Read")
                          ├─ get_diagnostics                       (IdeTools)
                          └─ edit_file / write_file ──► PermissionBroker.decide("Edit"/"Write")
                                                         └─ Guard + permission card + Diff Viewer
                          events.emit(kind, name, detail)
                                                  │
                                                  ▼
             PermissionBroker.Ui.localAgentEvent ──► ChatPanel.post("localAgent")
                                                  │
                                                  ▼
            chat.js onLocalAgentEvent() ──► "local · model" subagent tab (live)
```

</div>

---

## راه‌اندازی

1. در Settings › Tools › ClaudeAi › Local models، با دکمهٔ `+` یک provider اضافه کنید.
   - **Name:** یک نام یکتا، مثلاً `ollama`.
   - **Base URL:** مثلاً `http://localhost:11434/v1`، یا آدرس یک سیستم دیگر روی شبکه مثل `http://192.168.1.10:11434/v1`. اگر مسیر خالی باشد، `/v1` خودکار اضافه می‌شود.
   - **Default model:** مثلاً `qwen2.5-coder:14b`.
   - **Allow edits:** اگر خاموش باشد، مدل فقط می‌خواند و گزارش می‌دهد.
2. اگر سرور کلید می‌خواهد، ردیف را انتخاب کنید و کلید را وارد کنید. کلید در PasswordSafe ذخیره می‌شود. Ollama کلید لازم ندارد.
3. با **Test connection** فهرست مدل‌ها (`GET /v1/models`) را بگیرید.
4. تیک «Let Claude delegate…» را بزنید، یا دکمهٔ `LA` را در نوار ابزار چت روشن کنید. تغییر از پیام بعدی اعمال می‌شود.
5. برای Ollama روی سیستم دیگری در شبکه، آن را با `OLLAMA_HOST=0.0.0.0` اجرا کنید.

## رفتار

- **وقتی روشن است:** ابزار `local_agent` در `tools/list` سرور MCP ظاهر می‌شود. یک بند هم به `--append-system-prompt` اضافه می‌شود که به Claude می‌گوید زیرکارهای ساده را به این ابزار بسپارد.
- **ورودی ابزار:** `task` (دستور کامل و مستقل، چون زیرعامل گفتگو را نمی‌بیند)، `provider` و `model` (اختیاری)، و `files` (حداکثر ۲۰ مسیر که محتوایشان پیوست می‌شود).
- **حلقهٔ agent:** حلقه تا `localAgentMaxSteps` قدم (پیش‌فرض ۲۰) ادامه پیدا می‌کند. هر خروجی ابزار حداکثر ۲۰ KB است. اگر قدم‌ها تمام شوند، یک درخواست آخر بدون ابزار برای جمع‌بندی فرستاده می‌شود. بلوک‌های `<think>` حذف می‌شوند.
- **مدل بدون function calling:** اگر سرور `tools` را رد کند (خطای 4xx که در متنش «tool» آمده باشد)، حالت فقط‌متنی اجرا می‌شود و یک یادداشت به نتیجه اضافه می‌شود.
- **نتیجه برای Claude:** با `[local agent provider/model · N steps]` شروع می‌شود و فهرست فایل‌های تغییرکرده را هم دارد، تا Claude آن‌ها را بررسی کند.
- **Stop:** فراخوانی MCP لغو می‌شود، thread اجرا interrupt می‌شود و درخواست HTTP هم cancel می‌شود.

## مدل اصلی لوکال (به‌جای Claude)

وقتی به محدودیت Claude می‌خورید یا به هر دلیل دیگری، می‌توانید پروسهٔ `claude` را مستقیم روی یک provider لوکال اجرا کنید. ابزارها، مجوزها، diff و تب‌ها همان می‌مانند و فقط مدل عوض می‌شود. شرطش این است که سرور **API پیام‌های Anthropic** را داشته باشد:

| سرور | Base URL (OpenAI، برای زیرعامل) | آدرس Anthropic (خودکار) |
|------|------|------|
| Ollama ≥ 0.14 | `http://localhost:11434/v1` | `http://localhost:11434` |
| Magnitude | `http://127.0.0.1:10100/inference/v1` | `http://127.0.0.1:10100/inference/anthropic` |

- **انتخاب:** از منوی مدل در چت، بخش «مدل‌های لوکال»، یا از Settings › Local models › Main model. اگر آدرس Anthropic خودکار درست حدس زده نشود، ستون «Anthropic URL» را پر کنید.
- **آزمایش:** دکمهٔ **Test Anthropic API** یک درخواست کوچک به `{anthropic}/v1/messages` می‌فرستد.
- **env:** `GatewayEnv.overrides()` این متغیرها را می‌سازد و این حالت بر Gateway اولویت دارد:
  - `ANTHROPIC_BASE_URL`
  - `ANTHROPIC_AUTH_TOKEN`: کلید provider، یا `local` اگر کلید نداشته باشد
  - `ANTHROPIC_API_KEY`: خالی
  - `ANTHROPIC_MODEL`، `ANTHROPIC_SMALL_FAST_MODEL`، `ANTHROPIC_DEFAULT_{OPUS,SONNET,HAIKU}_MODEL` و `CLAUDE_CODE_SUBAGENT_MODEL`: همه برابر مدل پیش‌فرض provider

  `--model` هم همان مدل گذاشته می‌شود.
- **زیرعامل‌ها:** در این حالت ابزار `local_agent` و بند راهنمایش حذف می‌شوند، و دکمهٔ `LA` کم‌رنگ (`suppressed`) نشان داده می‌شود.
- **session:** با هر تغییر مدل اصلی، یا ویرایش provider فعال در تنظیمات، session همهٔ چت‌ها reset می‌شود (`gatewayChanged()`).
- **توصیه:** یک مدل کدنویسی قوی و context بزرگ انتخاب کنید (برای Ollama، `OLLAMA_CONTEXT_LENGTH=32768` یا بیشتر). برای Magnitude شناسهٔ دقیق مدل را از Test connection بردارید.
- **محدودیت:** providerهایی که فقط API OpenAI دارند در این حالت کار نمی‌کنند، ولی به‌عنوان زیرعامل کار می‌کنند.

<div dir="ltr">

```
model menu "local · name/model" ──► toIde {type:"setMainProvider", value:name}
   ──► ChatPanel: validate name ──► settings.mainProvider ──► gatewayChanged() + post("mainProvider")
ClaudeCliRunner.send() ──► GatewayEnv.mainLocal() ──► env ANTHROPIC_* → local server, --model <default>
```

</div>

## امنیت

- خواندن فقط داخل `project.basePath` مجاز است (مسیر canonical بررسی می‌شود). قانون `secrets-read` در Guard فایل‌هایی مثل `.env` و کلیدهای SSH را مسدود می‌کند.
- هر ویرایش از `PermissionBroker.decide` می‌گذرد: Guard، کارت مجوز و Diff Viewer. اگر کاربر diff را تغییر دهد، `updatedInput` اعمال می‌شود. نوشتن با `WriteCommandAction` روی EDT انجام می‌شود.
- مدل لوکال ابزار shell ندارد.
- کلیدها فقط در PasswordSafe هستند (`LocalProviderSecret`). نه در لاگ می‌آیند و نه به webview فرستاده می‌شوند. webview فقط `name` و `model` را می‌بیند.
- پیام `setLocalAgents` فقط مقدار boolean می‌پذیرد.
- برای آدرس‌های loopback، شبکهٔ خصوصی و `.local`، پراکسی سیستم نادیده گرفته می‌شود.

---

## فایل‌ها

| فایل | نقش |
|------|-----|
| `settings/ClaudeAiSettings.kt` | `localAgentsEnabled`، `localProviders` (`LocalProvider`)، `localAgentMaxSteps` و `localAgentTimeoutSec` |
| `settings/LocalProviderSecret.kt` | کلید هر provider در PasswordSafe |
| `settings/ClaudeAiConfigurable.kt` | گروه Local models: جدول providerها، کلید، Test connection، قدم‌ها و timeout |
| `cli/LocalModelClient.kt` | کلاینت `java.net.http` برای `/models` و `/chat/completions`، قابل لغو؛ `anthropicBase()` و `testAnthropic()` |
| `cli/GatewayEnv.kt` | `mainLocal()` و env حالت مدل اصلی لوکال |
| `cli/LocalAgentRunner.kt` | حلقهٔ agent، ابزارها، Guard، مجوز و اعمال ویرایش |
| `cli/ClaudeCliRunner.kt` | بند راهنمای `local_agent` در `--append-system-prompt` |
| `ide/IdeTools.kt` | تعریف و اجرای ابزار `local_agent` و ارسال رویدادها |
| `ide/IdeMcpServer.kt` | ارسال `chatId` به `tools.call` |
| `ide/PermissionBroker.kt` | `Ui.localAgentEvent` |
| `ui/ChatPanel.kt` | رویدادهای `localAgent` و `localAgents`، پیام `setLocalAgents`، فیلد `init.localAgents` |
| `webview/chat.js` / `chat.css` / `chat.html` | تب `local · model`، `onLocalAgentEvent()`، و دکمهٔ `btnLocalAgents` (`LA`) |

## چک‌لیست دیباگ

- Claude از ابزار استفاده نمی‌کند؟ در تب Log دنبال `claude started … local=on(N)` بگردید. اگر نیست، toggle خاموش است یا هیچ providerی تعریف نشده.
- `Cannot reach host:port`؟ سرور در حال اجرا نیست، یا روی `127.0.0.1` گوش می‌دهد (برای شبکه `OLLAMA_HOST=0.0.0.0` لازم است)، یا فایروال جلویش را گرفته.
- `HTTP 404`؟ Base URL را بررسی کنید. مسیر باید به `/v1` ختم شود.
- مدل ابزار صدا نمی‌زند و فقط متن می‌دهد؟ مدل function calling ندارد. یک مدل مثل `qwen2.5-coder` یا `llama3.1` انتخاب کنید.
- رویدادها در تب نمی‌آیند؟ تطبیق بر اساس `task` (و بعد `runId`) انجام می‌شود. ورودی tool_use باید کامل رسیده باشد. رویدادهای زودرس در `c.localBuf` نگه داشته می‌شوند.
- Timeout؟ `Request timeout` را در تنظیمات بیشتر کنید (مدل‌های بزرگ روی CPU کند هستند).

</div>
