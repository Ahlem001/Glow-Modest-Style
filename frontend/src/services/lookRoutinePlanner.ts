/**
 * Looks et routines : sélection locale utilisée en repli quand le Planner Service
 * est injoignable, et étapes des rituels skincare.
 */
import { looks, routineSteps, type Look, type Product } from "../data";
import { getProduct } from "./catalogService";
import { normalizeProfile, type Profile } from "./profileService";
import { streamLookAlternatives } from "./recommendationService";

export function planLook(
  input: Profile,
  occasion: string,
  catalog: readonly Product[],
): { look: Look | null; alternatives: Look[] } {
  const profile = normalizeProfile(input);
  const eligible = [...streamLookAlternatives(looks, profile, occasion)].filter((look) => {
    const pieces = look.ids.map((id) => getProduct(id, catalog));
    return (
      pieces.every(Boolean) &&
      pieces.reduce((sum, piece) => sum + (piece?.price || 0), 0) <= profile.budget
    );
  });
  const best = eligible[0];
  if (!best) return { look: null, alternatives: [] };
  return { look: { ...best, occasion }, alternatives: eligible.slice(1) };
}

export function planRoutine(period: "morning" | "evening") {
  return routineSteps[period].map(([title, description, icon], index) => ({
    step: index + 1,
    title,
    description,
    icon,
  }));
}
