import React, { useEffect, useMemo, useState } from 'react';
import {
  ActivityIndicator, Alert, Image, KeyboardAvoidingView, Platform, Pressable,
  SafeAreaView, ScrollView, StatusBar, StyleSheet, Text, TextInput, View,
} from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import * as SecureStore from 'expo-secure-store';
import {
  API_BASE_URL, ApiError, addFavorite, askAssistant, checkPartnerStock,
  generatePlan, getCatalog, getChallenges, getChallengeCoupons, getFavorites, joinChallenge,
  login, registerClient, removeFavorite, scanBeauty,
  type AssistantReply, type AuthUser, type BeautyResult, type Challenge,
  type Product, type PlanResult, type ChallengeCoupons,
} from './src/api';
import { theme } from './src/theme';

type Tab = 'home' | 'shop' | 'planner' | 'scanner' | 'more';
type ExtraPage = 'favorites' | 'challenges' | 'assistant' | 'profile' | null;
type Session = { token: string; user: AuthUser };

function errorMessage(error: unknown) {
  if (error instanceof ApiError) {
    if (error.status === 401) return 'Session ou identifiants invalides. Reconnecte-toi.';
    if (error.status === 403) return 'Ton compte ne possède pas le droit d’effectuer cette action.';
    if (error.status === 404) return 'Ressource introuvable. Vérifie que le service concerné est démarré.';
    return error.message;
  }
  return error instanceof Error ? error.message : 'Une erreur inattendue est survenue.';
}

function PrimaryButton({ title, onPress, disabled, outline = false }: {
  title: string; onPress: () => void; disabled?: boolean; outline?: boolean;
}) {
  return (
    <Pressable onPress={onPress} disabled={disabled} style={[styles.button, outline && styles.buttonOutline, disabled && styles.disabled]}>
      <Text style={[styles.buttonText, outline && styles.buttonOutlineText]}>{title}</Text>
    </Pressable>
  );
}

function Field({ label, value, onChangeText, placeholder, secureTextEntry, keyboardType, multiline }: {
  label: string; value: string; onChangeText: (value: string) => void; placeholder?: string;
  secureTextEntry?: boolean; keyboardType?: 'default' | 'email-address' | 'numeric'; multiline?: boolean;
}) {
  return (
    <View style={styles.fieldWrap}>
      <Text style={styles.fieldLabel}>{label}</Text>
      <TextInput
        value={value} onChangeText={onChangeText} placeholder={placeholder}
        placeholderTextColor={theme.muted} secureTextEntry={secureTextEntry}
        keyboardType={keyboardType ?? 'default'} autoCapitalize={keyboardType === 'email-address' ? 'none' : 'sentences'}
        multiline={multiline} style={[styles.input, multiline && styles.textArea]}
      />
    </View>
  );
}

function SectionTitle({ eyebrow, title, subtitle }: { eyebrow?: string; title: string; subtitle?: string }) {
  return (
    <View style={styles.sectionTitle}>
      {eyebrow ? <Text style={styles.eyebrow}>{eyebrow.toUpperCase()}</Text> : null}
      <Text style={styles.sectionHeading}>{title}</Text>
      {subtitle ? <Text style={styles.subtitle}>{subtitle}</Text> : null}
    </View>
  );
}

function Notice({ message, success = false }: { message: string; success?: boolean }) {
  return <View style={[styles.notice, success ? styles.noticeSuccess : styles.noticeError]}><Text style={styles.noticeText}>{message}</Text></View>;
}

function AuthScreen({ onAuthenticated }: { onAuthenticated: (session: Session) => Promise<void> }) {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [stylePreference, setStylePreference] = useState('Modeste chic');
  const [favoriteColors, setFavoriteColors] = useState('Beige, noir, olive');
  const [budget, setBudget] = useState('200');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const submit = async () => {
    setError('');
    if (!email.trim() || !password) { setError('Saisis ton e-mail et ton mot de passe.'); return; }
    if (mode === 'register' && (!fullName.trim() || password.length < 8 || Number(budget) < 0 || !Number.isFinite(Number(budget)))) {
      setError('Vérifie le nom, le budget et le mot de passe (8 caractères minimum).'); return;
    }
    setBusy(true);
    try {
      const result = mode === 'login'
        ? await login(email, password)
        : await registerClient({ fullName, email, password, stylePreference, favoriteColors, budget: Number(budget) });
      await onAuthenticated({ token: result.token, user: result.user });
    } catch (e) { setError(errorMessage(e)); }
    finally { setBusy(false); }
  };

  return (
    <SafeAreaView style={styles.authPage}>
      <StatusBar barStyle="dark-content" backgroundColor={theme.background}/>
      <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={styles.authInner}>
        <View style={styles.brandMark}><Text style={styles.brandMarkText}>G</Text></View>
        <Text style={styles.brandName}>GLOW <Text style={styles.brandAmpersand}>&</Text> MODEST STYLE</Text>
        <Text style={styles.brandTagline}>Ta beauté, ton style, ton équilibre.</Text>
        <View style={styles.authCard}>
          <Text style={styles.eyebrow}>{mode === 'login' ? 'BON RETOUR' : 'BIENVENUE'}</Text>
          <Text style={styles.authTitle}>{mode === 'login' ? 'Se connecter' : 'Créer un compte'}</Text>
          <Text style={styles.subtitle}>{mode === 'login' ? 'Retrouve tes produits et tes routines.' : 'Crée ton profil pour personnaliser ton expérience.'}</Text>
          <ScrollView keyboardShouldPersistTaps="handled" style={styles.authFields}>
            {mode === 'register' ? <>
              <Field label="Nom complet" value={fullName} onChangeText={setFullName} placeholder="Ton nom"/>
              <Field label="Style préféré" value={stylePreference} onChangeText={setStylePreference} placeholder="Modeste chic"/>
              <Field label="Couleurs préférées" value={favoriteColors} onChangeText={setFavoriteColors}/>
              <Field label="Budget (DT)" value={budget} onChangeText={setBudget} keyboardType="numeric"/>
            </> : null}
            <Field label="Adresse e-mail" value={email} onChangeText={setEmail} placeholder="nom@exemple.com" keyboardType="email-address"/>
            <Field label="Mot de passe" value={password} onChangeText={setPassword} secureTextEntry placeholder="8 caractères minimum"/>
          </ScrollView>
          {error ? <Notice message={error}/> : null}
          <PrimaryButton title={busy ? 'Connexion…' : mode === 'login' ? 'Se connecter' : 'Créer mon compte'} onPress={submit} disabled={busy}/>
          <Pressable onPress={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); }} style={styles.switchMode}>
            <Text style={styles.switchModeText}>{mode === 'login' ? 'Pas encore de compte ? Créer un compte' : 'Déjà inscrite ? Se connecter'}</Text>
          </Pressable>
        </View>
        <Text style={styles.authFooter}>Application mobile connectée à tes services Glow & Modest Style.</Text>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

function ProductCard({ product, favorite, onFavorite, onStock }: {
  product: Product; favorite: boolean; onFavorite: () => void; onStock: () => void;
}) {
  const rawImage = product.imageUrl;
  const imageUri = rawImage && !/\.svg(?:$|\?)/i.test(rawImage)
    ? (/^https?:\/\//i.test(rawImage) ? rawImage : `${API_BASE_URL}/${rawImage.replace(/^\/+/, '')}`) : null;
  return (
    <View style={styles.productCard}>
      <View style={styles.productImageWrap}>
        {imageUri ? <Image source={{ uri: imageUri }} style={styles.productImage} resizeMode="cover"/> :
          <View style={styles.productImageFallback}><Text style={styles.productFallbackLetter}>{(product.category || 'G').slice(0, 1).toUpperCase()}</Text><Text style={styles.productFallbackText}>GLOW EDIT</Text></View>}
        <Pressable style={styles.favoriteIcon} onPress={onFavorite}><Text style={styles.favoriteIconText}>{favorite ? '♥' : '♡'}</Text></Pressable>
      </View>
      <View style={styles.productInfo}>
        <Text style={styles.productBrand}>{product.brand || product.category || 'GLOW COLLECTION'}</Text>
        <Text style={styles.productName} numberOfLines={2}>{product.name}</Text>
        <Text style={styles.productPrice}>{Number(product.price).toFixed(2)} {product.currency || 'DT'}</Text>
        <Pressable onPress={onStock} style={styles.stockLink}><Text style={styles.stockLinkText}>Vérifier le stock partenaire ↗</Text></Pressable>
      </View>
    </View>
  );
}

function AppShell({ session, onLogout }: { session: Session; onLogout: () => Promise<void> }) {
  const [tab, setTab] = useState<Tab>('home');
  const [extraPage, setExtraPage] = useState<ExtraPage>(null);
  const [products, setProducts] = useState<Product[]>([]);
  const [favorites, setFavorites] = useState<number[]>([]);
  const [challenges, setChallenges] = useState<Challenge[]>([]);
  const [challengeCoupons, setChallengeCoupons] = useState<ChallengeCoupons | null>(null);
  const [catalogBusy, setCatalogBusy] = useState(false);
  const [catalogError, setCatalogError] = useState('');
  const [category, setCategory] = useState('TOUS');
  const [search, setSearch] = useState('');
  const [planBudget, setPlanBudget] = useState('200');
  const [planOccasion, setPlanOccasion] = useState('UNIVERSITY');
  const [planCategory, setPlanCategory] = useState('SKINCARE');
  const [plan, setPlan] = useState<PlanResult | null>(null);
  const [planBusy, setPlanBusy] = useState(false);
  const [barcode, setBarcode] = useState('');
  const [skinType, setSkinType] = useState('sensitive');
  const [cameraOpen, setCameraOpen] = useState(false);
  const [scanBusy, setScanBusy] = useState(false);
  const [beauty, setBeauty] = useState<BeautyResult | null>(null);
  const [assistantText, setAssistantText] = useState('');
  const [assistantReply, setAssistantReply] = useState<AssistantReply | null>(null);
  const [assistantBusy, setAssistantBusy] = useState(false);
  const [extraError, setExtraError] = useState('');
  const [cameraPermission, requestCameraPermission] = useCameraPermissions();

  const loadCatalog = async () => {
    setCatalogBusy(true); setCatalogError('');
    try { setProducts(await getCatalog(session.token)); }
    catch (e) { setCatalogError(errorMessage(e)); }
    finally { setCatalogBusy(false); }
  };
  const loadFavorites = async () => {
    try { setFavorites(await getFavorites(session.user.id, session.token)); }
    catch (e) { setExtraError(errorMessage(e)); }
  };
  const loadChallenges = async () => {
    try { setChallenges(await getChallenges(session.user.id, session.token)); setExtraError(''); }
    catch (e) { setExtraError(errorMessage(e)); }
    try { setChallengeCoupons(await getChallengeCoupons(session.user.id, session.token)); }
    catch { setChallengeCoupons(null); }
  };

  useEffect(() => { void loadCatalog(); void loadFavorites(); }, []);
  useEffect(() => { if (tab === 'shop' || extraPage === 'favorites') void loadCatalog(); }, [tab, extraPage]);
  useEffect(() => { if (extraPage === 'favorites') void loadFavorites(); if (extraPage === 'challenges') void loadChallenges(); }, [extraPage]);

  const displayedProducts = useMemo(() => products.filter((product) => {
    const matchesSearch = `${product.name} ${product.brand ?? ''} ${product.category}`.toLowerCase().includes(search.toLowerCase());
    const matchesCategory = category === 'TOUS' || product.category?.toUpperCase() === category;
    const matchesFavorite = extraPage !== 'favorites' || favorites.includes(product.id);
    return matchesSearch && matchesCategory && matchesFavorite;
  }), [products, search, category, extraPage, favorites]);

  const toggleFavorite = async (productId: number) => {
    try {
      if (favorites.includes(productId)) {
        await removeFavorite(session.user.id, productId, session.token);
        setFavorites((old) => old.filter((id) => id !== productId));
      } else {
        await addFavorite(session.user.id, productId, session.token);
        setFavorites((old) => [...old, productId]);
      }
    } catch (e) { Alert.alert('Favoris', errorMessage(e)); }
  };

  const verifyStock = async (product: Product) => {
    const result = await checkPartnerStock(product.id, session.token);
    Alert.alert(`Stock · ${product.name}`, result.message);
  };

  const doGeneratePlan = async () => {
    const budget = Number(planBudget);
    if (!Number.isFinite(budget) || budget < 150) { Alert.alert('Budget invalide', 'Le budget minimum du planner est de 150 DT.'); return; }
    setPlanBusy(true); setPlan(null);
    try {
      const result = await generatePlan({
        profileId: session.user.id, occasion: planOccasion, budget,
        style: 'Modeste chic', preferredColors: ['BEIGE', 'BLACK', 'OLIVE'],
        categories: [planCategory], includeRoutine: true,
      }, session.token);
      setPlan(result);
    } catch (e) { Alert.alert('Planner', errorMessage(e)); }
    finally { setPlanBusy(false); }
  };

  const doScan = async (value = barcode) => {
    const code = value.trim();
    if (!/^\d{8,14}$/.test(code)) { Alert.alert('Code-barres', 'Saisis un code EAN/UPC valide de 8 à 14 chiffres.'); return; }
    setBarcode(code); setCameraOpen(false); setScanBusy(true); setBeauty(null);
    try { setBeauty(await scanBeauty(code, skinType, session.token)); }
    catch (e) { Alert.alert('Beauty Scanner', errorMessage(e)); }
    finally { setScanBusy(false); }
  };

  const sendAssistant = async () => {
    const message = assistantText.trim();
    if (!message) return;
    setAssistantBusy(true); setExtraError('');
    try {
      const history = assistantReply ? [{ role: 'assistant' as const, text: assistantReply.answer }] : [];
      const result = await askAssistant({
        userId: `profile-${session.user.id}`, message, language: 'fr', userName: session.user.fullName,
        stylePreference: 'Modeste chic', favoriteColors: 'Beige, noir, olive', occasion: 'UNIVERSITY',
        budget: Number(planBudget) || 200, categories: [], history,
        conversationId: assistantReply?.conversationId,
      }, session.token);
      setAssistantReply(result); setAssistantText('');
    } catch (e) { setExtraError(errorMessage(e)); }
    finally { setAssistantBusy(false); }
  };

  const join = async (item: Challenge) => {
    try {
      const result = await joinChallenge(item.challengeId, session.user.id, session.token);
      Alert.alert('Glow Challenges', result.message);
      await loadChallenges();
    } catch (e) { Alert.alert('Challenge', errorMessage(e)); }
  };
  const progress = async (_item: Challenge) => {
    Alert.alert('Preuve photo requise', 'Utilise la version web pour envoyer une photo et faire valider la progression par Gemini.');
  };

  const openMore = (page: ExtraPage) => { setExtraError(''); setExtraPage(page); };
  const screenTitle = extraPage === 'favorites' ? 'Mes favoris'
    : extraPage === 'challenges' ? 'Glow Challenges'
      : extraPage === 'assistant' ? 'Assistant Glow'
        : extraPage === 'profile' ? 'Mon profil'
          : tab === 'shop' ? 'La boutique'
            : tab === 'planner' ? 'Planner'
              : tab === 'scanner' ? 'Beauty Scanner' : 'Accueil';

  return (
    <SafeAreaView style={styles.appPage}>
      <StatusBar barStyle="dark-content" backgroundColor={theme.background}/>
      <View style={styles.appHeader}>
        <View>
          <Text style={styles.headerBrand}>GLOW <Text style={styles.brandAmpersand}>&</Text> MODEST</Text>
          <Text style={styles.headerSubtitle}>{screenTitle}</Text>
        </View>
        <Pressable style={styles.avatar} onPress={() => openMore('profile')}><Text style={styles.avatarText}>{session.user.fullName.slice(0, 1).toUpperCase()}</Text></Pressable>
      </View>

      <ScrollView style={styles.mainScroll} contentContainerStyle={styles.mainContent} keyboardShouldPersistTaps="handled">
        {extraPage === 'profile' ? <>
          <SectionTitle eyebrow="ESPACE PERSONNEL" title={`Bonjour ${session.user.fullName.split(' ')[0]}`} subtitle="Ton compte Glow & Modest Style"/>
          <View style={styles.card}><Text style={styles.profileName}>{session.user.fullName}</Text><Text style={styles.bodyText}>{session.user.email}</Text><Text style={styles.pill}>{session.user.role}</Text></View>
          <PrimaryButton title="Se déconnecter" outline onPress={onLogout}/>
        </> : null}

        {extraPage === 'favorites' ? <>
          <SectionTitle eyebrow="COLLECTION PERSONNELLE" title="Tes favoris" subtitle="Les pièces et produits que tu as enregistrés."/>
          {catalogBusy ? <ActivityIndicator color={theme.accent}/> : null}
          {displayedProducts.length ? <View style={styles.productGrid}>{displayedProducts.map((p) => <ProductCard key={p.id} product={p} favorite onFavorite={() => toggleFavorite(p.id)} onStock={() => verifyStock(p)}/>)}</View> : <Text style={styles.emptyText}>Aucun favori pour le moment. Ajoute un produit depuis la boutique.</Text>}
        </> : null}

        {extraPage === 'challenges' ? <>
          <SectionTitle eyebrow="GLOW COMMUNITY" title="Tes challenges" subtitle="Termine des défis pour gagner des coupons de réduction."/>
          {extraError ? <Notice message={extraError}/> : null}
          <PrimaryButton title="Actualiser les challenges" outline onPress={loadChallenges}/>
          {challenges.map((item) => <View key={item.challengeId} style={styles.card}>
            <View style={styles.rowBetween}><Text style={styles.productBrand}>{item.category}</Text><Text style={styles.pill}>+{item.pointsReward} pts</Text></View>
            <Text style={styles.cardTitle}>{item.title}</Text><Text style={styles.bodyText}>{item.description}</Text>
            <Text style={styles.progressText}>Progression : {item.currentProgress}/{item.target}</Text>
            <View style={styles.progressTrack}><View style={[styles.progressFill, { width: `${Math.min(100, item.target ? item.currentProgress / item.target * 100 : 0)}%` }]}/></View>
            {item.joined ? <PrimaryButton title="Progression via le site web" onPress={() => progress(item)}/> : <PrimaryButton title="Rejoindre le challenge" onPress={() => join(item)}/>}
          </View>)}
          {!challenges.length ? <Text style={styles.emptyText}>Aucun challenge actif n'a été retourné.</Text> : null}
          <SectionTitle eyebrow="RÉCOMPENSES" title="Mes coupons de réduction" subtitle="Codes personnels à utiliser lors du paiement sur le site web."/>
          {challengeCoupons === null ? <Text style={styles.emptyText}>Coupons momentanément indisponibles.</Text> : null}
          {challengeCoupons && !(challengeCoupons.basketCoupons?.length || challengeCoupons.promoCoupons?.length) ? <Text style={styles.emptyText}>Termine un défi pour obtenir un code.</Text> : null}
          {challengeCoupons?.basketCoupons?.map(coupon => <View key={coupon.challengeId} style={styles.card}>
            <Text style={styles.cardTitle}>{coupon.challengeTitle} · −{coupon.discountPercent} %</Text>
            <Text style={styles.bodyText}>{coupon.couponCode}</Text><Text style={styles.bodyText}>Une utilisation par code panier, non cumulable.</Text>
          </View>)}
          {challengeCoupons?.promoCoupons?.map(coupon => <View key={coupon.couponId} style={styles.card}>
            <Text style={styles.cardTitle}>{coupon.productName} · −{coupon.discountPercent} %</Text>
            <Text style={styles.bodyText}>{coupon.couponCode}</Text><Text style={styles.bodyText}>Coupon produit · expiration : {new Date(coupon.expiresAt).toLocaleDateString('fr-FR')}</Text>
          </View>)}
        </> : null}

        {extraPage === 'assistant' ? <>
          <SectionTitle eyebrow="STYLISTE PERSONNEL" title="Assistant Glow" subtitle="Pose une question sur ton style, tes routines ou les produits."/>
          {assistantReply ? <View style={styles.card}><Text style={styles.productBrand}>ASSISTANT · {assistantReply.engine || 'GLOW AI'}</Text><Text style={styles.bodyText}>{assistantReply.answer}</Text>{assistantReply.suggestions?.map((suggestion, i) => <Text key={i} style={styles.bullet}>• {suggestion}</Text>)}</View> : <Text style={styles.emptyText}>Exemple : « Propose-moi une routine skincare simple pour la rentrée. »</Text>}
          {extraError ? <Notice message={extraError}/> : null}
          <Field label="Ton message" value={assistantText} onChangeText={setAssistantText} placeholder="Écris ta question…" multiline/>
          <PrimaryButton title={assistantBusy ? 'Réponse en cours…' : 'Envoyer'} onPress={sendAssistant} disabled={assistantBusy}/>
        </> : null}

        {!extraPage && tab === 'home' ? <>
          <View style={styles.heroCard}>
            <Text style={styles.heroEyebrow}>TON ESPACE BEAUTÉ & MODE</Text>
            <Text style={styles.heroTitle}>L’élégance{ '\n' }à ton image.</Text>
            <Text style={styles.heroText}>Découvre une sélection modeste, construis tes routines et prends soin de toi.</Text>
            <PrimaryButton title="Explorer la boutique" onPress={() => setTab('shop')}/>
          </View>
          <SectionTitle eyebrow="POUR TOI" title="Que souhaites-tu faire ?"/>
          <View style={styles.quickGrid}>
            <QuickAction title="Découvrir les produits" subtitle="Skincare, makeup et mode" onPress={() => setTab('shop')} symbol="✦"/>
            <QuickAction title="Créer un look" subtitle="Budget et préférences" onPress={() => setTab('planner')} symbol="◈"/>
            <QuickAction title="Scanner un produit" subtitle="Lire un code-barres" onPress={() => setTab('scanner')} symbol="▦"/>
            <QuickAction title="Assistant Glow" subtitle="Conseils personnalisés" onPress={() => openMore('assistant')} symbol="✧"/>
          </View>
          <SectionTitle eyebrow="SÉLECTION" title="Quelques essentiels" subtitle="Produits disponibles dans ton catalogue."/>
          <View style={styles.productGrid}>{products.slice(0, 4).map((p) => <ProductCard key={p.id} product={p} favorite={favorites.includes(p.id)} onFavorite={() => toggleFavorite(p.id)} onStock={() => verifyStock(p)}/>)}</View>
        </> : null}

        {!extraPage && tab === 'shop' ? <>
          <SectionTitle eyebrow="CATALOGUE" title="La boutique" subtitle={`${products.length} produit(s) chargés depuis Catalog Service.`}/>
          <Field label="Rechercher" value={search} onChangeText={setSearch} placeholder="Nom, marque ou catégorie"/>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.chipScroll}>
            {['TOUS', 'SKINCARE', 'MAKEUP', 'HIJAB', 'TOP', 'DRESS', 'BAG'].map((item) => <Pressable key={item} onPress={() => setCategory(item)} style={[styles.chip, category === item && styles.chipActive]}><Text style={[styles.chipText, category === item && styles.chipTextActive]}>{item}</Text></Pressable>)}
          </ScrollView>
          {catalogBusy ? <ActivityIndicator color={theme.accent}/> : null}
          {catalogError ? <Notice message={catalogError}/> : null}
          <View style={styles.productGrid}>{displayedProducts.map((p) => <ProductCard key={p.id} product={p} favorite={favorites.includes(p.id)} onFavorite={() => toggleFavorite(p.id)} onStock={() => verifyStock(p)}/>)}</View>
          {!catalogBusy && !displayedProducts.length ? <Text style={styles.emptyText}>Aucun produit ne correspond à cette recherche.</Text> : null}
          <PrimaryButton title="Actualiser le catalogue" outline onPress={loadCatalog}/>
        </> : null}

        {!extraPage && tab === 'planner' ? <>
          <SectionTitle eyebrow="LOOK & ROUTINE" title="Ton planner" subtitle="Compose une sélection avec ton budget et ton occasion."/>
          <View style={styles.card}>
            <Field label="Budget en DT (minimum 150)" value={planBudget} onChangeText={setPlanBudget} keyboardType="numeric"/>
            <Text style={styles.fieldLabel}>Occasion</Text>
            <View style={styles.optionWrap}>{[['UNIVERSITY', 'Campus'], ['WORK', 'Travail'], ['CASUAL', 'Sortie'], ['WEDDING', 'Événement']].map(([code, label]) => <Choice key={code} title={label} active={planOccasion === code} onPress={() => setPlanOccasion(code)}/>)}</View>
            <Text style={styles.fieldLabel}>Catégorie à privilégier</Text>
            <View style={styles.optionWrap}>{[['SKINCARE', 'Skincare'], ['MAKEUP', 'Makeup'], ['HIJAB', 'Hijab'], ['CLOTHING', 'Vêtements']].map(([code, label]) => <Choice key={code} title={label} active={planCategory === code} onPress={() => setPlanCategory(code)}/>)}</View>
            <PrimaryButton title={planBusy ? 'Création du plan…' : 'Générer mon plan'} onPress={doGeneratePlan} disabled={planBusy}/>
          </View>
          {plan ? <View style={styles.card}>
            <Text style={styles.productBrand}>PLAN #{plan.id} · {plan.status}</Text>
            <Text style={styles.cardTitle}>{plan.looks?.[0]?.title || 'Plan généré'}</Text>
            {plan.looks?.map((look, i) => <View key={i} style={styles.planBlock}>
              <Text style={styles.bodyText}>{look.description}</Text>
              <Text style={styles.planTotal}>{Number(look.totalPrice).toFixed(2)} DT · budget {plan.budget} DT</Text>
              {look.items?.map((item) => <Text key={item.productId} style={styles.bullet}>• {item.name} — {Number(item.price).toFixed(2)} DT</Text>)}
            </View>)}
            {plan.routines?.map((routine, i) => <View key={i} style={styles.planBlock}><Text style={styles.productBrand}>{routine.type} · {routine.title}</Text>{routine.steps.map((step) => <Text key={step.order} style={styles.bullet}>{step.order}. {step.action}{step.productName ? ` — ${step.productName}` : ''}</Text>)}</View>)}
            {plan.warnings?.map((warning, i) => <Text key={i} style={styles.warningText}>{warning}</Text>)}
          </View> : null}
        </> : null}

        {!extraPage && tab === 'scanner' ? <>
          <SectionTitle eyebrow="ANALYSE COSMÉTIQUE" title="Beauty Scanner" subtitle="Scanne le code-barres ou saisis-le manuellement."/>
          <View style={styles.card}>
            <Field label="Code-barres EAN / UPC" value={barcode} onChangeText={setBarcode} placeholder="Ex. 3560070791460" keyboardType="numeric"/>
            <Field label="Type de peau" value={skinType} onChangeText={setSkinType} placeholder="sensitive, normal, dry…"/>
            <View style={styles.rowGap}>
              <PrimaryButton title="Analyser le produit" onPress={() => doScan()} disabled={scanBusy}/>
              <PrimaryButton title={cameraOpen ? 'Fermer la caméra' : 'Ouvrir le scanner caméra'} outline onPress={async () => {
                if (cameraOpen) { setCameraOpen(false); return; }
                if (!cameraPermission?.granted) {
                  const result = await requestCameraPermission();
                  if (!result.granted) { Alert.alert('Permission caméra', 'Autorise la caméra dans les réglages pour scanner un code-barres.'); return; }
                }
                setCameraOpen(true);
              }}/>
            </View>
            {cameraOpen ? <View style={styles.cameraFrame}>
              <CameraView style={styles.camera} facing="back" barcodeScannerSettings={{ barcodeTypes: ['ean13', 'ean8', 'upc_a', 'upc_e', 'code128', 'code39'] }} onBarcodeScanned={(event) => { if (!scanBusy) void doScan(event.data); }}/>
              <Text style={styles.cameraCaption}>Place le code-barres dans le cadre.</Text>
            </View> : null}
          </View>
          {scanBusy ? <ActivityIndicator size="large" color={theme.accent}/> : null}
          {beauty ? <View style={styles.card}>
            <Text style={styles.productBrand}>{beauty.source}</Text>
            <Text style={styles.cardTitle}>{beauty.productName}</Text>
            {beauty.brand ? <Text style={styles.bodyText}>Marque : {beauty.brand}</Text> : null}
            {beauty.category ? <Text style={styles.bodyText}>Catégorie : {beauty.category}</Text> : null}
            <Text style={styles.score}>{Number(beauty.averageScreeningScore).toFixed(1)} / 100</Text>
            <Text style={styles.bodyText}>{beauty.overallAssessment}</Text>
            {beauty.ingredients?.map((item, i) => <View key={`${item.ingredient}-${i}`} style={styles.ingredientRow}>
              <View style={{ flex: 1 }}><Text style={styles.ingredientName}>{item.ingredient}</Text><Text style={styles.ingredientDescription}>{item.explanation}</Text></View>
              <Text style={styles.ingredientScore}>{item.screeningScore}</Text>
            </View>)}
            <Text style={styles.disclaimer}>{beauty.disclaimer}</Text>
          </View> : null}
        </> : null}

        {!extraPage && tab === 'more' ? <>
          <SectionTitle eyebrow="TON UNIVERS" title="Plus de Glow" subtitle="Retrouve tes espaces personnels."/>
          <QuickAction title="Mes favoris" subtitle="Tes produits enregistrés" symbol="♡" onPress={() => openMore('favorites')}/>
          <QuickAction title="Glow Challenges" subtitle="Défis, progression et récompenses" symbol="✦" onPress={() => openMore('challenges')}/>
          <QuickAction title="Assistant Glow" subtitle="Conseils beauté et style" symbol="✧" onPress={() => openMore('assistant')}/>
          <QuickAction title="Mon profil" subtitle={session.user.email} symbol="○" onPress={() => openMore('profile')}/>
          <View style={styles.card}><Text style={styles.productBrand}>CONNEXION API</Text><Text style={styles.bodyText}>{API_BASE_URL}</Text><Text style={styles.ingredientDescription}>Les appels mobiles passent par l’API Gateway. Les services internes gRPC et SOAP restent côté backend.</Text></View>
        </> : null}
      </ScrollView>

      {extraPage ? <Pressable onPress={() => setExtraPage(null)} style={styles.backBar}><Text style={styles.backText}>← Retour à l’application</Text></Pressable> : (
        <View style={styles.tabBar}>
          <TabButton title="Accueil" symbol="⌂" active={tab === 'home'} onPress={() => setTab('home')}/>
          <TabButton title="Boutique" symbol="◇" active={tab === 'shop'} onPress={() => setTab('shop')}/>
          <TabButton title="Planner" symbol="✧" active={tab === 'planner'} onPress={() => setTab('planner')}/>
          <TabButton title="Scanner" symbol="▦" active={tab === 'scanner'} onPress={() => setTab('scanner')}/>
          <TabButton title="Plus" symbol="•••" active={tab === 'more'} onPress={() => setTab('more')}/>
        </View>
      )}
    </SafeAreaView>
  );
}

function QuickAction({ title, subtitle, onPress, symbol }: { title: string; subtitle: string; onPress: () => void; symbol: string }) {
  return <Pressable onPress={onPress} style={styles.quickAction}><View style={styles.quickSymbol}><Text style={styles.quickSymbolText}>{symbol}</Text></View><View style={{ flex: 1 }}><Text style={styles.quickTitle}>{title}</Text><Text style={styles.quickSubtitle}>{subtitle}</Text></View><Text style={styles.quickChevron}>›</Text></Pressable>;
}
function Choice({ title, active, onPress }: { title: string; active: boolean; onPress: () => void }) {
  return <Pressable onPress={onPress} style={[styles.choice, active && styles.choiceActive]}><Text style={[styles.choiceText, active && styles.choiceTextActive]}>{title}</Text></Pressable>;
}
function TabButton({ title, symbol, active, onPress }: { title: string; symbol: string; active: boolean; onPress: () => void }) {
  return <Pressable onPress={onPress} style={styles.tabButton}><Text style={[styles.tabSymbol, active && styles.tabActive]}>{symbol}</Text><Text style={[styles.tabLabel, active && styles.tabActive]}>{title}</Text></Pressable>;
}

export default function App() {
  const [session, setSession] = useState<Session | null>(null);
  const [restoring, setRestoring] = useState(true);

  useEffect(() => {
    (async () => {
      try {
        const raw = await SecureStore.getItemAsync('glow-mobile-session');
        if (raw) {
          const parsed = JSON.parse(raw) as Session;
          if (parsed.token && parsed.user?.id) setSession(parsed);
        }
      } catch { await SecureStore.deleteItemAsync('glow-mobile-session'); }
      finally { setRestoring(false); }
    })();
  }, []);

  const authenticated = async (next: Session) => {
    await SecureStore.setItemAsync('glow-mobile-session', JSON.stringify(next));
    setSession(next);
  };
  const logout = async () => {
    await SecureStore.deleteItemAsync('glow-mobile-session');
    setSession(null);
  };

  if (restoring) return <SafeAreaView style={styles.loadingPage}><ActivityIndicator size="large" color={theme.accent}/><Text style={styles.subtitle}>Préparation de ton espace…</Text></SafeAreaView>;
  if (!session) return <AuthScreen onAuthenticated={authenticated}/>;
  return <AppShell session={session} onLogout={logout}/>;
}

const styles = StyleSheet.create({
  appPage: { flex: 1, backgroundColor: theme.background },
  authPage: { flex: 1, backgroundColor: theme.background },
  authInner: { flex: 1, justifyContent: 'center', paddingHorizontal: 22, paddingVertical: 18 },
  brandMark: { width: 58, height: 58, borderRadius: 29, backgroundColor: theme.accentDark, alignItems: 'center', justifyContent: 'center', alignSelf: 'center', marginBottom: 14 },
  brandMarkText: { color: '#FFFDF8', fontSize: 30, fontFamily: 'serif' },
  brandName: { textAlign: 'center', color: theme.ink, fontSize: 16, fontWeight: '800', letterSpacing: 2.2 },
  brandAmpersand: { color: theme.rose },
  brandTagline: { textAlign: 'center', marginTop: 7, marginBottom: 26, color: theme.muted, fontSize: 13 },
  authCard: { backgroundColor: theme.surface, borderRadius: 24, borderWidth: 1, borderColor: theme.line, padding: 20, maxHeight: '76%' },
  authTitle: { fontSize: 27, fontWeight: '700', color: theme.ink, marginTop: 4 },
  authFields: { maxHeight: 390, marginTop: 12 },
  switchMode: { padding: 14, alignItems: 'center' },
  switchModeText: { color: theme.accentDark, fontWeight: '700', fontSize: 13 },
  authFooter: { textAlign: 'center', color: theme.muted, fontSize: 11, marginTop: 20 },
  appHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 20, paddingVertical: 13, borderBottomWidth: 1, borderBottomColor: theme.line },
  headerBrand: { color: theme.ink, fontSize: 13, fontWeight: '900', letterSpacing: 1.8 },
  headerSubtitle: { color: theme.muted, fontSize: 12, marginTop: 3 },
  avatar: { width: 38, height: 38, borderRadius: 19, backgroundColor: theme.accentSoft, alignItems: 'center', justifyContent: 'center' },
  avatarText: { color: theme.accentDark, fontWeight: '800' },
  mainScroll: { flex: 1 },
  mainContent: { padding: 18, paddingBottom: 36, gap: 15 },
  heroCard: { padding: 23, borderRadius: 23, backgroundColor: theme.accentDark, overflow: 'hidden' },
  heroEyebrow: { color: '#DDE1D0', fontSize: 10, letterSpacing: 1.7, fontWeight: '800' },
  heroTitle: { color: '#FFFCF5', fontSize: 37, lineHeight: 42, fontFamily: 'serif', marginTop: 14 },
  heroText: { color: '#E5E7DA', fontSize: 13, lineHeight: 20, marginTop: 11, marginBottom: 18, maxWidth: 280 },
  sectionTitle: { gap: 4, marginTop: 5 },
  eyebrow: { color: theme.rose, fontSize: 10, fontWeight: '800', letterSpacing: 1.8 },
  sectionHeading: { color: theme.ink, fontSize: 24, fontWeight: '700' },
  subtitle: { color: theme.muted, fontSize: 12, lineHeight: 18 },
  card: { padding: 16, borderRadius: 18, backgroundColor: theme.surface, borderColor: theme.line, borderWidth: 1, gap: 10 },
  productGrid: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', gap: 12 },
  productCard: { width: '48%', backgroundColor: theme.surface, borderRadius: 16, borderWidth: 1, borderColor: theme.line, overflow: 'hidden' },
  productImageWrap: { height: 140, backgroundColor: theme.surfaceMuted },
  productImage: { width: '100%', height: '100%' },
  productImageFallback: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: '#E8E2D7' },
  productFallbackLetter: { color: theme.accentDark, fontSize: 50, fontFamily: 'serif' },
  productFallbackText: { color: theme.muted, fontSize: 8, letterSpacing: 2, fontWeight: '800' },
  favoriteIcon: { position: 'absolute', right: 9, top: 9, width: 31, height: 31, borderRadius: 16, backgroundColor: '#FFFDFAEE', alignItems: 'center', justifyContent: 'center' },
  favoriteIconText: { color: theme.rose, fontSize: 21 },
  productInfo: { padding: 11, gap: 4 },
  productBrand: { color: theme.rose, fontSize: 9, fontWeight: '800', letterSpacing: 1.2, textTransform: 'uppercase' },
  productName: { color: theme.ink, fontSize: 13, fontWeight: '700', minHeight: 34 },
  productPrice: { color: theme.accentDark, fontSize: 13, fontWeight: '800', marginTop: 2 },
  stockLink: { paddingTop: 5 },
  stockLinkText: { color: theme.muted, fontSize: 10, textDecorationLine: 'underline' },
  quickGrid: { gap: 9 },
  quickAction: { flexDirection: 'row', alignItems: 'center', backgroundColor: theme.surface, borderRadius: 16, padding: 14, borderWidth: 1, borderColor: theme.line, gap: 12 },
  quickSymbol: { width: 39, height: 39, borderRadius: 13, backgroundColor: theme.accentSoft, alignItems: 'center', justifyContent: 'center' },
  quickSymbolText: { color: theme.accentDark, fontSize: 20, fontWeight: '700' },
  quickTitle: { color: theme.ink, fontSize: 14, fontWeight: '700' },
  quickSubtitle: { color: theme.muted, fontSize: 11, marginTop: 3 },
  quickChevron: { color: theme.accent, fontSize: 25 },
  fieldWrap: { gap: 6, marginBottom: 12 },
  fieldLabel: { color: theme.ink, fontSize: 12, fontWeight: '700' },
  input: { minHeight: 46, borderWidth: 1, borderColor: theme.line, backgroundColor: '#FFFDF9', borderRadius: 12, paddingHorizontal: 13, color: theme.ink, fontSize: 14 },
  textArea: { minHeight: 100, textAlignVertical: 'top', paddingTop: 12 },
  button: { backgroundColor: theme.accentDark, borderRadius: 13, minHeight: 47, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 18, marginTop: 3 },
  buttonText: { color: '#FFFDF8', fontWeight: '800', fontSize: 13 },
  buttonOutline: { backgroundColor: 'transparent', borderWidth: 1, borderColor: theme.accentDark },
  buttonOutlineText: { color: theme.accentDark },
  disabled: { opacity: 0.55 },
  notice: { padding: 12, borderRadius: 12, marginVertical: 6 },
  noticeError: { backgroundColor: '#F7E8E4' },
  noticeSuccess: { backgroundColor: theme.accentSoft },
  noticeText: { color: theme.ink, fontSize: 12 },
  tabBar: { minHeight: 64, flexDirection: 'row', justifyContent: 'space-around', alignItems: 'center', borderTopWidth: 1, borderTopColor: theme.line, backgroundColor: theme.surface, paddingBottom: Platform.OS === 'ios' ? 8 : 2 },
  tabButton: { alignItems: 'center', justifyContent: 'center', flex: 1, paddingVertical: 7, gap: 2 },
  tabSymbol: { fontSize: 20, color: theme.muted },
  tabLabel: { fontSize: 10, color: theme.muted, fontWeight: '600' },
  tabActive: { color: theme.accentDark, fontWeight: '900' },
  backBar: { padding: 16, borderTopWidth: 1, borderColor: theme.line, backgroundColor: theme.surface },
  backText: { color: theme.accentDark, fontWeight: '800', textAlign: 'center' },
  chipScroll: { flexGrow: 0 },
  chip: { paddingHorizontal: 14, paddingVertical: 9, borderRadius: 20, borderWidth: 1, borderColor: theme.line, marginRight: 7, backgroundColor: theme.surface },
  chipActive: { backgroundColor: theme.accentDark, borderColor: theme.accentDark },
  chipText: { color: theme.muted, fontSize: 10, fontWeight: '700' },
  chipTextActive: { color: '#FFFDF8' },
  emptyText: { color: theme.muted, textAlign: 'center', lineHeight: 21, padding: 25, fontSize: 13 },
  optionWrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 7, marginBottom: 12 },
  choice: { paddingHorizontal: 12, paddingVertical: 9, borderRadius: 20, borderWidth: 1, borderColor: theme.line, backgroundColor: theme.surface },
  choiceActive: { backgroundColor: theme.accentSoft, borderColor: theme.accent },
  choiceText: { color: theme.muted, fontSize: 11, fontWeight: '700' },
  choiceTextActive: { color: theme.accentDark },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  rowGap: { gap: 8 },
  pill: { backgroundColor: theme.accentSoft, color: theme.accentDark, paddingHorizontal: 9, paddingVertical: 5, borderRadius: 12, alignSelf: 'flex-start', overflow: 'hidden', fontSize: 10, fontWeight: '800' },
  cardTitle: { color: theme.ink, fontSize: 18, fontWeight: '800' },
  bodyText: { color: theme.muted, fontSize: 13, lineHeight: 20 },
  progressText: { color: theme.ink, fontSize: 11, fontWeight: '700' },
  progressTrack: { height: 7, borderRadius: 8, backgroundColor: theme.surfaceMuted, overflow: 'hidden' },
  progressFill: { height: 7, borderRadius: 8, backgroundColor: theme.accent },
  profileName: { color: theme.ink, fontSize: 20, fontWeight: '800' },
  planBlock: { borderTopWidth: 1, borderTopColor: theme.line, paddingTop: 10, marginTop: 4, gap: 5 },
  planTotal: { color: theme.accentDark, fontWeight: '800', fontSize: 13 },
  bullet: { color: theme.ink, fontSize: 12, lineHeight: 19 },
  warningText: { color: theme.danger, fontSize: 11 },
  cameraFrame: { height: 300, borderRadius: 15, overflow: 'hidden', backgroundColor: '#24231F', marginTop: 10 },
  camera: { flex: 1 },
  cameraCaption: { color: '#FFFDF8', backgroundColor: '#292720', textAlign: 'center', padding: 8, fontSize: 11 },
  score: { color: theme.accentDark, fontSize: 30, fontWeight: '900' },
  ingredientRow: { flexDirection: 'row', gap: 10, borderTopWidth: 1, borderTopColor: theme.line, paddingTop: 10 },
  ingredientName: { color: theme.ink, fontWeight: '800', fontSize: 12 },
  ingredientDescription: { color: theme.muted, fontSize: 10, lineHeight: 15, marginTop: 3 },
  ingredientScore: { color: theme.accentDark, fontWeight: '900', fontSize: 14 },
  disclaimer: { color: theme.muted, fontSize: 9, lineHeight: 14, marginTop: 8 },
  loadingPage: { flex: 1, backgroundColor: theme.background, alignItems: 'center', justifyContent: 'center', gap: 12 },
});
