# CatNG Privacy Policy

**Effective date:** 1 January 2027  
**Applies to:** CatNG for Android (`com.catng.app`, F-Droid build `com.catng.app.fdroid`), version 1.2.0 and later.

CatNG is an open-source VPN and proxy client published at
the CatNG source repository. It is licensed under
GPL-3.0. This policy explains what information the app handles on your device and
what network connections it makes; it is not a policy for the proxy, VPN, DNS, or
content services that you choose to use through CatNG.

## Summary

- CatNG has **no user accounts, no advertising, no analytics, and no crash-reporting SDK**.
- The CatNG project does **not operate a server that receives your profiles, traffic, or usage data**.
- Your profiles, subscriptions, settings, resolver lists, Thefeed profiles, and logs are stored **locally on your device**.
- When you connect through CatNG, your network traffic goes to the proxy/VPN/DNS servers **you configure** (or to the app's selected built-in engine, configured by you). Those services have their own privacy practices.
- The app makes a small number of direct network requests for features such as subscription updates, rule/asset updates, update checks, latency/IP checks, and Thefeed content. Those requests are described below.
- When the VPN is running, Android's `VpnService` routes network traffic through CatNG to your configured connection. CatNG does not collect or store the content of that traffic.

## Information stored on your device

CatNG stores the following in its private app storage (and, if you enable backups, in
your own backup destination):

- Proxy/VPN profiles, including server addresses, credentials, keys, routing rules, and remarks.
- Subscription URLs and fetched subscription contents.
- App settings, DNS settings, routing settings, saved resolver lists, and logs shown in the app.
- Thefeed profiles, resolver presets, reader settings, and an optional app passcode. The passcode is verified locally using a salted password hash; it is not sent to CatNG or any server.
- Temporary files created when you import, export, share, scan, or save media/configuration.

Some of this data includes credentials for servers or services you configure. It is
kept in the app's private storage and is not encrypted with a separate CatNG master
key; protect your device with a lock screen and avoid sharing exported backups or
profiles with untrusted parties.

Android may include app data in device backups if you have Android backup enabled.
You can disable that in Android settings. CatNG does not upload your app data to a
CatNG-operated backup service. The app's optional WebDAV backup feature sends backups
only to the WebDAV server you enter.

## Network connections the app makes

CatNG only contacts endpoints needed for the feature you use or configure. Depending
on the features you enable, these can include:

- **Your chosen proxy, VPN, DNS-tunnel, or Thefeed endpoints.** Traffic that you send while connected is routed through the server or engine you select. The operator of that endpoint can see your IP address and other connection metadata (and, for unencrypted destinations, content) according to its own policy. CatNG does not add a separate logging service.
- **Subscriptions and rule sets.** When you add, manually update, or auto-update a subscription, the app requests the URL you provided. Built-in/default GeoIP and Geosite sources are fetched from the upstream projects named in the app (for example `FDeghy/Iran-v2ray-rules`, `Loyalsoldier/v2ray-rules-dat`, `Loyalsoldier/geoip`, and `runetfreedom/russia-v2ray-rules-dat` on GitHub), or from another source you choose.
- **App update checks.** If you check for updates, the app contacts GitHub (`api.github.com`) for CatNG's GitHub releases.
- **Latency and IP checks.** When you run a delay test, the app requests a test URL such as `https://www.gstatic.com/generate_204` or `https://www.google.com/generate_204` (or your configured URL). The IP/geolocation check uses `https://api.ip.sb/geoip` (or your configured URL) and sends that request to the selected endpoint to show the exit IP/country.
- **DNS resolver probing.** Scanning a resolver list sends DNS queries to the resolver IP addresses in the list you are testing.
- **Psiphon server list.** The bundled Psiphon engine may fetch Psiphon's signed server list from Psiphon's public endpoint.
- **Thefeed.** The embedded Thefeed engine contacts the domains/keys and feeds you choose, and the reader loads pages and media from the sites you open. Those sites receive normal web requests (IP address, headers, cookies, and any data you submit) under their own privacy policies. Thefeed's embedded browser/WebView may store cookies, cache, and local site data on your device.
- **External links.** Tapping a link can open your browser, app store, or another app, whose privacy policy then applies.

These requests necessarily disclose your IP address, request time, and normal HTTP/TLS
metadata to the destination. CatNG does not send these requests to the CatNG developer.
No advertising or analytics identifiers are added by CatNG.

## VPN and VpnService disclosure

CatNG uses Android's `VpnService` API to provide its core VPN functionality. When you
turn the VPN on:

- Android asks for your consent to let CatNG create a VPN connection, and shows the system VPN key/notification while it is active.
- The VPN routes network traffic from the device (all apps, or only apps you select when per-app proxy is configured) through CatNG to the proxy/VPN connection you chose.
- CatNG's VPN service does not log browsing history, packet contents, or destination history for the developer, and does not sell or share traffic data.
- Traffic is visible to the server/operator you configured, as is normal for any VPN or proxy.
- You can disconnect at any time from the app or Android's VPN settings, which stops the VPN service.

The VPN permission is used only to provide this user-configured network functionality.

## Permissions

- **Internet / network state / local network:** connect to your configured servers and update feeds/assets.
- **Camera:** scan QR codes locally; images are processed on the device for QR decoding and are not uploaded by CatNG.
- **Notifications:** show the foreground VPN/proxy status and update notifications.
- **Foreground service:** keep the VPN/proxy running while the app is in the background.
- **Query installed apps:** display the app list for Android's per-app proxy feature.
- **Receive boot completed:** restore the VPN/proxy only if you enabled Android's always-on VPN or a CatNG setting that starts at boot.

## Sharing, retention, and deletion

CatNG does not sell, rent, or share personal information with advertisers or data
brokers. Information is shared only with services you configure or with Android/other
apps when you invoke sharing, backup, or external-link features.

Data stays on your device until you delete the relevant profile/list/setting, clear
the app's storage, or uninstall the app. Removing a profile does not remove data that
you already sent to a third-party server or exported. Logs in the app are local and
can be cleared from the app.

## Security

CatNG uses the security features of the underlying open-source cores (Xray, Aether,
Psiphon, DNS tunnel engines, and Thefeed) and Android's app sandbox. No method of
electronic storage or transmission is completely secure; use trusted servers and keep
your device and backups secure.

## Children

CatNG is a general-purpose networking tool and is not directed to children under 13
(or the minimum age required in your jurisdiction). The app does not knowingly
collect personal information from children.

## Changes

This policy may be updated as the app changes. The current version is published in
the repository at `PRIVACY.md`; the effective date above shows the latest revision.

## Contact

For privacy questions or reports, open an issue at
the CatNG repository Issues page (do not
include passwords, private keys, or sensitive server details in a public issue).

---

## خلاصهٔ فارسی

CatNG یک کلاینت متن‌باز VPN/پروکسی برای اندروید است. این برنامه حساب کاربری، تبلیغات،
ابزار تحلیلی یا گزارش خطای متمرکز ندارد و پروژهٔ CatNG هیچ سروری برای دریافت
پروفایل‌ها، ترافیک یا داده‌های استفادهٔ شما اجرا نمی‌کند. پروفایل‌ها، اشتراک‌ها،
تنظیمات، لیست‌های ریزالور، پروفایل‌های Thefeed و گزارش‌ها به‌صورت محلی روی دستگاه
شما ذخیره می‌شوند. با فعال‌کردن VPN، اندروید ترافیک شبکه را از طریق `VpnService`
به سروری که خودتان انتخاب کرده‌اید هدایت می‌کند؛ CatNG محتوای ترافیک یا تاریخچهٔ
مرور شما را برای توسعه‌دهنده ذخیره یا ارسال نمی‌کند. سرور یا سرویس مقصدی که انتخاب
می‌کنید می‌تواند اطلاعات اتصال شما را مطابق سیاست خودش ببیند. برنامه برای به‌روزرسانی
اشتراک‌ها، دریافت فایل‌های GeoIP/Geosite، بررسی به‌روزرسانی از GitHub، تست تأخیر/IP،
اسکن ریزالورها، لیست سرور Psiphon و محتوای Thefeed درخواست‌های شبکه انجام می‌دهد که
مقصد آن‌ها در متن بالا توضیح داده شده است. برای حذف داده‌های محلی، پروفایل/لیست را
حذف کنید، داده‌های برنامه را پاک کنید یا برنامه را حذف کنید. پرسش‌های حریم خصوصی را
می‌توانید در بخش Issues مخزن GitHub مطرح کنید.
