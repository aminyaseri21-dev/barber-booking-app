# QA & Release Checklist — Stage 5

## A. Static checks
- [ ] Android Studio Gradle Sync
- [ ] `./gradlew :app:assembleDebug`
- [ ] `cd server && npm ci`
- [ ] `cd server && npm run typecheck`
- [ ] `cd server && npx prisma validate`
- [ ] `cd server && npx prisma generate`
- [ ] Apply migrations to a clean MySQL database and run `npm run db:seed`

## B. Authentication
- [ ] Valid Iranian mobile number requests a development OTP.
- [ ] Incorrect OTP is rejected.
- [ ] OTP expires after configured TTL.
- [ ] OTP is rejected after five failed attempts.
- [ ] A consumed OTP cannot be reused.
- [ ] Production refuses OTP login until an SMS provider is configured.
- [ ] JWT expiry and disabled-user behavior are verified.
- [ ] Customer cannot call barber-only endpoints and barber cannot create customer bookings.

## C. Booking
- [ ] Customer sees only active services and bookable barbers.
- [ ] Past appointment time is rejected.
- [ ] A booking overlapping an existing booking is rejected.
- [ ] A booking overlapping a blocked interval is rejected.
- [ ] Parallel booking attempts for the same barber/time are tested against MySQL.
- [ ] Customer can only see/cancel their own appointments.
- [ ] Started or completed appointments cannot be cancelled.
- [ ] Barber sees appointments assigned to their own profile only.

## D. Android
- [ ] Test on emulator and at least one physical Android device.
- [ ] Emulator uses `http://10.0.2.2:4000/`; physical device uses the development computer's LAN IP.
- [ ] Token survives app restart and is encrypted using Android Keystore.
- [ ] Logout clears stored token and role.
- [ ] Network failures show a recoverable error.
- [ ] RTL layout and Persian labels are reviewed on small screens.

## E. Production release blockers
- [ ] Configure an SMS provider and remove development OTP logging.
- [ ] Use HTTPS and production domain.
- [ ] Set production CORS allowlist, database credentials and random secrets.
- [ ] Add availability/calendar endpoint and working-hours enforcement.
- [ ] Add management flows for salon, services, staff and work hours.
- [ ] Add Android release signing and backup/restore policy review.
- [ ] Complete privacy policy, terms, data retention and operational monitoring.
