import type { FastifyInstance } from "fastify";
import { prisma } from "../lib/prisma.js";

export async function catalogRoutes(app: FastifyInstance) {
  app.get("/v1/services", async () => {
    const services = await prisma.service.findMany({
      where: { isActive: true, salon: { isActive: true } },
      select: { id: true, salonId: true, name: true, description: true, priceToman: true, durationMin: true },
      orderBy: [{ salonId: "asc" }, { name: "asc" }]
    });
    return { success: true, data: services };
  });

  app.get("/v1/staff", async () => {
    const staff = await prisma.barberProfile.findMany({
      where: { isBookable: true, salon: { isActive: true }, user: { isActive: true } },
      select: { id: true, salonId: true, displayName: true },
      orderBy: { displayName: "asc" }
    });
    return { success: true, data: staff };
  });
}
