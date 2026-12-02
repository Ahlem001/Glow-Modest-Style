/** Navigation par hash (#/accueil, #/looks, …). */
export const pages = [
  "home",
  "looks",
  "skincare",
  "makeup",
  "catalog",
  "favorites",
  "profile",
  "login",
  "signup",
  "assistant",
  "scanner",
  "challenges",
] as const;
export type Page = (typeof pages)[number];

const hashes: Record<Page, string> = {
  home: "accueil",
  looks: "looks",
  skincare: "skincare",
  makeup: "makeup",
  catalog: "catalogue",
  favorites: "favoris",
  profile: "profil",
  login: "connexion",
  signup: "inscription",
  assistant: "assistant",
  scanner: "beauty-scanner",
  challenges: "challenges",
};

export function resolvePage(hash: string): Page {
  const path = hash.replace(/^#\/?/, "").split("?")[0];
  return pages.find((page) => hashes[page] === path || page === path) || "home";
}

export function pageHash(page: Page): string {
  return `#/${hashes[page]}`;
}
