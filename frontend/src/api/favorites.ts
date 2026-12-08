/** Favorites & Feedback Service (REST) via le Gateway : /api/favorites/** → /api/v1/favorites/**. */
import { json, request } from "./http";

type Favorite = { id: number; userId: number; productId: number };
export type Feedback = { id: number; userId: number; productId: number; rating: number; comment?: string };

export async function listFavorites(userId: number): Promise<number[]> {
  const favorites = await request<Favorite[]>(`/api/favorites/users/${userId}`);
  return favorites.map((favorite) => favorite.productId);
}
export const addFavorite = (userId: number, productId: number) =>
  request<Favorite>("/api/favorites", { method: "POST", body: json({ userId, productId }) });
export const removeFavorite = (userId: number, productId: number) =>
  request<void>(`/api/favorites/users/${userId}/products/${productId}`, { method: "DELETE" });

export const listUserFeedback = (userId: number) =>
  request<Feedback[]>(`/api/favorites/users/${userId}/feedback`);

/** Crée la note, ou la met à jour si l'utilisatrice avait déjà noté ce produit. */
export async function rateProduct(userId: number, productId: number, rating: number, existing?: number) {
  const body = json({ userId, productId, rating });
  return existing
    ? request<Feedback>(`/api/favorites/feedback/${existing}`, { method: "PUT", body })
    : request<Feedback>("/api/favorites/feedback", { method: "POST", body });
}
