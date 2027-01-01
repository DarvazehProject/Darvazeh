<div align="center">

<img src="logo.jpg" alt="دروازه / Darvazeh" width="100%">

# دروازه
### Darvazeh

**کلاینت اندرویدی سبک بر پایهٔ هستهٔ [Aether](https://github.com/CluvexStudio/Aether)**

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/DarvazehProject/Darvazeh/releases)
[![License](https://img.shields.io/badge/License-AGPL--3.0-blue)](LICENSE)
[![Release](https://img.shields.io/github/v/release/DarvazehProject/Darvazeh)](https://github.com/DarvazehProject/Darvazeh/releases/latest)

</div>

---

## نصب

| گوشی | فایل |
|---|---|
| جدید (۶۴بیتی) | `Darvazeh-1.0.0-arm64-v8a.apk` |
| قدیمی‌تر (۳۲بیتی) | `Darvazeh-1.0.0-armeabi-v7a.apk` |

حداقل اندروید: **۷** (API 24)

## استفاده

1. برنامه را باز کنید؛ کلید WARP خودکار دریافت می‌شود.
2. ساب اصلی هنگام ورود به برنامه خودکار آپدیت می‌شود؛ در صورت نیاز «آپدیت ساب» را بزنید.
3. روی یک سرور در صفحهٔ اصلی کلیک کنید تا به همان سرور وصل شود؛ کلیک روی سرور دیگر، اتصال را به آن سرور منتقل می‌کند. آیکن سطل زباله کنار هر سرور، همان سرور را حذف می‌کند.
4. برای استفادهٔ بهتر، مصرف باتری برنامه را روی «بدون محدودیت» بگذارید.

ساب‌های دیگر از «تنظیمات پیشرفته ← تنظیمات عمومی» اضافه می‌شوند و در صفحهٔ اصلی به‌صورت تب دیده می‌شوند. لینک `aether://` هم از همان‌جا وارد می‌شود.

## حالت‌های اتصال

- **ساب:** در حالت عادی اتصال از کانفیگ‌های ساب انجام می‌شود. وقتی «اتصال یک‌تکه و بدون ساب» خاموش است، فقط بخش «اتصال و پروتکل» در تنظیمات پیشرفته غیرفعال است و بقیهٔ بخش‌ها روی کانفیگ ساب اعمال می‌شوند؛ فقط مقادیری که کاربر تغییر داده باشد.
- **اتصال یک‌تکه:** وقتی روشن باشد، بخش ساب در صفحهٔ اصلی خاکستری و غیرفعال می‌شود و بخش اتصال فعال می‌شود؛ هسته خودش اسکن را انجام می‌دهد و در صورت نیاز می‌توان Endpoint و پورت سفارشی هم وارد کرد (خالی = اسکن خودکار).
- **حالت اتصال:** از بخش «شبکهٔ محلی» انتخاب می‌شود؛ «VPN کامل» همهٔ ترافیک گوشی را از دروازه عبور می‌دهد و «حالت پروکسی» فقط پروکسی SOCKS5 می‌دهد.

طراحی برنامه حالت تیره (مشکی AMOLED) و روشن (سفید) دارد که از تنظیمات روی همهٔ صفحه‌ها اعمال می‌شود.

## قالب JSON ساب

در هر پروفایل، گزینهٔ `scan_ip` نوع آی‌پی اسکن را مشخص می‌کند: `"ipv4"` فقط IPv4، `"ipv6"` فقط IPv6 و `"both"` هر دو. اگر این گزینه نباشد، پیش‌فرض IPv4 است؛ مقدار نامعتبر نادیده گرفته می‌شود.

```json
{
  "name": "darvazeh",
  "version": 1,
  "profiles": [
    {
      "remarks": "Masque H2 - IPv6",
      "address": "auto-scan",
      "protocol": "masque",
      "transport": "h2",
      "scan": "balanced",
      "scan_ip": "ipv6"
    }
  ]
}
```

## ساخت از سورس

بدون Gradle؛ با JDK 17 و Android SDK (build-tools 34):

```bash
./build.sh
```

خروجی: دو APK امضاشده برای arm64-v8a و armeabi-v7a.

## لایسنس

AGPL-3.0 — متن کامل در فایل [`LICENSE`](LICENSE). اجزای همراه (quiche، Psiphon، lyrebird، hev-socks5-tunnel) در [`THIRD-PARTY-NOTICES.txt`](THIRD-PARTY-NOTICES.txt) آمده‌اند.

<div align="center">

[منبع کد](https://github.com/DarvazehProject/Darvazeh) · [ریلیزها](https://github.com/DarvazehProject/Darvazeh/releases)

</div>
