<div dir="rtl" lang="fa">

# دکمهٔ Gateway

با یک دکمه در نوار ابزار چت، پروسهٔ `claude` پلاگین یا از یک gateway سازگار با Anthropic استفاده می‌کند یا به ورود عادی Claude Code برمی‌گردد.

مرتبط: [فهرست مستندات](README.md) · [حالت‌های Plan و Agent](plan-agent-modes.md)

---

## نمای کلی

<div dir="ltr">

```
[GW] click ──► toggleGateway()  (chat.js)
   ├─ not configured ──► notice + toIde({type:"settings"})
   └─ toIde({type:"setGateway", value}) ──► ChatPanel.handleFromJs "setGateway"
                                             ├─ validate boolean
                                             ├─ settings.gatewayEnabled = value
                                             └─ gatewayChanged()
                                                 ├─ resetSession() on every chat
                                                 ├─ post("gateway", {enabled, configured, host})
                                                 └─ pooled { sendAccount() }

ClaudeCliRunner.send()  (pooled thread)
   ├─ GatewayEnv.overrides()      settings + GatewaySecret (PasswordSafe)
   ├─ env = EnvironmentUtil.getEnvironmentMap()   (ParentEnvironmentType.NONE)
   └─ GatewayEnv.apply(env)       remove ANTHROPIC_* , then add overrides
```

</div>

---

## راه‌اندازی

1. بلوک `env` را از `‎~/.claude/settings.json` حذف کنید (یعنی همان محتوای `settings.json.bak`). Claude Code مقدارهای `env` در settings را روی env پروسه می‌نویسد. پس تا وقتی این بلوک در فایل باشد، دکمه نمی‌تواند gateway را خاموش کند.
2. در Settings › Tools › ClaudeAi › Gateway این مقدارها را وارد کنید: آدرس پایه (برای TARS دقیقاً `https://api.tars.chat` و **بدون** `/v1` در انتها، چون SDK خودش `/v1/messages` را اضافه می‌کند)، کلید API، و در صورت نیاز دو مدل.
3. دکمهٔ gateway را در نوار ابزار، کنار Guard، بزنید. در حالت فعال، برچسب `GW` نمایش داده می‌شود.

## رفتار

- **روشن**: به پروسه‌های `claude` (چت، `auth status` و `/usage`) این متغیرها داده می‌شود: `ANTHROPIC_BASE_URL`، کلید در **هر دو** متغیر `ANTHROPIC_API_KEY` (هدر `x-api-key`) و `ANTHROPIC_AUTH_TOKEN` (هدر `Authorization: Bearer`)، و اگر پر شده باشند `ANTHROPIC_MODEL` و `ANTHROPIC_SMALL_FAST_MODEL`. کلید در هر دو متغیر گذاشته می‌شود تا هم gateway‌هایی که `x-api-key` می‌خواهند و هم آن‌هایی که `Authorization: Bearer` می‌خواهند (مثل TARS) کار کنند.
- **خاموش**: همین متغیرها (و `ANTHROPIC_AUTH_TOKEN`) از env ارثی هم حذف می‌شوند تا Claude Code با ورود خودش کار کند.
- با هر تغییر، چه از دکمه و چه از Settings، session همهٔ چت‌ها reset می‌شود، چون `--resume` بین دو provider کار نمی‌کند. یک notice هم در چت نشان داده می‌شود.
- claude در ترمینال تغییری نمی‌کند، چون فقط env پروسه‌های پلاگین عوض می‌شود.

## امنیت

- کلید فقط در `PasswordSafe` ذخیره می‌شود (`GatewaySecret`). نه در `claude-ai.xml` ذخیره می‌شود و نه در لاگ. لاگ فقط `gateway=on(host)` یا `gateway=off` را نشان می‌دهد.
- خواندن و نوشتن PasswordSafe روی pooled thread انجام می‌شود، نه روی EDT.
- مقدار `setGateway` فقط وقتی پذیرفته می‌شود که boolean باشد. webview کلید را هرگز دریافت نمی‌کند، فقط `enabled`، `configured` و `host` را.

---

## فایل‌ها

| فایل | نقش |
|------|-----|
| `settings/ClaudeAiSettings.kt` | فیلدهای `gatewayEnabled`، `gatewayBaseUrl`، `gatewayModel` و `gatewaySmallModel` |
| `settings/GatewaySecret.kt` | خواندن و نوشتن کلید در PasswordSafe |
| `settings/ClaudeAiConfigurable.kt` | گروه Gateway در تنظیمات (کلید خالی = کلید قبلی حفظ می‌شود) |
| `cli/GatewayEnv.kt` | ساخت و حذف متغیرهای `ANTHROPIC_*` |
| `cli/ClaudeCliRunner.kt` | ساخت env کامل با `ParentEnvironmentType.NONE` و اعمال gateway |
| `cli/CliInfo.kt` | اعمال همین env برای `auth status` و `/usage` |
| `ui/ChatPanel.kt` | پیام `setGateway`، رویداد `gateway`، فیلد `gateway` در `init` |
| `webview/chat.html` / `chat.js` / `chat.css` | دکمهٔ `btnGateway`، `setGatewayUi()` و `toggleGateway()` |

## چک‌لیست دیباگ

- دکمه روشن است ولی پاسخ‌ها هنوز از طریق gateway نمی‌آیند، یا برعکس: بلوک `env` در `‎~/.claude/settings.json` (یا settings پروژه) را بررسی کنید.
- در تب Log دنبال خط `claude started ... gateway=on(host)` بگردید.
- اگر `no gateway API key saved` در لاگ آمد، کلید را دوباره در Settings وارد کنید.
- اگر Provider در پنل اطلاعات عوض نشد، `auth status` بعد از toggle دوباره اجرا می‌شود. چند ثانیه صبر کنید.

</div>
