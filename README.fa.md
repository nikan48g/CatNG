<p align="center">
  <img src="docs/assets/icon.png" width="104" alt="CatNG">
</p>

<h1 align="center">CatNG</h1>

<p align="center">هر مسیر، در یک بنتوی آرام.</p>

<p align="center">
  <a href="https://github.com/nikan48g/CatNG/releases/latest"><img src="https://img.shields.io/github/v/release/nikan48g/CatNG?style=flat-square&color=C7F24E&labelColor=15170B&label=release" alt="آخرین نسخه"></a>
  <a href="https://github.com/nikan48g/CatNG/releases/latest"><img src="https://img.shields.io/github/downloads/nikan48g/CatNG/latest/total?style=flat-square&color=C7F24E&labelColor=15170B&label=downloads" alt="دانلودها"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-C7F24E?style=flat-square&labelColor=15170B&logo=android&logoColor=C7F24E" alt="Android 10+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-C7F24E?style=flat-square&labelColor=15170B" alt="GPL-3.0"></a>
</p>

<p align="center"><a href="README.md">English</a> · <b>فارسی</b></p>

<div dir="rtl">

## CatNG چیست؟

CatNG یک کلاینت VPN و پروکسی چندپروتکلی برای اندروید است که بر پایهٔ **PattNG** و **v2rayNG** ساخته
شده و هسته‌های بومی را همراه خود APK دارد؛ هنگام اتصال چیزی دانلود نمی‌شود. Xray برای پروتکل‌های
معمول، Aether برای WARP/MASQUE/Tor/Psiphon، هسته‌های UAC برای Xray، Tor، PoW و Direct، Psiphon و
Lyrebird، و چهار هستهٔ تونل DNS برای شبکه‌هایی که تقریباً فقط DNS را عبور می‌دهند. رابط برنامه با
چیدمان کاشی‌ای Bento بازطراحی شده است: صفحهٔ اصلی آرام با صحنهٔ وابسته به هسته، نوار پایین شناور و
قابل شخصی‌سازی، اسلایدر اتصال، و هاب تنظیمات کاشی‌ای.

<p align="center">
  <img src="docs/assets/showcase.png" width="100%" alt="CatNG: صفحهٔ اصلی، کانفیگ‌ها، تنظیمات و کردیت‌ها در رابط Bento">
</p>

## هسته‌ها

| هسته | چه چیزی را حمل می‌کند |
|---|---|
| Xray | VLESS، VMess، Shadowsocks، SOCKS، HTTP، Trojan، WireGuard، Hysteria2 و JSON سفارشی |
| Aether | WARP، MASQUE، Tor و Psiphon با هستهٔ Aether v2.5.2 (AGPL-3.0) |
| UAC | پروفایل‌های Xray، Tor، PoW و Direct از UAC SNI Spoofer (AGPL-3.0 + شرایط اضافی) |
| Psiphon / Lyrebird | هستهٔ Psiphon و انتقال‌دهندهٔ obfs4/meek (آزمایشی) |
| تونل‌های DNS | MasterDNS، StormDNS، CottenDNS و Soar، همراه با لیست‌های ریزالور ذخیره‌شده |
| hev-socks5-tunnel | پل TUN به SOCKS5 |
| Thefeed | خوانندهٔ فید داخلی با پروفایل‌ها، خواننده و اشتراک‌گذاری مستقل |

## امکانات

- **صفحهٔ اصلی Bento:** صحنهٔ متحرک Canvas برای Xray، Aether، UAC، DNS یا حالت بی‌کار؛ کارت
  پروفایل فعال؛ کاشی‌های نشست، کل داده، دانلود و آپلود با نمودار زنده؛ ردیف‌های سریع‌ترین‌ها؛
  نوار وضعیت؛ و تست سرور فعلی با لمس کاشی پینگ.
- **داک و تنظیمات قابل شخصی‌سازی:** انتخاب حداکثر پنج زبانهٔ داک در تنظیمات › ناوبری (خانه و
  تنظیمات ثابت‌اند)؛ جستجوی هاب کاشی‌ها، ویرایش با نگه‌داشتن (جابه‌جایی، تغییر اندازه، پنهان‌کردن،
  افزودن کاشی پنهان و بازنشانی).
- **اسلایدر اتصال:** کشیدن یا لمس برای اتصال و قطع، در هر دو صفحهٔ اصلی و کانفیگ‌ها، با موج اتصال،
  لرزش لمسی و پشتیبانی راست‌به‌چپ و کاهش حرکت.
- **کانفیگ‌ها و پروفایل‌ها:** گروه‌های اشتراک، زنجیرهٔ پروکسی، گروه‌های سیاست، آزمون تأخیر و
  TCPing، جابه‌جایی با کشیدن، نمایش دو ستونی، مکان‌یابی، جستجو، و ورود از QR، کلیپ‌بورد یا فایل.
- **کنترل و مسیریابی:** پروکسی هر برنامه، قوانین و presetهای مسیریابی، DNS محلی و FakeDNS،
  IPv6، Mux، Fragment، ECH، حالت‌های VPN / پروکسی / Root و اشتراک LAN.
- **ابزارهای بیشتر:** لیست‌های ریزالور با اسکن UDP و انتخاب در پروفایل DNS، پشتیبان‌گیری محلی و
  WebDAV، Logcat، میان‌برهای Tasker، بررسی به‌روزرسانی و Thefeed.
- **ظاهر و زبان‌ها:** تم روشن، تیره، پیروی از سیستم و رنگ داینامیک Bento؛ فونت وزیرمتن؛ ۱۳ زبان
  از جمله فارسی راست‌به‌چپ؛ رابط Android TV.

> CatNG آزمایشی است. وجود یک پروتکل یا هسته تضمین اتصال، امنیت یا اجازهٔ استفاده از سرویس شخص ثالث
> نیست. [ملاحظات شخص ثالث](docs/THIRD_PARTY.md) را ببینید.

## دانلود

**اندروید ۱۰ به بالا (API 29 به بالا):** APK مناسب دستگاه خود را از
[آخرین نسخه](https://github.com/nikan48g/CatNG/releases/latest) بردارید:

| دستگاه | فایل APK |
|---|---|
| بیشتر گوشی‌ها | `CatNG_1.3.1_arm64-v8a.apk` |
| گوشی‌های ۳۲ بیتی قدیمی | `CatNG_1.3.1_armeabi-v7a.apk` |
| امولاتور، تبلت‌های Intel و Chromebook | `CatNG_1.3.1_x86_64.apk` |
| همهٔ دستگاه‌ها | `CatNG_1.3.1_universal.apk` |

**Android TV:** رابط موجود است و به آزمون سازگاری نیاز دارد.

**ویندوز ۱۰/۱۱ (x64):** نسخهٔ ویندوزی CatNG از پایهٔ دسکتاپ اوپن‌سورس ZedSecure ساختهٔ CluvexStudio ساخته شده و موتورها و برند CatNG را همراه دارد: Xray، sing-box، Aether، چهار موتور UAC (Xray، Tor، PoW، Direct)، Thefeed، تونل‌های DNS (DNSTT/VayDNS، MasterDNS، StormDNS، CottenDNS و Soar)، Psiphon، Tor، OpenConnect، SSH و IKEv2. این بخش در [platform/windows](platform/windows) قرار دارد و پس از اجرای اسکریپت‌های هستهٔ همان پوشه با ./gradlew :desktop:createDistributable (یا :desktop:packageMsi) ساخته می‌شود؛ [راهنمای ساخت ویندوز](platform/windows/README.md) را ببینید. اپ ویندوز مانند پایهٔ خود تحت AGPL-3.0 است و سورسش در همین مخزن منتشر شده است.

## ساخت

```sh
# Android
cd platform/android
./gradlew :app:assemblePlaystoreDebug -PABI_FILTERS=arm64-v8a   # یا armeabi-v7a؛ x86_64
./gradlew :app:testPlaystoreDebugUnitTest

# Windows (از platform/windows و پس از اسکریپت‌های هسته در README آن)
./gradlew :desktop:compileKotlin
./gradlew :desktop:createDistributable
```

[راهنمای ساخت اندروید](platform/android/README.md) و [راهنمای هسته‌های DNS](platform/android/dns-engines/README.md)
را ببینید. نسخه‌های دقیق کد منبع در [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) آمده است.

## کردیت‌ها

**تشکر ویژه** از [CluvexStudio](https://github.com/CluvexStudio) (سازندهٔ هستهٔ Aether و
ZedSecure)، [patterniha](https://github.com/patterniha) (سازندهٔ PattNG و پروژه‌های اندرویدی‌اش)،
Sarto و [Thefeed](https://github.com/sartoopjj/thefeed)، Floxu1
([UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android))، و سازندگان هسته‌های DNS:
masterking32 (MasterDnsVPN)، iampedii (StormDNS)، WhiteDNS (CottenDns) و Lantern (Soar).

CatNG بر شانهٔ [PattNG](https://github.com/patterniha/PattNG) (فورکی از
[v2rayNG](https://github.com/2dust/v2rayNG)) ایستاده و از
[Xray-core](https://github.com/XTLS/Xray-core)،
[AndroidLibXrayLite](https://github.com/patterniha/AndroidLibXrayLite)،
[Aether](https://github.com/CluvexStudio/Aether)،
[Psiphon](https://github.com/Psiphon-Labs/psiphon-tunnel-core)،
[Lyrebird](https://gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird)،
[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)،
[Thefeed](https://github.com/sartoopjj/thefeed)،
[MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN)،
[StormDNS](https://github.com/iampedii/StormDNS)،
[CottenDns](https://github.com/WhiteDNS/CottenDns)،
[Soar](https://github.com/getlantern/soar)،
[Vazirmatn](https://github.com/rastikerdar/vazirmatn)، منابع دادهٔ مسیریابی و GeoIP، و
کتابخانه‌های AndroidX / Kotlin / Compose استفاده می‌کند. چیدمان Bento از ZedSecure اثر CluvexStudio
الهام گرفته شده؛ هیچ کد، دارایی یا رشته‌ای از ZedSecure همراه پروژه نیست.

<p align="center">
  <img src="docs/assets/credits.png" width="82%" alt="کردیت‌های CatNG به شکل کاشی‌های Bento در تم تیره و روشن">
</p>

جدول‌های کامل کردیت‌ها و منابع دقیق در [`docs/CREDITS.md`](docs/CREDITS.md)،
[`docs/THIRD_PARTY.md`](docs/THIRD_PARTY.md) و [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)
و متن مجوزها در [`platform/android/third-party/`](platform/android/third-party/) و صفحهٔ
مجوزهای متن‌باز داخل برنامه موجود است.

## مجوز

[GNU GPL v3.0](LICENSE) (یا نسخه‌های بالاتر مطابق متن مجوز). CatNG پروژه‌ای مستقل است و وابسته به
PattNG، v2rayNG یا هیچ پروژه یا نگهدارندهٔ بالادستی نیست و از سوی آن‌ها تأیید نشده است. اجزای همراه
مجوزهای خود را دارند؛ [کردیت‌ها و اعلان‌ها](docs/CREDITS.md) و [PRIVACY.md](PRIVACY.md) را ببینید.

</div>
