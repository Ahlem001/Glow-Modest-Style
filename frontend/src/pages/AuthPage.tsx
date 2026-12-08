import { useState, type FormEvent } from "react";
import Icon from "../Icon";
import { normalizeProfile } from "../services/profileService";
import { createProfile, findProfileByEmail, type RemoteProfile } from "../api/profile";
import "./AuthPage.css";

type Props = {
  mode: "login" | "signup";
  onModeChange: (mode: "login" | "signup") => void;
  onComplete: (profile: RemoteProfile, created: boolean) => void;
  onGuest: () => void;
  preferences: { style: string; colors: string; budget: number };
  catalogOnline: boolean | null;
};
const styles = ["Minimaliste chic", "Soft & féminin", "Élégant", "Casual confortable"];

/**
 * Connexion / inscription reliées au Profile Service.
 * Le Profile Service ne gère pas de mot de passe : l'espace est identifié par l'adresse e-mail.
 */
export default function AuthPage({ mode, onModeChange, onComplete, onGuest, preferences }: Props) {
  const signup = mode === "signup";
  const [firstName, setFirstName] = useState("");
  const [email, setEmail] = useState("");
  const [style, setStyle] = useState(preferences.style);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    if (signup && !firstName.trim()) {
      setError("Ajoute ton prénom pour personnaliser ton espace.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      if (signup) {
        const profile = normalizeProfile({ name: firstName, style, colors: preferences.colors, budget: preferences.budget });
        const created = await createProfile({
          fullName: profile.name,
          email: email.trim(),
          stylePreference: profile.style,
          favoriteColors: profile.colors,
          budget: profile.budget,
        });
        onComplete(created, true);
      } else {
        const profile = await findProfileByEmail(email);
        if (!profile) {
          setError("Aucun espace n’est associé à cette adresse. Crée le tien en quelques secondes.");
          return;
        }
        onComplete(profile, false);
      }
    } catch (failure) {
      const status = (failure as { status?: number }).status;
      setError(
        status === 409
          ? "Un espace existe déjà avec cette adresse. Connecte-toi pour le retrouver."
          : status === 400
            ? "Vérifie les informations saisies (adresse e-mail valide, prénom de 120 caractères maximum)."
            : "Le service de profils est momentanément indisponible. Réessaie dans un instant.",
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <header className="auth-topbar">
        <button className="auth-wordmark" onClick={onGuest} aria-label="Glow et Modest, accueil">
          glow<span>&</span>modest<small>STYLE THAT FEELS LIKE YOU</small>
        </button>
        <button className="auth-back" onClick={onGuest}>
          <Icon name="arrow" size={16} /> Retour à l’inspiration
        </button>
      </header>
      <div className="auth-layout">
        <aside className="auth-story">
          <span className="auth-story-tag">
            <Icon name="sparkles" size={15} /> UN UNIVERS QUI TE RESSEMBLE
          </span>
          <div className="auth-art">
            <img
              src="/glow-illustration-complete.jpg"
              alt="Illustration aquarelle complète : femme en hijab, maquillage et sérum"
              width={1024}
              height={1024}
            />
          </div>
          <div className="auth-story-copy">
            <h2>
              Ta beauté. Tes envies.
              <br />
              <em>Ton petit monde à toi.</em>
            </h2>
            <p>
              Des looks modestes, des rituels doux et une touche
              <br className="desktop-break" /> de glow pour chaque jour.
            </p>
          </div>
          <div className="auth-story-features">
            <span>
              <Icon name="hanger" size={17} /> Looks personnalisés
            </span>
            <span>
              <Icon name="drop" size={17} /> Rituels beauté
            </span>
            <span>
              <Icon name="heart" size={17} /> Coups de cœur
            </span>
          </div>
        </aside>
        <section className="auth-form-side">
          <div className="auth-form-wrap">
            <span className="auth-demo-badge">
              <span className="status-dot" /> {signup ? "NOUVEL ESPACE" : "MON ESPACE GLOW"}
            </span>
            <div className="auth-tabs" aria-label="Choisir un écran">
              <button
                className={!signup ? "active" : ""}
                onClick={() => onModeChange("login")}
                aria-current={!signup ? "page" : undefined}
              >
                Connexion
              </button>
              <button
                className={signup ? "active" : ""}
                onClick={() => onModeChange("signup")}
                aria-current={signup ? "page" : undefined}
              >
                Inscription
              </button>
            </div>
            <div className="auth-intro">
              <span className="eyebrow">
                {signup ? "UNE JOLIE HISTOIRE COMMENCE" : "HEUREUSES DE TE RETROUVER"}
              </span>
              <h1>{signup ? "Bienvenue dans ton univers." : "Un plaisir de te revoir."}</h1>
              <p>
                {signup
                  ? "Quelques petits détails, et place à tes envies."
                  : "Retrouve ton inspiration et tes petits rituels préférés."}
              </p>
            </div>
            <form className="auth-form" onSubmit={submit}>
              {signup && (
                <label htmlFor="auth-name">
                  Ton prénom
                  <span className="auth-input">
                    <Icon name="user" size={18} />
                    <input
                      id="auth-name"
                      autoComplete="given-name"
                      value={firstName}
                      onChange={(e) => setFirstName(e.target.value)}
                      placeholder="Comment t’appelles-tu ?"
                      required
                      maxLength={30}
                    />
                  </span>
                </label>
              )}
              <label htmlFor="auth-email">
                Adresse e-mail
                <span className="auth-input">
                  <Icon name="mail" size={18} />
                  <input
                    id="auth-email"
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      setError("");
                    }}
                    placeholder="toi@exemple.com"
                    required
                  />
                </span>
              </label>
              {signup && (
                <>
                  <label htmlFor="auth-style">
                    Ton style de cœur
                    <span className="auth-input">
                      <Icon name="hanger" size={18} />
                      <select
                        id="auth-style"
                        value={style}
                        onChange={(e) => setStyle(e.target.value)}
                      >
                        {styles.map((item) => (
                          <option key={item}>{item}</option>
                        ))}
                      </select>
                    </span>
                    <small>Tu pourras l’ajuster à tout moment depuis ton profil.</small>
                  </label>
                  <label className="auth-consent">
                    <input type="checkbox" required />
                    <span>
                      J’accepte que mon prénom, mon e-mail et mes préférences de style soient
                      enregistrés dans mon profil Glow.
                    </span>
                  </label>
                </>
              )}
              {error && (
                <p className="auth-error" id="auth-error" role="alert">
                  <Icon name="info" size={15} />
                  {error}
                </p>
              )}
              <button className="button primary auth-submit" type="submit" disabled={busy}>
                {busy ? "Un instant…" : signup ? "Créer mon espace" : "Me connecter"}
                <Icon name="arrow" size={18} />
              </button>
            </form>
            <div className="auth-divider">
              <span /> ou découvre simplement <span />
            </div>
            <button className="button auth-guest" onClick={onGuest}>
              <Icon name="flower" size={18} /> Explorer sans compte
            </button>
            <p className="auth-switch">
              {signup ? "Déjà une envie de revenir ?" : "Pas encore dans la communauté ?"}{" "}
              <button onClick={() => onModeChange(signup ? "login" : "signup")}>
                {signup ? "Se connecter" : "Créer mon espace"}
              </button>
            </p>
            <div className="auth-privacy">
              <Icon name="shield" size={18} />
              <p>
                <strong>Ton espace, en toute simplicité.</strong> Glow enregistre uniquement ton
                prénom, ton e-mail et tes préférences de style. Aucun mot de passe n’est demandé :
                ton espace est retrouvé grâce à ton adresse e-mail.
              </p>
            </div>
          </div>
        </section>
      </div>
      <div className="auth-footer">
        <span>GLOW & MODEST STYLE</span>
        <p>Un peu de douceur, beaucoup de toi.</p>
        <span>MODE MODESTE · BEAUTÉ · CONFIANCE</span>
      </div>
    </div>
  );
}
