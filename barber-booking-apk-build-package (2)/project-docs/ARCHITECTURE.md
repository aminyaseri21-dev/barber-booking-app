# ARCHITECTURE

## اجزا
1. Android App: Kotlin, Jetpack Compose, Navigation Compose, ViewModel, Coroutines/Flow.
2. Backend API: Node.js + TypeScript + Fastify.
3. Data: MySQL با Prisma ORM.
4. Notifications: FCM برای Push؛ نیازمند Firebase project و credentials در محیط استقرار.

## لایه‌های اندروید
- presentation: صفحات Compose و اجزای UI
- domain: مدل‌ها، use caseها و قواعد رزرو
- data: Repositoryها، DTOها و DataSource شبکه
- core: مدیریت نشست، خطاها، زمان و قالب‌بندی پول

## ماژول‌های Backend
- auth
- users
- salons
- services
- staff
- availability
- appointments
- notifications
- reports

## مرز اعتماد
تمام مجوزها و قواعد تجاری در Backend اعمال می‌شوند. مخفی کردن دکمه در اپ جایگزین کنترل دسترسی سمت سرور نیست.

## رزرو اتمیک
API رزرو باید در تراکنش دیتابیس بازه زمانی را با رزروهای فعال همان آرایشگر بررسی کند. برای جلوگیری از race condition، تراکنش با قفل‌گذاری مناسب و سیاست retry طراحی می‌شود. تست هم‌زمانی در مرحله ۵ الزامی است.

## API نمونه
- POST /v1/auth/otp/request
- POST /v1/auth/otp/verify
- GET /v1/services
- GET /v1/staff
- GET /v1/availability?staffId=...&date=...
- POST /v1/appointments
- GET /v1/me/appointments
- PATCH /v1/appointments/:id/cancel
- PATCH /v1/staff/appointments/:id/status
- GET /v1/staff/reports/summary


## Stage 4 client/server integration
Android Compose UI -> Retrofit API interface -> Fastify REST endpoints -> Prisma -> MySQL. Bearer JWT is passed on protected booking and appointment endpoints. The current sample client keeps the token in in-memory Compose state only; secure persistent storage is a Stage 5 task.
