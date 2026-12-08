/** Catalog Service (REST) via le Gateway : /api/catalog/** → /api/v1/**. */
import { images, products as referenceCatalog, type Product } from "../data";
import { request } from "./http";

type CatalogProduct = {
  id: number;
  name: string;
  description?: string | null;
  category: string;
  brand?: string | null;
  price: number;
  currency?: string;
  imageUrl?: string | null;
};
type Page<T> = { content: T[] };

/** Catégories du Catalog Service (codes) ↔ libellés de l'interface. */
export const categoryLabels: Record<string, string> = {
  HIJAB: "Hijabs",
  TOP: "Vêtements",
  BOTTOM: "Vêtements",
  DRESS: "Vêtements",
  CLOTHING: "Vêtements",
  MAKEUP: "Makeup",
  SKINCARE: "Skincare",
  BAG: "Accessoires",
  ACCESSORY: "Accessoires",
};
/** Libellé de la pièce dans une tenue (catégories détaillées du catalogue). */
export const pieceLabels: Record<string, string> = {
  HIJAB: "Hijab",
  TOP: "Haut",
  BOTTOM: "Bas",
  DRESS: "Robe / abaya",
  CLOTHING: "Tenue",
  BAG: "Sac",
  ACCESSORY: "Accessoire",
  MAKEUP: "Makeup",
  SKINCARE: "Skincare",
};

/** Image locale utilisée quand un produit n'a pas d'image ou que son image ne charge pas. */
export function fallbackImage(category: string): string {
  switch (category) {
    case "Skincare":
      return images.serum;
    case "Makeup":
      return images.makeup;
    case "Vêtements":
      return images.clothes;
    case "Accessoires":
      return images.bag;
    default:
      return images.hijab;
  }
}

function toProduct(item: CatalogProduct): Product {
  const category = categoryLabels[item.category?.toUpperCase()] || item.category || "Accessoires";
  const reference =
    referenceCatalog.find((product) => product.name === item.name) ||
    referenceCatalog.find((product) => product.id === item.id);
  return {
    id: item.id,
    name: item.name,
    category,
    price: Number(item.price),
    desc: item.description || item.brand || "",
    // Les produits de référence (reconnus par leur nom) utilisent les photos du dossier
    // public/images/products et leurs nuanciers ; les autres produits ajoutés via l'API
    // utilisent l'image enregistrée dans le catalogue.
    image: reference ? reference.image : item.imageUrl || fallbackImage(category),
    colors: reference ? reference.colors : [],
    brand: item.brand || undefined,
    code: item.category?.toUpperCase(),
  };
}

export async function fetchCatalog(): Promise<Product[]> {
  const page = await request<Page<CatalogProduct>>("/api/catalog/products?page=0&size=100&sort=id");
  return (page?.content || []).map(toProduct);
}
