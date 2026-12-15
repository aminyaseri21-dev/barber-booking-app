# Barber Booking API

Node.js + Fastify + TypeScript + Prisma + MySQL.

## Setup
Copy `.env.example` to `.env`, configure MySQL and a strong `JWT_SECRET` (at least 32 chars), then run:
```bash
npm install
npx prisma generate
npx prisma migrate dev --name init
npm run db:seed
npm run dev
```

For local development only, set `NODE_ENV=development` and `OTP_DEV_MODE=true`; OTP is printed in server logs. No SMS gateway is configured.

## Routes
- `GET /health`
- `POST /v1/auth/otp/request`
- `POST /v1/auth/otp/verify`
- `GET /v1/services`
- `GET /v1/staff`
- `POST /v1/appointments` (customer JWT)
- `GET /v1/me/appointments` (customer JWT)
- `POST /v1/appointments/:id/cancel` (customer JWT)
- `GET /v1/barber/appointments` (barber/owner JWT)

The demo seed creates a demo salon, one barber profile and four services. Demo barber phone: `09120000000`. Do not use demo seed data as production credentials.
