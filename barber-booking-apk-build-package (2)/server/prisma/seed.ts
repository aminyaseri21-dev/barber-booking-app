import { PrismaClient } from "@prisma/client";

const prisma = new PrismaClient();

async function main() {
  const salon = await prisma.salon.upsert({
    where: { id: "demo-salon" },
    update: { name: "آرایشگاه نمونه", isActive: true },
    create: { id: "demo-salon", name: "آرایشگاه نمونه", timezone: "Asia/Tehran" }
  });

  const barberUser = await prisma.user.upsert({
    where: { phone: "09120000000" },
    update: { role: "BARBER", isActive: true },
    create: { phone: "09120000000", fullName: "آرایشگر نمونه", role: "BARBER" }
  });

  await prisma.barberProfile.upsert({
    where: { userId: barberUser.id },
    update: { salonId: salon.id, displayName: "آرایشگر نمونه", isBookable: true },
    create: { userId: barberUser.id, salonId: salon.id, displayName: "آرایشگر نمونه" }
  });

  const services = [
    { id: "demo-haircut", name: "کوتاهی مو", priceToman: 180000, durationMin: 40 },
    { id: "demo-beard", name: "اصلاح ریش", priceToman: 90000, durationMin: 25 },
    { id: "demo-fade", name: "فید و سایه", priceToman: 220000, durationMin: 50 },
    { id: "demo-combo", name: "پکیج کامل", priceToman: 280000, durationMin: 70 }
  ];
  for (const service of services) {
    await prisma.service.upsert({
      where: { id: service.id },
      update: { ...service, salonId: salon.id, isActive: true },
      create: { ...service, salonId: salon.id }
    });
  }
  console.log("Demo salon, barber and services are ready. Demo barber phone: 09120000000");
}

main().finally(async () => prisma.$disconnect());
