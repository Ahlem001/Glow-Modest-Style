/** Profile Service (REST) via le Gateway : /api/profiles/**. */
import { json, request } from "./http";

export type RemoteProfile = {
  id: number;
  fullName: string;
  email: string;
  stylePreference: string;
  favoriteColors?: string | null;
  budget: number;
};
export type ProfileInput = Omit<RemoteProfile, "id">;

export const createProfile = (profile: ProfileInput) =>
  request<RemoteProfile>("/api/profiles", { method: "POST", body: json(profile) });

export const getProfile = (id: number) => request<RemoteProfile>(`/api/profiles/${id}`);

export const updateProfile = (id: number, profile: ProfileInput) =>
  request<RemoteProfile>(`/api/profiles/${id}`, { method: "PUT", body: json(profile) });

/** Le Profile Service ne propose pas de recherche par e-mail : on filtre la liste. */
export async function findProfileByEmail(email: string): Promise<RemoteProfile | undefined> {
  const all = await request<RemoteProfile[]>("/api/profiles");
  const target = email.trim().toLowerCase();
  return all.find((profile) => profile.email.toLowerCase() === target);
}
