<div dir="rtl" lang="fa">

# حالت‌های Plan و Agent

هر تب گفتگو یکی از دو حالت را دارد: **Agent** (Claude مستقیم کار می‌کند) یا **Plan** (Claude اول برنامه می‌دهد و تا تأیید شما چیزی را تغییر نمی‌دهد).

مرتبط: [فهرست مستندات](README.md) · [تب‌های زیرعامل](subagent-tabs.md) · [دکمه‌های پیام کاربر](user-message-actions.md)

---

## نمای کلی

<div dir="ltr">

```
[Plan | Agent]  (ddChatMode, per chat tab; default = settings.chatMode)

Plan:  send(text) ──► toIde {type:"send", mode:"plan"}
                        └─ ChatPanel "send" (mode validated) ──► runner.send(prompt, mcp, "plan")
                                                                  └─ claude -p --permission-mode plan
       Claude ──► tool_use ExitPlanMode {plan}
                    ├─ chat.js: plan card (markdown(input.plan))
                    └─ PermissionBroker.decide: deny("user is reviewing… stop")  ──► turn ends

       plan card
         1. Approve + auto-accept ──► send("Approved…", "acceptEdits") ; chatMode = agent
         2. Approve + ask         ──► send("Approved…", "default")     ; chatMode = agent
         3. Keep planning         ──► send("Revise the plan: …", "plan")
         (still busy? action is queued until the "exit" event)

Agent: send(text) ──► no mode override ──► settings.permissionMode
```

</div>

---

## مراحل

1. **انتخاب حالت:** دکمهٔ `ddChatMode` در toolbar حالت تب فعلی را عوض می‌کند و با `setChatMode` آن را به‌عنوان پیش‌فرض تب‌های جدید ذخیره می‌کند (`ClaudeAiSettings.chatMode`).
2. **ارسال در Plan:** پیام با `mode:"plan"` فرستاده می‌شود. `ChatPanel.handleFromJs` مقدار را با allowlist بررسی می‌کند و به `ClaudeCliRunner.send(..., modeOverride)` می‌دهد. این override فقط برای همین پیام است و حالت دسترسی سراسری را تغییر نمی‌دهد.
3. **آمادهٔ شدن plan:** Claude ابزار `ExitPlanMode` را صدا می‌زند. webview از روی رویداد `tool_use` کارت plan را می‌سازد. `PermissionBroker` این ابزار را بدون کارت مجوز deny می‌کند تا turn تمام شود. چون کارت از stream ساخته می‌شود، اگر CLI این ابزار را به permission tool نفرستد هم کار می‌کند.
4. **تأیید یا اصلاح:** پیام جدید با `--resume` همان session را ادامه می‌دهد. پس از تأیید، تب به Agent برمی‌گردد.

## چرا deny و resume؟

مطمئن نیستیم CLI در حالت headless بعد از allow شدن `ExitPlanMode` واقعاً از حالت plan خارج شود. deny کردن و ادامه دادن با `--resume` و یک `--permission-mode` جدید همیشه قابل پیش‌بینی است.

## مهاجرت تنظیمات قدیمی

`plan` دیگر حالت دسترسی نیست. اگر `permissionMode` ذخیره‌شده `plan` باشد، هنگام بارگذاری `chatMode = "plan"` و `permissionMode = "default"` می‌شود. `setMode` هم دیگر مقدار `plan` را نمی‌پذیرد.

---

## فایل‌ها

| فایل | نقش |
|------|-----|
| `settings/ClaudeAiSettings.kt` | فیلد `chatMode` و مهاجرت `permissionMode == "plan"` |
| `settings/ClaudeAiConfigurable.kt` | «حالت پیش‌فرض گفتگو»؛ حذف `plan` از حالت‌های دسترسی |
| `cli/ClaudeCliRunner.kt` | پارامتر `modeOverride` در `send` |
| `ide/PermissionBroker.kt` | deny کردن `ExitPlanMode` برای پایان turn |
| `ui/ChatPanel.kt` | فیلد `mode` در `send`، پیام `setChatMode`، اعتبارسنجی `setMode`، `chatMode` در init |
| `webview/chat.html` | دکمهٔ `ddChatMode` |
| `webview/chat.js` | حالت هر تب، کارت plan، صف کردن تأیید تا `exit` |
| `webview/chat.css` | استایل کارت plan و برچسب حالت |

---

## سناریوها / چک‌لیست دیباگ

- **کارت plan نمی‌آید:** در لاگ پلاگین دنبال `plan ready` بگردید. اگر نبود، Claude ابزار `ExitPlanMode` را صدا نزده است. ببینید فرمان اجرا `--permission-mode plan` دارد یا نه.
- **بعد از تأیید، فایلی تغییر نمی‌کند:** ببینید پیام دوم با `--permission-mode acceptEdits` (یا بدون آن برای `default`) و `--resume` اجرا شده است.
- **دکمه‌ها کار نمی‌کنند:** اگر turn هنوز در حال اجرا باشد، کار در صف می‌ماند تا رویداد `exit` برسد.
- **چند تب:** حالت هر تب جداست و عوض کردن تب برچسب دکمه را به‌روز می‌کند.

</div>
