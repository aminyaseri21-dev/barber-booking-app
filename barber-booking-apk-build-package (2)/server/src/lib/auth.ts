import type { FastifyRequest } from "fastify";
import { HttpError } from "./errors.js";

export type Role = "CUSTOMER" | "BARBER" | "OWNER";
export type AuthUser = { sub: string; role: Role };

export async function requireUser(request: FastifyRequest): Promise<AuthUser> {
  try {
    await request.jwtVerify<AuthUser>();
    return request.user as AuthUser;
  } catch {
    throw new HttpError(401, "برای دسترسی باید وارد حساب شوید.");
  }
}

export function requireRole(user: AuthUser, roles: Role[]) {
  if (!roles.includes(user.role)) throw new HttpError(403, "اجازه دسترسی به این بخش را ندارید.");
}
