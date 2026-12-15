import "dotenv/config";
import Fastify from "fastify";
import cors from "@fastify/cors";
import helmet from "@fastify/helmet";
import jwt from "@fastify/jwt";
import rateLimit from "@fastify/rate-limit";
import { ZodError } from "zod";
import { prisma } from "./lib/prisma.js";
import { HttpError } from "./lib/errors.js";
import { authRoutes } from "./modules/auth.js";
import { catalogRoutes } from "./modules/catalog.js";
import { appointmentRoutes } from "./modules/appointments.js";

const app = Fastify({ logger: true, trustProxy: false });
const port = Number(process.env.PORT ?? 4000);
const secret = process.env.JWT_SECRET;
if (!secret || secret.length < 32) throw new Error("JWT_SECRET must be at least 32 characters.");

await app.register(helmet);
await app.register(cors, { origin: false });
await app.register(rateLimit, { max: 100, timeWindow: "1 minute" });
await app.register(jwt, { secret });
app.get("/health", async () => ({ success: true, service: "barber-booking-api" }));

await authRoutes(app);
await catalogRoutes(app);
await appointmentRoutes(app);

app.setErrorHandler((error, _request, reply) => {
  if (error instanceof HttpError) return reply.code(error.statusCode).send({ success: false, error: error.message });
  if (error instanceof ZodError) return reply.code(400).send({ success: false, error: "اطلاعات ورودی معتبر نیست." });
  if ((error as { code?: string }).code === "P2034") {
    return reply.code(409).send({ success: false, error: "هم‌زمانی رزرو رخ داد؛ لطفاً دوباره تلاش کنید." });
  }
  app.log.error(error);
  return reply.code(500).send({ success: false, error: "خطای داخلی سرور رخ داد." });
});

const shutdown = async () => {
  await app.close();
  await prisma.$disconnect();
  process.exit(0);
};
process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);

try {
  await app.listen({ port, host: process.env.HOST ?? "0.0.0.0" });
} catch (error) {
  app.log.error(error);
  await prisma.$disconnect();
  process.exit(1);
}
