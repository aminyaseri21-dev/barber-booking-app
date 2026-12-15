import type { FastifyInstance } from "fastify";
import { z } from "zod";
import { prisma } from "../lib/prisma.js";
import { requireUser, requireRole } from "../lib/auth.js";
import { HttpError } from "../lib/errors.js";

const createSchema = z.object({
  salonId: z.string().min(1),
  barberId: z.string().min(1),
  serviceId: z.string().min(1),
  startAt: z.string().datetime(),
  customerNote: z.string().max(500).optional()
});

export async function appointmentRoutes(app: FastifyInstance) {
  app.post("/v1/appointments", async (request, reply) => {
    const user = await requireUser(request);
    requireRole(user, ["CUSTOMER"]);
    const parsed = createSchema.safeParse(request.body);
    if (!parsed.success) throw new HttpError(400, "اطلاعات رزرو معتبر نیست.");
    const input = parsed.data;
    const startAt = new Date(input.startAt);

    const [barber, service] = await Promise.all([
      prisma.barberProfile.findFirst({ where: { id: input.barberId, salonId: input.salonId, isBookable: true } }),
      prisma.service.findFirst({ where: { id: input.serviceId, salonId: input.salonId, isActive: true } })
    ]);
    if (!barber || !service) throw new HttpError(404, "آرایشگر یا خدمت موردنظر پیدا نشد.");

    const endAt = new Date(startAt.getTime() + service.durationMin * 60_000);
    if (startAt.getTime() <= Date.now()) throw new HttpError(400, "زمان رزرو باید در آینده باشد.");

    const appointment = await prisma.$transaction(async (tx) => {
      const conflicts = await tx.appointment.count({
        where: {
          barberId: barber.id,
          status: { in: ["PENDING", "CONFIRMED"] },
          startAt: { lt: endAt },
          endAt: { gt: startAt }
        }
      });
      const blocked = await tx.blockedTime.count({
        where: {
          salonId: input.salonId,
          OR: [{ barberId: barber.id }, { barberId: null }],
          startAt: { lt: endAt },
          endAt: { gt: startAt }
        }
      });
      if (conflicts > 0 || blocked > 0) throw new HttpError(409, "این بازه زمانی دیگر آزاد نیست.");
      return tx.appointment.create({
        data: {
          salonId: input.salonId, customerId: user.sub, barberId: barber.id,
          serviceId: service.id, startAt, endAt, priceToman: service.priceToman,
          customerNote: input.customerNote
        },
        select: { id: true, startAt: true, endAt: true, status: true, priceToman: true }
      });
    }, { isolationLevel: "Serializable" });

    return reply.code(201).send({ success: true, data: appointment });
  });

  app.get("/v1/me/appointments", async (request) => {
    const user = await requireUser(request);
    requireRole(user, ["CUSTOMER"]);
    const rows = await prisma.appointment.findMany({
      where: { customerId: user.sub },
      include: { service: { select: { name: true } }, barber: { select: { displayName: true } } },
      orderBy: { startAt: "desc" }, take: 50
    });
    return { success: true, data: rows };
  });

  app.post("/v1/appointments/:id/cancel", async (request, reply) => {
    const user = await requireUser(request);
    requireRole(user, ["CUSTOMER"]);
    const params = z.object({ id: z.string().min(1) }).safeParse(request.params);
    if (!params.success) throw new HttpError(400, "شناسه نوبت معتبر نیست.");
    const appointment = await prisma.appointment.findFirst({
      where: { id: params.data.id, customerId: user.sub }
    });
    if (!appointment) throw new HttpError(404, "نوبت پیدا نشد.");
    if (!["PENDING", "CONFIRMED"].includes(appointment.status) || appointment.startAt.getTime() <= Date.now()) {
      throw new HttpError(409, "این نوبت در وضعیت فعلی قابل لغو نیست.");
    }
    const updated = await prisma.appointment.update({
      where: { id: appointment.id }, data: { status: "CANCELLED" },
      select: { id: true, status: true }
    });
    return reply.send({ success: true, data: updated });
  });

  app.get("/v1/barber/appointments", async (request) => {
    const user = await requireUser(request);
    requireRole(user, ["BARBER", "OWNER"]);
    const profile = await prisma.barberProfile.findFirst({ where: { userId: user.sub } });
    if (!profile && user.role !== "OWNER") throw new HttpError(404, "پروفایل آرایشگر پیدا نشد.");
    const rows = await prisma.appointment.findMany({
      where: profile ? { barberId: profile.id } : {},
      include: {
        service: { select: { name: true } },
        customer: { select: { fullName: true, phone: true } }
      },
      orderBy: { startAt: "asc" }, take: 100
    });
    return { success: true, data: rows };
  });
}
