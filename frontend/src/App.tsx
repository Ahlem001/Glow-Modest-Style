import { useEffect, useMemo, useRef, useState } from "react";
import Icon from "./Icon";
import AuthPage from "./pages/AuthPage";
import IntelligentFeatures, { SmartDiscover } from "./pages/IntelligentFeatures";
import OpenBeautyShowcase from "./components/OpenBeautyShowcase";
import ProductImage from "./components/ProductImage";
import { Button as GlowButton } from "./components/glow-ui";
import { resolvePage, pageHash, type Page } from "./lib/router";
import { clientId, load, save, type SessionUser } from "./lib/session";
import { listProducts } from "./services/catalogService";
import { toggleProductFavorite, toggleSavedLook, rateItem } from "./services/favoritesFeedbackService";
import { planLook, planRoutine } from "./services/lookRoutinePlanner";
import { normalizeProfile } from "./services/profileService";
import { rankLooks } from "./services/recommendationService";
import { fetchCatalog } from "./api/catalog";
import { getProfile, updateProfile, type RemoteProfile } from "./api/profile";
import { addFavorite, listFavorites, listUserFeedback, rateProduct, removeFavorite } from "./api/favorites";
import { checkAvailability, availabilityLabel } from "./api/partnerStore";
import { generatePlan, occasionCodes, type PlanResponse } from "./api/planner";
import { images, looks, products as referenceCatalog, total, type Look, type Product } from "./data";

const nav: { page: Page; label: string; icon: string }[] = [
  { page: "home", label: "Mon inspiration", icon: "home" },
  { page: "looks", label: "Mes looks", icon: "hanger" },
  { page: "skincare", label: "Ma routine skincare", icon: "drop" },
  { page: "makeup", label: "Makeup", icon: "makeup" },
  { page: "catalog", label: "Le catalogue", icon: "grid" },
  { page: "assistant", label: "AI Assistant", icon: "sparkles" },
  { page: "scanner", label: "Beauty Scanner", icon: "scan" },
  { page: "challenges", label: "Glow Challenges", icon: "trophy" },
];
const styles = ["Minimaliste chic", "Soft & féminin", "Élégant", "Casual confortable"];
const occasions = [
  "Quotidien / Campus",
  "Travail / Stage",
  "Sortie entre amies",
  "Événement spécial",
];
const palettes = ["Neutres", "Pastels", "Terre", "Contrastes"];
const categories = [
  { name: "Hijabs", desc: "La douceur des matières", img: images.hijab, icon: "flower" },
  { name: "Skincare", desc: "Un rituel rien qu’à toi", img: images.skincare, icon: "drop" },
  { name: "Makeup", desc: "Révèle ton éclat naturel", img: images.makeup, icon: "makeup" },
  { name: "Vêtements", desc: "Modest, mais jamais ordinaire", img: images.clothes, icon: "hanger" },
];
const titles: Record<Page, string> = {
  home: "Mon inspiration",
  looks: "Mon studio de looks",
  skincare: "Ma routine skincare",
  makeup: "Mon univers makeup",
  catalog: "Le catalogue",
  favorites: "Mes favoris",
  profile: "Mon profil",
  login: "Connexion",
  signup: "Inscription",
  assistant: "Glow AI Assistant",
  scanner: "Beauty Product Scanner",
  challenges: "Glow Challenges",
};
type Preferences = { style: string; colors: string; occasion: string; budget: number };
const defaultPreferences: Preferences = {
  style: styles[0],
  colors: palettes[0],
  occasion: occasions[0],
  budget: 200,
};

/** Zone du visage d'un produit makeup, pour les filtres de la page Makeup. */
function makeupZone(name: string): string {
  const value = name.toLowerCase();
  if (/gloss|rouge|lèvre|levre|lip/.test(value)) return "Lèvres";
  if (/mascara|liner|fard|palette|sourcil|yeux/.test(value)) return "Yeux";
  return "Teint";
}

/** Ordre d'affichage des pièces d'une tenue. */
const pieceOrder = ["HIJAB", "TOP", "BOTTOM", "DRESS", "CLOTHING", "BAG", "ACCESSORY", "MAKEUP", "SKINCARE"];

/** Transforme le plan du Planner Service en look affichable. */
function lookFromPlan(plan: PlanResponse, catalog: readonly Product[], prefs: Preferences): Look | null {
  const planned = plan.looks[0];
  if (!planned?.items.length) return null;
  const items = [...planned.items].sort(
    (a, b) => pieceOrder.indexOf(a.category) - pieceOrder.indexOf(b.category),
  );
  const ids = items.map((item) => item.productId);
  const lead =
    items.find((item) => item.category === "DRESS") ||
    items.find((item) => item.category === "HIJAB") ||
    items.find((item) => item.category === "TOP") ||
    items[0];
  const image =
    catalog.find((product) => product.id === lead.productId)?.image || lead.imageUrl || images.hijab;
  const pieces = items.map((item) => item.name);
  const list =
    pieces.length > 1 ? `${pieces.slice(0, -1).join(", ")} et ${pieces[pieces.length - 1]}` : pieces[0];
  return {
    id: `plan-${plan.id}`,
    title: `${prefs.occasion.split(" / ")[0]} · ${prefs.style}`,
    desc: `Une tenue complète pour ton occasion : ${list}.`,
    ids,
    occasion: prefs.occasion,
    style: prefs.style,
    color: prefs.colors,
    image,
  };
}

export default function App() {
  const [page, setPage] = useState<Page>(() => resolvePage(window.location.hash));
  const [user, setUser] = useState<SessionUser | null>(() => load<SessionUser | null>("user", null));
  const [menu, setMenu] = useState(false);
  const [draftName, setDraftName] = useState(() => load<SessionUser | null>("user", null)?.name || "");
  const [prefs, setPrefs] = useState<Preferences>(() => load("preferences", defaultPreferences));
  const { style, colors, occasion, budget } = prefs;
  const setStyle = (value: string) => setPrefs((p) => ({ ...p, style: value }));
  const setOccasion = (value: string) => setPrefs((p) => ({ ...p, occasion: value }));
  const setBudget = (value: number) => setPrefs((p) => ({ ...p, budget: value }));
  const setColors = (value: string) => setPrefs((p) => ({ ...p, colors: value }));
  const [catalog, setCatalog] = useState<Product[]>(referenceCatalog);
  const [catalogOnline, setCatalogOnline] = useState<boolean | null>(null);
  const [featured, setFeatured] = useState<Look>(looks[0]);
  const [generated, setGenerated] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [planStock, setPlanStock] = useState<"verified" | "partial" | null>(null);
  const [saved, setSaved] = useState<Look[]>(() => load("saved-looks", []));
  const [favorites, setFavorites] = useState<number[]>(() => load("guest-favorites", []));
  const [ratings, setRatings] = useState<Record<string, number>>(() => load("look-ratings", {}));
  const [feedbackIds, setFeedbackIds] = useState<Record<number, number>>({});
  const [category, setCategory] = useState("Tout");
  const [search, setSearch] = useState("");
  const [sort, setSort] = useState("recommended");
  const [period, setPeriod] = useState<"morning" | "evening">("morning");
  const [checked, setChecked] = useState<{ morning: number[]; evening: number[] }>(() =>
    load("routine-checked", { morning: [], evening: [] }),
  );
  const [selectedRoutine, setSelectedRoutine] = useState<number[]>(() => load("routine-products", []));
  const [makeupFilter, setMakeupFilter] = useState("Tout");
  const [stock, setStock] = useState<Record<number, string>>({});
  const [stockLoading, setStockLoading] = useState<number[]>([]);
  const [toast, setToast] = useState("");
  const [detail, setDetail] = useState<Product | null>(null);
  const [savingProfile, setSavingProfile] = useState(false);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const resultRef = useRef<HTMLElement | null>(null);
  const name = user?.name || "";
  const initial = name[0]?.toUpperCase() || "G";

  // Persistance locale des données propres à l'interface.
  useEffect(() => save("preferences", prefs), [prefs]);
  useEffect(() => save("saved-looks", saved), [saved]);
  useEffect(() => save("look-ratings", ratings), [ratings]);
  useEffect(() => save("routine-checked", checked), [checked]);
  useEffect(() => save("routine-products", selectedRoutine), [selectedRoutine]);
  useEffect(() => {
    if (!user) save("guest-favorites", favorites);
  }, [favorites, user]);
  useEffect(() => save("user", user), [user]);

  // Catalogue réel (Catalog Service). En cas d'indisponibilité, le catalogue de référence reste affiché.
  useEffect(() => {
    let cancelled = false;
    fetchCatalog()
      .then((remote) => {
        if (cancelled) return;
        if (remote.length) setCatalog(remote);
        setCatalogOnline(true);
      })
      .catch(() => !cancelled && setCatalogOnline(false));
    return () => {
      cancelled = true;
    };
  }, []);

  // Données de l'utilisatrice connectée : profil, favoris et avis (Profile + Favorites Services).
  useEffect(() => {
    if (!user) return;
    let cancelled = false;
    getProfile(user.id)
      .then((profile) => {
        if (cancelled) return;
        applyRemoteProfile(profile);
      })
      .catch((error) => {
        if (!cancelled && error?.status === 404) {
          setUser(null);
          notify("Ton profil est introuvable. Connecte-toi à nouveau.");
        }
      });
    listFavorites(user.id)
      .then((ids) => !cancelled && setFavorites(ids))
      .catch(() => undefined);
    listUserFeedback(user.id)
      .then((items) => {
        if (cancelled) return;
        setRatings((previous) => ({
          ...previous,
          ...Object.fromEntries(items.map((item) => [`product-${item.productId}`, item.rating])),
        }));
        setFeedbackIds(Object.fromEntries(items.map((item) => [item.productId, item.id])));
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [user?.id]);

  useEffect(() => {
    function syncPage() {
      setPage(resolvePage(window.location.hash));
      setMenu(false);
    }
    window.addEventListener("hashchange", syncPage);
    return () => window.removeEventListener("hashchange", syncPage);
  }, []);

  useEffect(
    () => () => {
      if (toastTimer.current) clearTimeout(toastTimer.current);
    },
    [],
  );

  useEffect(() => {
    if (!detail) return;
    const previousFocus = document.activeElement as HTMLElement | null;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    function handleKey(event: KeyboardEvent) {
      if (event.key === "Escape") setDetail(null);
      if (event.key !== "Tab") return;
      const controls = document.querySelectorAll<HTMLElement>(
        ".product-modal button:not([disabled])",
      );
      const first = controls[0];
      const last = controls[controls.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last?.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first?.focus();
      }
    }
    document.addEventListener("keydown", handleKey);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", handleKey);
      previousFocus?.focus();
    };
  }, [detail]);

  function applyRemoteProfile(profile: RemoteProfile) {
    setPrefs((previous) => ({
      ...previous,
      style: styles.includes(profile.stylePreference) ? profile.stylePreference : previous.style,
      colors: palettes.includes(profile.favoriteColors || "") ? profile.favoriteColors! : previous.colors,
      budget: Math.max(30, Math.min(400, Math.round(Number(profile.budget) || previous.budget))),
    }));
    setDraftName(profile.fullName);
    setUser((current) =>
      current && current.id === profile.id
        ? { ...current, name: profile.fullName, email: profile.email }
        : current,
    );
  }
  function notify(message: string) {
    setToast(message);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(""), 3600);
  }
  function go(next: Page) {
    setPage(next);
    window.location.hash = pageHash(next);
    setMenu(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  }
  function productById(id: number) {
    return catalog.find((product) => product.id === id);
  }
  function toggleFavorite(id: number) {
    const removing = favorites.includes(id);
    setFavorites((previous) => toggleProductFavorite(previous, id));
    notify(removing ? "Produit retiré des favoris." : "Un nouveau coup de cœur dans tes favoris.");
    if (!user) return;
    (removing ? removeFavorite(user.id, id) : addFavorite(user.id, id)).catch((error) => {
      // Déjà en favori (400) ou déjà retiré (404) côté serveur : l'état affiché est correct.
      if ((!removing && error?.status === 400) || (removing && error?.status === 404)) return;
      setFavorites((previous) => toggleProductFavorite(previous, id));
      notify("Tes favoris n’ont pas pu être mis à jour. Réessaie dans un instant.");
    });
  }
  function addFavorites(ids: number[]) {
    const added = ids.filter((id) => !favorites.includes(id));
    setFavorites((previous) => [...new Set([...previous, ...ids])]);
    notify("Les pièces sont dans tes favoris.");
    if (user) added.forEach((id) => addFavorite(user.id, id).catch(() => undefined));
  }
  function saveLook(look: Look) {
    setSaved((previous) => toggleSavedLook(previous, look));
    notify(
      saved.some((item) => item.id === look.id)
        ? "Look retiré de ta collection."
        : "Ton look a rejoint ta collection.",
    );
  }
  async function verifyStock(product: Product) {
    if (stockLoading.includes(product.id)) return;
    setStockLoading((previous) => [...previous, product.id]);
    const result = await checkAvailability(product.id);
    setStockLoading((previous) => previous.filter((id) => id !== product.id));
    setStock((previous) => ({ ...previous, [product.id]: result.label }));
    notify(
      result.status === "unknown"
        ? `${product.name} : la boutique partenaire n’a pas pu confirmer le stock.`
        : `${product.name} : ${result.label.toLowerCase()}.`,
    );
  }
  function rate(id: string, value: number) {
    setRatings((previous) => rateItem(previous, id, value));
    notify("Merci pour ton avis !");
    const productId = id.startsWith("product-") ? Number(id.slice(8)) : null;
    if (!user || productId === null) return;
    rateProduct(user.id, productId, value, feedbackIds[productId])
      .then((feedback) => setFeedbackIds((previous) => ({ ...previous, [productId]: feedback.id })))
      .catch(() => notify("Ton avis n’a pas pu être enregistré. Réessaie dans un instant."));
  }
  function rankedLooks() {
    return rankLooks(looks, { name, style, colors, budget }, occasion);
  }
  /** Fait défiler la page jusqu'aux pièces du look qui vient d'être généré. */
  function showPieces() {
    setTimeout(() => resultRef.current?.scrollIntoView({ behavior: "smooth", block: "start" }), 150);
  }
  function applyLocalSelection(message: string) {
    const result = planLook({ name, style, colors, budget }, occasion, catalog);
    if (!result.look) {
      setGenerated(false);
      notify("Aucun look complet dans ce budget : augmente un peu ton budget pour cette occasion.");
      return;
    }
    setFeatured(result.look);
    setGenerated(true);
    setPlanStock(null);
    notify(message);
    if (page === "looks") showPieces();
  }
  async function generate() {
    if (generating) return;
    if (!user) {
      applyLocalSelection("Voici notre sélection pour toi. Crée ton espace pour des looks générés selon ton profil.");
      return;
    }
    setGenerating(true);
    try {
      const plan = await generatePlan({
        profileId: user.id,
        occasion: occasionCodes[occasion] || "DAILY",
        budget,
        style,
        preferredColors: [colors],
        // Le Planner compose hijab + haut + bas (ou robe / abaya) + sac selon l'occasion.
        categories: ["HIJAB", "TOP", "BOTTOM", "DRESS", "CLOTHING", "BAG"],
        includeRoutine: false,
      });
      const look = lookFromPlan(plan, catalog, prefs);
      if (!look) {
        applyLocalSelection("Le Planner n’a pas trouvé de look complet : voici notre sélection.");
        return;
      }
      setFeatured(look);
      setGenerated(true);
      const items = plan.looks[0].items;
      setStock((previous) => ({
        ...previous,
        ...Object.fromEntries(
          items.map((item) => {
            const status =
              item.availability?.status === "AVAILABLE"
                ? "available"
                : item.availability?.status === "OUT_OF_STOCK"
                  ? "unavailable"
                  : "unknown";
            return [item.productId, availabilityLabel(status, item.availability?.quantity ?? null)];
          }),
        ),
      }));
      const verified = items.every((item) => item.availability?.status === "AVAILABLE");
      setPlanStock(verified ? "verified" : "partial");
      if (page === "looks") showPieces();
      notify(
        verified
          ? "Une nouvelle inspiration, pensée pour toi."
          : "Ton look est prêt. Certaines disponibilités restent à confirmer.",
      );
    } catch (error) {
      const status = (error as { status?: number })?.status;
      applyLocalSelection(
        status && status < 500
          ? "Aucun produit ne correspond à ce budget côté Planner : voici notre sélection."
          : "Le Planner est momentanément indisponible : voici notre sélection.",
      );
    } finally {
      setGenerating(false);
    }
  }
  async function saveProfile() {
    const updated = normalizeProfile({ name: draftName, style, colors, budget });
    if (!user) {
      notify("Tes préférences sont enregistrées sur cet appareil. Crée ton espace pour les retrouver partout.");
      return;
    }
    setSavingProfile(true);
    try {
      const profile = await updateProfile(user.id, {
        fullName: updated.name,
        email: user.email,
        stylePreference: updated.style,
        favoriteColors: updated.colors,
        budget: updated.budget,
      });
      applyRemoteProfile(profile);
      notify("Tes préférences sont à jour. Faisons place à l’inspiration !");
    } catch {
      notify("Ton profil n’a pas pu être enregistré. Réessaie dans un instant.");
    } finally {
      setSavingProfile(false);
    }
  }
  function logout() {
    setUser(null);
    setDraftName("");
    setFavorites(load("guest-favorites", []));
    setFeedbackIds({});
    setRatings((previous) =>
      Object.fromEntries(Object.entries(previous).filter(([key]) => !key.startsWith("product-"))),
    );
    go("login");
    notify("Tu es déconnectée. À très vite !");
  }

  function renderProductCard({ product }: { product: Product }) {
    const isFavorite = favorites.includes(product.id);
    return (
      <article className="product-card" key={product.id}>
        <button
          className={`favorite-button ${isFavorite ? "is-saved" : ""}`}
          onClick={() => toggleFavorite(product.id)}
          aria-label={`${isFavorite ? "Retirer" : "Ajouter"} ${product.name} ${isFavorite ? "des" : "aux"} favoris`}
        >
          <Icon name="heart" size={18} />
        </button>
        <button
          className={`product-photo photo-${product.category}`}
          onClick={() => setDetail(product)}
          aria-label={`Découvrir ${product.name}`}
        >
          <ProductImage product={product} loading="lazy" />
          {product.id === 1 && <span className="photo-label">Coup de cœur</span>}
        </button>
        <div className="product-info">
          <div className="product-category">{product.category}</div>
          <button className="product-name" onClick={() => setDetail(product)}>
            {product.name}
          </button>
          <p>{product.desc}</p>
          <div className="product-price">
            <strong>
              {product.price}
              <small> DT</small>
            </strong>
            <div className="color-dots">
              {product.colors.map((color) => (
                <span key={color} style={{ background: color }} />
              ))}
            </div>
          </div>
          <button
            className={`stock-button ${stock[product.id] === "Stock inconnu" || stock[product.id] === "Épuisé" ? "unknown" : ""}`}
            onClick={() => verifyStock(product)}
            disabled={stockLoading.includes(product.id)}
          >
            <span className="status-dot" />
            {stockLoading.includes(product.id)
              ? "Vérification en cours…"
              : stock[product.id] || "Vérifier la disponibilité"}
            <Icon name="refresh" size={11} />
          </button>
        </div>
      </article>
    );
  }
  function renderRating({ id }: { id: string }) {
    return (
      <div className="rating">
        <span>Ton avis</span>
        {[1, 2, 3, 4, 5].map((value) => (
          <button
            key={value}
            className={(ratings[id] || 0) >= value ? "rated" : ""}
            aria-label={`Noter ${value} sur 5`}
            onClick={() => rate(id, value)}
          >
            <Icon name="star" size={17} />
          </button>
        ))}
        {ratings[id] ? <small>{ratings[id]}/5</small> : null}
      </div>
    );
  }
  function renderLookCard({ look, rank }: { look: Look; rank?: number }) {
    return (
      <article className="look-card" key={look.id}>
        <div className={`look-image look-${look.id}`}>
          <img src={look.image} alt={`Inspiration ${look.title}`} loading="lazy" />
          <span className="look-rank">{rank ? `0${rank} · Pour toi` : look.style}</span>
          <button
            className={`favorite-button ${saved.some((x) => x.id === look.id) ? "is-saved" : ""}`}
            onClick={() => saveLook(look)}
            aria-label={`Sauvegarder ${look.title}`}
          >
            <Icon name="heart" size={19} />
          </button>
        </div>
        <div className="look-info">
          <div className="look-title">
            <h3>{look.title}</h3>
            <strong>
              {total(look, catalog)} <small>DT</small>
            </strong>
          </div>
          <p>{look.desc}</p>
          <div className="tags">
            <span>{look.occasion}</span>
            <span>{look.color}</span>
          </div>
          <button
            className="text-link"
            onClick={() => {
              setFeatured(look);
              setGenerated(true);
              go("looks");
              window.scrollTo({ top: 0 });
            }}
          >
            Découvrir les pièces <Icon name="arrow" size={15} />
          </button>
          {renderRating({ id: look.id })}
        </div>
      </article>
    );
  }
  function renderPlanner() {
    return (
      <section className="panel planner-panel">
        <div className="panel-heading">
          <div className="heading-icon">
            <Icon name="sparkles" size={19} />
          </div>
          <div>
            <h3>Et si on créait ton prochain look ?</h3>
            <p>Quelques envies, une inspiration qui te ressemble.</p>
          </div>
        </div>
        <div className="planner-fields">
          <label>
            Pour quelle occasion ?
            <select value={occasion} onChange={(e) => setOccasion(e.target.value)}>
              {occasions.map((item) => (
                <option key={item}>{item}</option>
              ))}
            </select>
          </label>
          <label>
            Ton envie du moment
            <select value={style} onChange={(e) => setStyle(e.target.value)}>
              {styles.map((item) => (
                <option key={item}>{item}</option>
              ))}
            </select>
          </label>
        </div>
        <div className="budget-label">
          <label htmlFor="look-budget">Ton budget, en toute liberté</label>
          <strong>
            {budget} <small>DT</small>
          </strong>
        </div>
        <input
          aria-label="Budget du look"
          id="look-budget"
          className="budget-range"
          type="range"
          min="30"
          max="400"
          step="5"
          value={budget}
          onChange={(e) => setBudget(Number(e.target.value))}
          style={{ "--range": `${((budget - 30) / 370) * 100}%` } as React.CSSProperties}
        />
        <div className="range-limits">
          <span>30 DT</span>
          <span>400 DT</span>
        </div>
        <button className="button primary full" onClick={generate} disabled={generating}>
          <Icon name={generating ? "refresh" : "sparkles"} size={16} />
          {generating ? "Composition de ton look…" : "Générer mon inspiration"}
          <Icon name="arrow" size={16} />
        </button>
        <p className="form-note">
          <Icon name="shield" size={12} /> Adapté à ton profil, ton style et ton budget
        </p>
      </section>
    );
  }
  function renderSuggestion() {
    return (
      <section className="panel suggestion-panel">
        <div className="suggestion-top">
          <span className="eyebrow">TA DOSE D’INSPIRATION</span>
          <span className="small-pill">
            <span />
            {generated ? "Juste pour toi" : "Sélection du jour"}
          </span>
        </div>
        <div className="suggestion-content">
          <div className="suggestion-img">
            <ProductImage src={featured.image} alt={featured.title} category="Hijabs" />
            <span>
              <Icon name="sparkles" size={13} />
              {featured.style}
            </span>
          </div>
          <div className="suggestion-copy">
            <h3>{featured.title}</h3>
            <p>{featured.desc}</p>
            <div className="tags">
              <span>{featured.occasion.split(" / ")[0]}</span>
              <span>{featured.color}</span>
            </div>
            <ul className="look-pieces" aria-label="Les pièces du look">
              {featured.ids
                .map(productById)
                .filter((product): product is Product => !!product)
                .map((product) => (
                  <li key={product.id}>
                    <button type="button" onClick={() => setDetail(product)}>
                      <ProductImage product={product} loading="lazy" />
                      <span>
                        <strong>{product.name}</strong>
                        <small>{product.price} DT</small>
                      </span>
                      <Icon name="chevron" size={13} />
                    </button>
                  </li>
                ))}
            </ul>
            <strong className="suggestion-price">
              {total(featured, catalog)}{" "}
              <small>
                DT <span>le look complet</span>
              </small>
            </strong>
            <div className="available">
              <span className="status-dot" />
              {planStock === "verified"
                ? "Stock vérifié auprès de la boutique partenaire"
                : planStock === "partial"
                  ? "Stock à confirmer pour certaines pièces"
                  : generated
                    ? "Sélection Glow · disponibilité à vérifier"
                    : "Disponibilité à vérifier"}
            </div>
          </div>
        </div>
        <button
          className={`button soft full ${saved.some((x) => x.id === featured.id) ? "saved-button" : ""}`}
          onClick={() => saveLook(featured)}
        >
          <Icon name="heart" size={16} />
          {saved.some((x) => x.id === featured.id)
            ? "Enregistré dans ma collection"
            : "Garder ce look dans ma collection"}
        </button>
      </section>
    );
  }
  const filteredProducts = listProducts({ category, search, sort }, catalog);
  const favoriteCount = useMemo(() => favorites.length + saved.length, [favorites, saved]);

  if (page === "login" || page === "signup") {
    return (
      <AuthPage
        key={page}
        mode={page}
        onModeChange={go}
        onGuest={() => go("home")}
        onComplete={(profile, created) => {
          setUser({ id: profile.id, name: profile.fullName, email: profile.email });
          setDraftName(profile.fullName);
          applyRemoteProfile(profile);
          go("home");
          notify(
            created
              ? `Bienvenue ${profile.fullName}, ton espace Glow est prêt.`
              : `Heureuses de te revoir, ${profile.fullName} !`,
          );
        }}
        preferences={prefs}
        catalogOnline={catalogOnline}
      />
    );
  }

  return (
    <div className="app-shell">
      {menu && (
        <button
          className="menu-overlay"
          aria-label="Fermer le menu"
          onClick={() => setMenu(false)}
        />
      )}
      <aside className={`sidebar ${menu ? "open" : ""}`}>
        <button
          className="brand"
          onClick={() => go("home")}
          aria-label="Glow et Modest Style, accueil"
        >
          <img
            className="brand-avatar"
            src="/glow-illustration-complete.jpg"
            alt="Illustration complète Glow et Modest"
            width={1024}
            height={1024}
          />
          <span className="brand-text">
            <strong>
              glow<em>&</em>
            </strong>
            <strong>modest</strong>
            <small>STYLE THAT FEELS LIKE YOU</small>
          </span>
        </button>
        <span className="nav-caption">TON UNIVERS</span>
        <nav className="main-nav" aria-label="Navigation principale">
          {nav.map((item) => (
            <button
              key={item.page}
              className={`nav-item ${page === item.page ? "active" : ""}`}
              onClick={() => go(item.page)}
            >
              <Icon name={item.icon} size={19} />
              <span>{item.label}</span>
              {page === item.page && <span className="active-dot" />}
              {item.page === "looks" && saved.length > 0 && (
                <span className="nav-count">{saved.length}</span>
              )}
            </button>
          ))}
        </nav>
        <span className="nav-caption space-caption">RIEN QU’À TOI</span>
        <nav className="main-nav">
          <button
            className={`nav-item ${page === "favorites" ? "active" : ""}`}
            onClick={() => go("favorites")}
          >
            <Icon name="heart" size={19} />
            <span>Mes favoris</span>
            {favoriteCount > 0 && (
              <span className="nav-count">{favoriteCount}</span>
            )}
          </button>
          <button
            className={`nav-item ${page === "profile" ? "active" : ""}`}
            onClick={() => go("profile")}
          >
            <Icon name="user" size={19} />
            <span>Mon profil</span>
          </button>
          {user ? (
            <button className="nav-item" onClick={logout}>
              <Icon name="lock" size={19} />
              <span>Me déconnecter</span>
            </button>
          ) : (
            <>
              <button className="nav-item" onClick={() => go("login")}>
                <Icon name="lock" size={19} />
                <span>Se connecter</span>
              </button>
              <button className="nav-item" onClick={() => go("signup")}>
                <Icon name="plus" size={19} />
                <span>Créer mon espace</span>
              </button>
            </>
          )}
        </nav>
        <div className="sidebar-bottom">
          <div className="manifesto">
            <Icon name="sparkles" size={22} />
            <h3>
              Ta beauté.
              <br />
              Tes règles.
            </h3>
            <p>
              Le plus beau des styles,
              <br />
              c’est celui qui te ressemble.
            </p>
            <span className="manifesto-flower">
              <Icon name="flower" size={85} />
            </span>
          </div>
          <button className="sidebar-profile" onClick={() => go("profile")}>
            <span className="avatar">{initial}</span>
            <span>
              <strong>{name || "Bienvenue"}</strong>
              <small>{user ? user.email : "Exploration libre · sans compte"}</small>
            </span>
            <Icon name="chevron" size={15} />
          </button>
        </div>
      </aside>
      <div className="main-shell">
        <header className="topbar">
          <div className="breadcrumbs">
            <button
              className="mobile-menu icon-button"
              aria-label="Ouvrir le menu"
              onClick={() => setMenu(true)}
            >
              <Icon name="menu" />
            </button>
            <span>Mon espace</span>
            <Icon name="chevron" size={12} />
            <strong>{titles[page]}</strong>
          </div>
          <div className="topbar-actions">
            <label className="global-search">
              <Icon name="search" size={16} />
              <input
                value={search}
                placeholder="Une envie, un produit..."
                aria-label="Rechercher un produit"
                onChange={(e) => {
                  setSearch(e.target.value);
                  setCategory("Tout");
                  if (page !== "catalog") go("catalog");
                }}
              />
              <span>⌕</span>
            </label>
            <span className="topbar-divider" />
            {!user && (
              <button className="button soft topbar-login" onClick={() => go("login")}>
                <Icon name="user" size={15} /> Se connecter
              </button>
            )}
            <button
              className="icon-button top-heart"
              onClick={() => go("favorites")}
              aria-label="Mes favoris"
            >
              <Icon name="heart" size={20} />
              {favoriteCount > 0 && <i />}
            </button>
            <button
              className="avatar small-avatar"
              onClick={() => go("profile")}
              aria-label="Mon profil"
            >
              {initial}
            </button>
          </div>
        </header>
        <main>
          <IntelligentFeatures
            page={page}
            name={name}
            userId={clientId(user)}
            catalog={catalog}
            profile={{
              style,
              colors,
              occasion,
              budget,
              categories: ["Hijabs", "Vêtements", "Skincare", "Makeup"],
            }}
            onApplyProfile={(preferences) => {
              const updated = normalizeProfile({ name, ...preferences });
              setPrefs({
                style: updated.style,
                colors: updated.colors,
                budget: updated.budget,
                occasion: preferences.occasion,
              });
              if (user)
                updateProfile(user.id, {
                  fullName: user.name,
                  email: user.email,
                  stylePreference: updated.style,
                  favoriteColors: updated.colors,
                  budget: updated.budget,
                }).catch(() => notify("Ton profil n’a pas pu être mis à jour."));
            }}
            onViewProduct={setDetail}
          />
          {page === "home" && (
            <>
              <div className="welcome">
                <div>
                  <div className="eyebrow">UN NOUVEAU JOUR, UNE NOUVELLE INSPIRATION</div>
                  <h1>
                    Bonjour{name ? ` ${name}` : ""}, <span>prête à rayonner ?</span>
                    <Icon name="sparkles" size={26} />
                  </h1>
                  <p>Un peu de douceur, beaucoup de toi. Bienvenue dans ton univers.</p>
                </div>
                <span className="welcome-note">
                  <span className="status-dot" /> Ton espace, à ton rythme
                </span>
              </div>
              <section className="hero">
                <img
                  className="hero-photo"
                  src="/glow-editorial.png"
                  alt="Élégance modeste, hijab taupe et blouse crème"
                />
                <div className="hero-shade" />
                <div className="hero-copy">
                  <span className="hero-eyebrow">
                    <span /> BEAUTÉ, MODE & CONFIANCE
                  </span>
                  <h2>
                    Ton style.
                    <br />
                    Ta douceur.
                    <br />
                    <em>Ton glow.</em>
                    <span className="hero-spark">
                      <Icon name="sparkles" size={30} />
                    </span>
                  </h2>
                  <p>
                    Des looks modestes et des rituels beauté
                    <br className="desktop-break" /> pensés pour la femme que tu es.
                  </p>
                  <button
                    className="button primary"
                    onClick={() => {
                      go("looks");
                    }}
                  >
                    <Icon name="sparkles" size={16} /> Je crée mon prochain look{" "}
                    <Icon name="arrow" size={17} />
                  </button>
                  <div className="hero-bottom">
                    <span className="tiny-line" /> Unique. Naturelle. Pleinement toi.
                  </div>
                </div>
                <div className="hero-float">
                  <span className="float-icon">
                    <Icon name="flower" size={23} />
                  </span>
                  <span>
                    <strong>Modest is beautiful.</strong>
                    <small>Et toi aussi, à ta façon.</small>
                  </span>
                </div>
                <span className="hero-edition">THE EVERYDAY GLOW EDIT · 01</span>
              </section>
              <div className="stats-grid">
                <button className="stat-card" onClick={() => go("looks")}>
                  <span className="stat-icon pink">
                    <Icon name="hanger" size={23} />
                  </span>
                  <span>
                    <strong>{String(saved.length).padStart(2, "0")}</strong>
                    <small>Looks dans ma collection</small>
                  </span>
                  <Icon name="chevron" size={16} />
                </button>
                <button className="stat-card" onClick={() => go("favorites")}>
                  <span className="stat-icon lavender">
                    <Icon name="heart" size={23} />
                  </span>
                  <span>
                    <strong>{String(favorites.length).padStart(2, "0")}</strong>
                    <small>Petits coups de cœur</small>
                  </span>
                  <Icon name="chevron" size={16} />
                </button>
                <button className="stat-card" onClick={() => go("skincare")}>
                  <span className="stat-icon sage">
                    <Icon name="drop" size={23} />
                  </span>
                  <span>
                    <strong>
                      {checked.morning.length}
                      <em> / 4</em>
                    </strong>
                    <small>Étapes de ma routine du matin</small>
                  </span>
                  <span className="mini-progress">
                    <svg viewBox="0 0 36 36">
                      <circle cx="18" cy="18" r="15" />
                      <circle
                        cx="18"
                        cy="18"
                        r="15"
                        strokeDasharray={`${(checked.morning.length / 4) * 94.25} 94.25`}
                      />
                    </svg>
                    <Icon name="leaf" size={14} />
                  </span>
                </button>
              </div>
              <SmartDiscover onNavigate={go} />
              <div className="planner-grid">
                {renderPlanner()}
                {renderSuggestion()}
              </div>
              <SectionHeader
                title="À chaque envie, son univers"
                subtitle="Explore, inspire-toi, et trouve ce qui te fait du bien."
                action="Explorer le catalogue"
                onAction={() => {
                  setCategory("Tout");
                  go("catalog");
                }}
              />
              <div className="category-grid">
                {categories.map((item, index) => (
                  <button
                    className={`category-card category-${index}`}
                    key={item.name}
                    onClick={() => {
                      setCategory(item.name);
                      setSearch("");
                      go("catalog");
                    }}
                  >
                    <img src={item.img} alt="" loading="lazy" />
                    <div className="category-shade" />
                    <div className="category-content">
                      <span className="category-icon">
                        <Icon name={item.icon} size={20} />
                      </span>
                      <div>
                        <h3>{item.name === "Vêtements" ? "Modest wear" : item.name}</h3>
                        <p>{item.desc}</p>
                      </div>
                      <Icon name="arrow" size={20} />
                    </div>
                  </button>
                ))}
              </div>
              <SectionHeader
                title="On a pensé à toi"
                subtitle="De jolis essentiels pour compléter ton quotidien."
                action="Tout découvrir"
                onAction={() => {
                  setCategory("Tout");
                  go("catalog");
                }}
                badge="LA SÉLECTION GLOW"
              />
              <div className="product-grid">
                {catalog.slice(0, 4).map((product) => renderProductCard({ product }))}
              </div>
              <div className="quote-strip">
                <Icon name="flower" size={27} />
                <p>« La plus belle façon de briller, c’est de rester soi-même. »</p>
                <span>THE GLOW PHILOSOPHY</span>
              </div>
            </>
          )}
          {page === "looks" && (
            <>
              <PageHeading
                eyebrow="TON STYLE, TA SIGNATURE"
                title="Le studio de tes envies"
                description="Une occasion, une palette, une envie. Composons un look qui ne ressemble qu’à toi."
              />
              <div className="planner-grid">
                {renderPlanner()}
                {renderSuggestion()}
              </div>
              {generated && (
                <section className="result-section" ref={resultRef}>
                  <SectionHeader
                    title={`Les pièces de « ${featured.title} »`}
                    subtitle={`Un total de ${total(featured, catalog)} DT · ${featured.ids.length} pièces du catalogue`}
                  />
                  <div className="product-grid">
                    {featured.ids
                      .map(productById)
                      .filter((product): product is Product => !!product)
                      .map((product) => renderProductCard({ product }))}
                  </div>
                </section>
              )}
              <SectionHeader
                title="Ma collection"
                subtitle={
                  saved.length
                    ? `${saved.length} inspiration${saved.length > 1 ? "s" : ""} à retrouver au fil de tes envies.`
                    : "Un petit écrin pour tes plus belles inspirations."
                }
              />
              {saved.length ? (
                <div className="looks-grid">{saved.map((look) => renderLookCard({ look }))}</div>
              ) : (
                <EmptyState
                  icon="hanger"
                  title="Ta collection commence ici"
                  text="Garde les looks que tu aimes en touchant le cœur de ta suggestion."
                />
              )}
              <SectionHeader
                title="D’autres façons de rayonner"
                subtitle="Alternatives classées selon ton style, tes couleurs et ton occasion."
                badge="RECOMMANDATIONS POUR TOI"
              />
              <div className="looks-grid">
                {rankedLooks()
                  .filter((look) => total(look, catalog) <= budget)
                  .map((look, index) => renderLookCard({ look, rank: index + 1 }))}
              </div>
              {!rankedLooks().some((look) => total(look, catalog) <= budget) && (
                <EmptyState
                  icon="search"
                  title="Un peu plus de budget ?"
                  text={`Aucun look complet ne correspond à ce budget. Le premier est à ${Math.min(...looks.map((look) => total(look, catalog)))} DT.`}
                />
              )}
            </>
          )}
          {page === "catalog" && (
            <>
              <PageHeading
                eyebrow="LES JOLIS ESSENTIELS"
                title="Un catalogue, mille envies"
                description="Des matières douces, des soins choisis et des détails qui changent tout."
              />
              <div className="catalog-banner">
                <Icon name="flower" size={30} />
                <div>
                  <h3>Choisis avec le cœur. Compose à ta façon.</h3>
                  <p>
                    {catalog.length} essentiels mode & beauté · Prix en dinars tunisiens, stock
                    vérifié en direct auprès de notre boutique partenaire.
                  </p>
                </div>
                <span className="small-pill">SÉLECTION GLOW</span>
              </div>
              <div className="catalog-toolbar">
                <label className="catalog-search">
                  <Icon name="search" size={18} />
                  <input
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Rechercher un hijab, un soin, une couleur..."
                    aria-label="Rechercher dans le catalogue"
                  />
                  {search && (
                    <button aria-label="Effacer la recherche" onClick={() => setSearch("")}>
                      <Icon name="close" size={16} />
                    </button>
                  )}
                </label>
                <select
                  aria-label="Trier les produits"
                  value={sort}
                  onChange={(e) => setSort(e.target.value)}
                >
                  <option value="recommended">Notre sélection</option>
                  <option value="asc">Prix croissant</option>
                  <option value="desc">Prix décroissant</option>
                </select>
              </div>
              <div className="filters">
                {["Tout", ...categories.map((item) => item.name), "Accessoires"].map((item) => (
                  <button
                    key={item}
                    className={category === item ? "active" : ""}
                    onClick={() => setCategory(item)}
                  >
                    {item}
                  </button>
                ))}
                <span>{filteredProducts.length} produits</span>
              </div>
              {filteredProducts.length ? (
                <div className="product-grid">
                  {filteredProducts.map((product) => renderProductCard({ product }))}
                </div>
              ) : (
                <EmptyState
                  icon="search"
                  title="Aucun petit trésor pour l’instant"
                  text="Essaie un autre mot-clé ou une autre catégorie."
                  action="Réinitialiser les filtres"
                  onAction={() => {
                    setSearch("");
                    setCategory("Tout");
                  }}
                />
              )}
            </>
          )}
          {page === "skincare" && (
            <>
              <PageHeading
                eyebrow="UN RENDEZ-VOUS AVEC TOI"
                title="La douceur d’un rituel"
                description="Prends quelques minutes pour toi. Ta peau et ton esprit te diront merci."
              />
              <div className="routine-layout">
                <section className="panel routine-panel">
                  <div className="routine-head">
                    <span className="stat-icon sage">
                      <Icon name={period === "morning" ? "sun" : "moon"} size={27} />
                    </span>
                    <div>
                      <h2>Mon rituel du {period === "morning" ? "matin" : "soir"}</h2>
                      <p>Quatre petites étapes, un grand moment pour toi.</p>
                    </div>
                  </div>
                  <div className="segmented">
                    {(["morning", "evening"] as const).map((item) => (
                      <button
                        key={item}
                        className={period === item ? "active" : ""}
                        onClick={() => setPeriod(item)}
                      >
                        <Icon name={item === "morning" ? "sun" : "moon"} size={16} />
                        {item === "morning" ? "Bonjour, douceur" : "Bonsoir, sérénité"}
                      </button>
                    ))}
                  </div>
                  <div className="routine-progress-label">
                    <span>Ton moment de bien-être</span>
                    <strong>{checked[period].length} / 4 étapes</strong>
                  </div>
                  <div className="routine-progress">
                    <span style={{ width: `${(checked[period].length / 4) * 100}%` }} />
                  </div>
                  <div className="routine-steps">
                    {planRoutine(period).map(({ title, description: desc, icon }, index) => (
                      <button
                        className={`routine-step ${checked[period].includes(index) ? "complete" : ""}`}
                        key={title}
                        onClick={() =>
                          setChecked({
                            ...checked,
                            [period]: checked[period].includes(index)
                              ? checked[period].filter((x) => x !== index)
                              : [...checked[period], index],
                          })
                        }
                      >
                        <span className="step-number">0{index + 1}</span>
                        <span className="step-icon">
                          <Icon name={icon} size={22} />
                        </span>
                        <span>
                          <strong>{title}</strong>
                          <small>{desc}</small>
                        </span>
                        <span className="step-check">
                          {checked[period].includes(index) && <Icon name="check" size={15} />}
                        </span>
                      </button>
                    ))}
                  </div>
                  {checked[period].length === 4 && (
                    <p className="completion-message">
                      <Icon name="check" size={16} /> Ton rituel est terminé. Savoure ce moment !
                    </p>
                  )}
                </section>
                <aside className="routine-editorial">
                  <img src={images.skincare} alt="Des soins pour un rituel tout en douceur" />
                  <div>
                    <span className="eyebrow">SLOW DOWN & GLOW</span>
                    <h2>
                      Prendre soin de soi
                      <br />
                      n’est pas un luxe.
                    </h2>
                    <p>
                      C’est une jolie façon de se dire :<br />
                      je compte, moi aussi.
                    </p>
                  </div>
                </aside>
              </div>
              <div className="info-note">
                <Icon name="info" size={18} />
                <p>
                  Ces suggestions cosmétiques ne remplacent pas un avis professionnel. Adapte les
                  produits à ta peau et introduis-les progressivement.
                </p>
              </div>
              <SectionHeader
                title="Les alliés de ton rituel"
                subtitle="Une sélection de soins à découvrir en douceur."
              />
              <div className="product-grid">
                {catalog
                  .filter(
                    (product) =>
                      product.category === "Skincare" || selectedRoutine.includes(product.id),
                  )
                  .map((product) => renderProductCard({ product }))}
              </div>
              <OpenBeautyShowcase
                terms="serum hydratant"
                title="Inspirations de la communauté"
                subtitle="Des soins référencés sur Open Beauty Facts, pour comparer les compositions."
                fallback={images.serum}
                onAnalyze={() => go("scanner")}
              />
            </>
          )}
          {page === "makeup" && (
            <>
              <PageHeading
                eyebrow="A LITTLE MAKEUP, A LOT OF YOU"
                title="Ton éclat, simplement"
                description="Un teint frais, une touche de rose. Juste ce qu’il faut pour te sentir toi."
              />
              <div className="makeup-editorial">
                <img src={images.makeup} alt="Une palette de maquillage naturel" />
                <div>
                  <span className="eyebrow">THE SOFT GLOW EDIT</span>
                  <h2>
                    Moins de filtres.
                    <br />
                    <em>Plus de toi.</em>
                  </h2>
                  <p>
                    Découvre tes essentiels pour un maquillage
                    <br />
                    lumineux, naturel et tout en douceur.
                  </p>
                  <span className="tags">
                    <span>Soft glam</span>
                    <span>Naturel</span>
                    <span>Everyday beauty</span>
                  </span>
                </div>
              </div>
              <div className="filters">
                {["Tout", "Teint", "Yeux", "Lèvres"].map((item) => (
                  <button
                    key={item}
                    className={makeupFilter === item ? "active" : ""}
                    onClick={() => setMakeupFilter(item)}
                  >
                    {item}
                  </button>
                ))}
              </div>
              <div className="product-grid">
                {catalog
                  .filter(
                    (product) =>
                      product.category === "Makeup" &&
                      (makeupFilter === "Tout" || makeupZone(product.name) === makeupFilter),
                  )
                  .map((product) => renderProductCard({ product }))}
              </div>
              <div className="info-note">
                <Icon name="flower" size={21} />
                <p>
                  Le plus joli des makeups ? Celui dans lequel tu te sens bien. Teste toujours un
                  nouveau produit sur une petite zone avant de l’adopter.
                </p>
              </div>
              <OpenBeautyShowcase
                terms="lipstick"
                title="Repérés sur Open Beauty Facts"
                subtitle="Des produits makeup de la base ouverte, avec leurs photos et leur composition."
                fallback={images.makeup}
                onAnalyze={() => go("scanner")}
              />
            </>
          )}
          {page === "favorites" && (
            <>
              <PageHeading
                eyebrow="TES PETITS COUPS DE CŒUR"
                title="Des envies à garder tout près"
                description="Les looks et les essentiels que tu aimes, réunis dans ton petit écrin personnel."
              />
              <SectionHeader
                title="Mes looks préférés"
                subtitle="Retrouve tes inspirations et partage ton avis avec une note."
              />
              {saved.length ? (
                <div className="looks-grid">{saved.map((look) => renderLookCard({ look }))}</div>
              ) : (
                <EmptyState
                  icon="heart"
                  title="Un écrin prêt à se remplir"
                  text="Un look te plaît ? Ajoute-le à ta collection pour le retrouver ici."
                  action="Trouver mon inspiration"
                  onAction={() => go("looks")}
                />
              )}
              <SectionHeader
                title={`Mes essentiels favoris (${favorites.length})`}
                subtitle="Ces petits détails qui font toute la différence."
              />
              {favorites.length ? (
                <div className="product-grid">
                  {catalog
                    .filter((product) => favorites.includes(product.id))
                    .map((product) => renderProductCard({ product }))}
                </div>
              ) : (
                <EmptyState
                  icon="bag"
                  title="Ton prochain coup de cœur t’attend"
                  text="Touche le cœur d’un produit pour l’ajouter à tes favoris."
                  action="Explorer le catalogue"
                  onAction={() => go("catalog")}
                />
              )}
            </>
          )}
          {page === "profile" && (
            <>
              <PageHeading
                eyebrow="ENCHANTÉES DE TE CONNAÎTRE"
                title="Tout commence par toi"
                description="Dis-nous ce que tu aimes. On s’occupe de trouver l’inspiration qui te ressemble."
              />
              <div className="profile-layout">
                <section className="profile-summary">
                  <div className="profile-avatar">{initial}</div>
                  <h2>{name || "Ton profil Glow"}</h2>
                  <p>
                    {style} · {colors}
                  </p>
                  <span className="small-pill">{user ? "MON PROFIL GLOW" : "SANS COMPTE"}</span>
                  <div className="profile-numbers">
                    <span>
                      <strong>{saved.length}</strong>looks aimés
                    </span>
                    <span>
                      <strong>{favorites.length}</strong>coups de cœur
                    </span>
                  </div>
                  <Icon name="flower" size={72} />
                  <p className="profile-quote">
                    Unique, jusque dans
                    <br />
                    les moindres détails.
                  </p>
                </section>
                <form
                  className="panel profile-form"
                  onSubmit={(e) => {
                    e.preventDefault();
                    void saveProfile();
                  }}
                >
                  <h3>Ce qui te ressemble</h3>
                  <p>Ces préférences orientent le classement de tes recommandations.</p>
                  <label>
                    Ton prénom
                    <input
                      value={draftName}
                      onChange={(e) => setDraftName(e.target.value)}
                      maxLength={30}
                      required={!!user}
                      placeholder={user ? undefined : "Crée ton espace pour personnaliser"}
                      disabled={!user}
                    />
                  </label>
                  <label>
                    Ton style de cœur
                    <select value={style} onChange={(e) => setStyle(e.target.value)}>
                      {styles.map((item) => (
                        <option key={item}>{item}</option>
                      ))}
                    </select>
                  </label>
                  <fieldset>
                    <legend>Ta palette préférée</legend>
                    <div className="palette-options">
                      {[
                        { label: "Neutres", colors: ["#e2d6c5", "#b9a58f", "#8b7970"] },
                        { label: "Pastels", colors: ["#ddb7bf", "#c5b7d7", "#b8cdd4"] },
                        { label: "Terre", colors: ["#b27559", "#898b6b", "#bc9d6c"] },
                        { label: "Contrastes", colors: ["#353234", "#f4eee8", "#7b3446"] },
                      ].map((palette) => (
                        <button
                          type="button"
                          key={palette.label}
                          className={colors === palette.label ? "selected" : ""}
                          onClick={() => setColors(palette.label)}
                        >
                          <span>
                            {palette.colors.map((color) => (
                              <i key={color} style={{ background: color }} />
                            ))}
                          </span>
                          {palette.label}
                          {colors === palette.label && <Icon name="check" size={12} />}
                        </button>
                      ))}
                    </div>
                  </fieldset>
                  <label>
                    Ton budget habituel <strong>{budget} DT</strong>
                    <input
                      type="range"
                      min="30"
                      max="400"
                      step="5"
                      value={budget}
                      onChange={(e) => setBudget(Number(e.target.value))}
                    />
                  </label>
                  <button className="button primary" type="submit" disabled={savingProfile}>
                    <Icon name="check" size={16} />{" "}
                    {savingProfile ? "Enregistrement…" : "Enregistrer mes préférences"}
                  </button>
                  <div className="info-note">
                    <Icon name="shield" size={16} />
                    <p>
                      {user
                        ? "Tes préférences sont enregistrées dans ton profil Glow et orientent tes recommandations, ton planner de looks et ton assistant."
                        : "Sans compte, tes préférences restent sur cet appareil. Crée ton espace pour les retrouver et générer des looks personnalisés."}
                    </p>
                  </div>
                  {!user && (
                    <button type="button" className="button soft" onClick={() => go("signup")}>
                      <Icon name="plus" size={15} /> Créer mon espace
                    </button>
                  )}
                </form>
              </div>
            </>
          )}
        </main>
      </div>
      {toast && (
        <div className="toast" role="status">
          <span>
            <Icon name="check" size={17} />
          </span>
          {toast}
          <button aria-label="Fermer la notification" onClick={() => setToast("")}>
            <Icon name="close" size={15} />
          </button>
        </div>
      )}
      {page !== "assistant" && (
        <GlowButton
          variant="primary"
          className="glow-assistant-shortcut"
          onClick={() => go("assistant")}
          aria-label="Parler à Glow AI Assistant"
        >
          <Icon name="sparkles" size={20} />
          Parler à Glow
        </GlowButton>
      )}
      {detail && (
        <div className="modal-overlay" onClick={() => setDetail(null)}>
          <section
            className="product-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="product-modal-title"
            onClick={(e) => e.stopPropagation()}
            onKeyDown={(e) => {
              if (e.key === "Escape") setDetail(null);
            }}
          >
            <button
              autoFocus
              className="modal-close icon-button"
              onClick={() => setDetail(null)}
              aria-label="Fermer la fiche produit"
            >
              <Icon name="close" />
            </button>
            <ProductImage className="modal-image" product={detail} />
            <div className="modal-info">
              <span className="eyebrow">{detail.category}</span>
              <h2 id="product-modal-title">{detail.name}</h2>
              <p>{detail.desc}</p>
              <strong className="modal-price">
                {detail.price} <small>DT</small>
              </strong>
              <div className="info-note">
                <Icon name="info" size={17} />
                <p>
                  {detail.brand ? `${detail.brand} · ` : ""}Disponibilité vérifiée en direct auprès
                  de notre boutique partenaire.
                </p>
              </div>
              <button className="button primary full" onClick={() => toggleFavorite(detail.id)}>
                <Icon name="heart" size={17} />
                {favorites.includes(detail.id) ? "Retirer des favoris" : "Garder dans mes favoris"}
              </button>
              <button
                className="button soft full"
                onClick={() => verifyStock(detail)}
                disabled={stockLoading.includes(detail.id)}
              >
                <Icon name="bag" size={17} />
                {stockLoading.includes(detail.id)
                  ? "Vérification en cours…"
                  : stock[detail.id] || "Vérifier le stock partenaire"}
              </button>
              {["Skincare", "Makeup"].includes(detail.category) && (
                <button
                  className="button outline full"
                  onClick={() => {
                    setSelectedRoutine((previous) =>
                      previous.includes(detail.id) ? previous : [...previous, detail.id],
                    );
                    notify("Produit ajouté aux essentiels de ta routine.");
                    setDetail(null);
                    go("skincare");
                  }}
                >
                  <Icon name="plus" size={16} />
                  Ajouter à ma routine
                </button>
              )}
              {renderRating({ id: `product-${detail.id}` })}
            </div>
          </section>
        </div>
      )}
    </div>
  );
}

function SectionHeader({
  title,
  subtitle,
  action,
  onAction,
  badge,
}: {
  title: string;
  subtitle: string;
  action?: string;
  onAction?: () => void;
  badge?: string;
}) {
  return (
    <div className="section-heading">
      <div>
        <div className="section-title-row">
          <h2>{title}</h2>
          {badge && <span className="section-badge">{badge}</span>}
        </div>
        <p>{subtitle}</p>
      </div>
      {action && (
        <button className="text-link" onClick={onAction}>
          {action}
          <Icon name="arrow" size={15} />
        </button>
      )}
    </div>
  );
}
function PageHeading({
  eyebrow,
  title,
  description,
}: {
  eyebrow: string;
  title: string;
  description: string;
}) {
  return (
    <div className="page-heading">
      <span className="eyebrow">{eyebrow}</span>
      <h1>{title}</h1>
      <p>{description}</p>
    </div>
  );
}
function EmptyState({
  icon,
  title,
  text,
  action,
  onAction,
}: {
  icon: string;
  title: string;
  text: string;
  action?: string;
  onAction?: () => void;
}) {
  return (
    <div className="empty-state">
      <span>
        <Icon name={icon} size={26} />
      </span>
      <h3>{title}</h3>
      <p>{text}</p>
      {action && (
        <button className="button soft" onClick={onAction}>
          {action}
          <Icon name="arrow" size={15} />
        </button>
      )}
    </div>
  );
}
