import type { FastifyInstance } from "fastify";
import { createHmac, randomInt, timingSafeEqual } from "node:crypto";
import { z } from "zod";
import { prisma } from "../lib/prisma.js";
import { HttpError } from "../lib/errors.js";

const phoneSchema = z.string().regex(/^\+?[0-9]{10,15}$/, "شماره موبایل معتبر نیست.");
const hash = (value: string) => {
  const pepper = process.env.OTP_PEPPER ?? process.env.JWT_SECRET;
  if (!pepper || pepper.length < 32) throw new Error("OTP_PEPPER or JWT_SECRET must be at least 32 characters.");
  return createHmac("sha256", pepper).update(value).digest("hex");
};

export async function authRoutes(app: FastifyInstance) {
  app.post("/v1/auth/otp/request", async (request, reply) => {
    const parsed = z.object({ phone: phoneSchema }).safeParse(request.body);
    if (!parsed.success) throw new HttpError(400, "اطلاعات ورودی معتبر نیست.");
    const phone = parsed.data.phone;
    if (process.env.NODE_ENV === "production") {
      throw new HttpError(503, "در حال حاضر سرویس ارسال پیامک پیکربندی نشده است.");
    }
    if (process.env.OTP_DEV_MODE !== "true") {
      throw new HttpError(503, "ورود آزمایشی غیرفعال است و سرویس پیامک تنظیم نشده است.");
    }
    const code = String(randomInt(100000, 1000000));
    const expiresAt = new Date(Date.now() + Number(process.env.OTP_TTL_SECONDS ?? 300) * 1000);

    await prisma.otpChallenge.updateMany({
      where: { phone, consumedAt: null },
      data: { consumedAt: new Date() }
    });
    await prisma.otpChallenge.create({ data: { phone, codeHash: hash(code), expiresAt } });

    // فقط برای توسعه محلی؛ در production باید OTP از سرویس پیامک ارسال شود.
    request.log.info({ phone, developmentOtp: code }, "Development OTP");
    return reply.code(202).send({ success: true, message: "اگر شماره معتبر باشد، کد تأیید ارسال می‌شود." });
  });

  app.post("/v1/auth/otp/verify", async (request, reply) => {
    const parsed = z.object({ phone: phoneSchema, code: z.string().regex(/^\d{6}$/) }).safeParse(request.body);
    if (!parsed.success) throw new HttpError(400, "شماره یا کد تأیید معتبر نیست.");
    const { phone, code } = parsed.data;
    const challenge = await prisma.otpChallenge.findFirst({
      where: { phone, consumedAt: null, expiresAt: { gt: new Date() } },
      orderBy: { createdAt: "desc" }
    });
    if (!challenge || challenge.attempts >= 5) throw new HttpError(401, "کد تأیید نامعتبر یا منقضی شده است.");

    const supplied = Buffer.from(hash(code));
    const expected = Buffer.from(challenge.codeHash);
    const valid = supplied.length === expected.length && timingSafeEqual(supplied, expected);
    await prisma.otpChallenge.update({
      where: { id: challenge.id },
      data: { attempts: { increment: 1 }, ...(valid ? { consumedAt: new Date() } : {}) }
    });
    if (!valid) throw new HttpError(401, "کد تأیید اشتباه است.");

    const user = await prisma.user.upsert({
      where: { phone },
      update: {},
      create: { phone, role: "CUSTOMER" }
    });
    if (!user.isActive) throw new HttpError(403, "حساب کاربری غیرفعال است.");
    const token = app.jwt.sign({ sub: user.id, role: user.role }, { expiresIn: "7d" });
    return reply.send({ success: true, token, user: { id: user.id, phone: user.phone, role: user.role, fullName: user.fullName } });
  });
}
