# Billiards (بیلیارد)

بازی بیلیارد ۸ توپ برای اندروید — بازی با ربات و بازی بلوتوثی بین دو گوشی.

## نسخه‌بندی
- هر زیپ شماره می‌خورد: `Billiards1.zip`, `Billiards2.zip`, ...
- نسخه برنامه در `app/build.gradle.kts` است (`versionCode` و `versionName`). با هر زیپ، `versionCode` یکی بالا می‌رود.
- تغییرات هر نسخه در `CHANGELOG.md`.

## ساخت APK
بعد از push به GitHub، در تب Actions برنامه ساخته می‌شود. فایل APK در Artifacts با نام `Billiards-vX.Y.Z` است.
کلید امضا ثابت است (`app/debug.keystore`) پس نسخه جدید روی قبلی نصب می‌شود.

## آپدیت از زیپ جدید (Termux)
    unzip -o BilliardsN.zip -d Billiards && cd Billiards && git add -A && git commit -m "vX.Y.Z" && git push

## بازی
- عقب بکش (از توپ سفید دور شو) و رها کن؛ هرچه بیشتر بکشی ضربه قوی‌تر است.
- قوانین ۸ توپ: گروه تکرنگ/راه‌راه، خطا = توپ در دست حریف، توپ ۸ آخر.
