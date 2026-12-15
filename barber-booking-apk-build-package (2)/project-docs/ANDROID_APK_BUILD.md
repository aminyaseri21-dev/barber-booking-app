# راهنمای گرفتن APK

## مسیر پیشنهادی: GitHub Actions
- کل محتوای ZIP را در یک repository بارگذاری کن.
- شاخه اصلی را `main` نام‌گذاری کن.
- از تب Actions، workflow به نام Build Android APK را اجرا کن.
- فایل APK را از قسمت Artifacts دانلود کن.

## آدرس API
در GitHub → Settings → Secrets and variables → Actions → Variables یک متغیر با نام `API_BASE_URL` بساز.
نمونه: `https://your-domain.example/`
آدرس باید به `/` ختم شود و سرور باید از اینترنت و HTTPS در دسترس باشد.

## هشدار
- APK ساخته‌شده در این workflow نسخه Debug است.
- `https://api.example.com/` آدرس نمونه است و تا زمان جایگزینی، به سرور واقعی وصل نمی‌شود.
- ورود OTP در سرور فعلی فقط در حالت توسعه فعال است. برای استفاده عمومی باید درگاه پیامک متصل شود.
- ساخت APK در این محیط اجرا نشده؛ workflow باید در GitHub اجرا شود تا خروجی واقعی تولید شود.
