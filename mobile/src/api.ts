export const API_BASE_URL = (process.env.EXPO_PUBLIC_API_BASE_URL || 'http://10.0.2.2:3000').replace(/\/+$/, '');

export class ApiError extends Error {
  constructor(message: string, public status: number, public code?: string) {
    super(message);
    this.name = 'ApiError';
  }
}

type RequestOptions = {
  token?: string | null;
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  timeoutMs?: number;
};

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), options.timeoutMs ?? 15000);
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (options.token) headers.Authorization = `Bearer ${options.token}`;
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';

  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: controller.signal,
    });
    const text = await response.text();
    let payload: unknown = undefined;
    if (text) {
      try { payload = JSON.parse(text); } catch { payload = text; }
    }
    if (!response.ok) {
      const body = payload && typeof payload === 'object' ? payload as Record<string, unknown> : {};
      const message = String(body.message ?? body.detail ?? body.error ?? `Erreur HTTP ${response.status}`);
      throw new ApiError(message, response.status, typeof body.code === 'string' ? body.code : undefined);
    }
    return payload as T;
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error instanceof Error && error.name === 'AbortError') {
      throw new ApiError('Le serveur ne répond pas dans le délai imparti.', 0, 'TIMEOUT');
    }
    throw new ApiError('Impossible de joindre l’API Gateway. Vérifie son adresse et le réseau du téléphone.', 0, 'NETWORK');
  } finally {
    clearTimeout(timer);
  }
}

export type AuthUser = {
  id: number;
  fullName: string;
  email: string;
  role: 'CLIENT' | 'ADMIN' | 'PARTNER' | string;
  partnerSlug?: string | null;
};
export type AuthResponse = { token: string; expiresAt: string; user: AuthUser };

export function login(email: string, password: string) {
  return apiRequest<AuthResponse>('/api/v1/auth/login', {
    method: 'POST', body: { email: email.trim(), password }, timeoutMs: 30000,
  });
}

export function registerClient(input: {
  fullName: string; email: string; password: string; stylePreference: string;
  favoriteColors: string; budget: number;
}) {
  return apiRequest<AuthResponse>('/api/v1/auth/register', {
    method: 'POST',
    body: {
      profile: {
        fullName: input.fullName.trim(), email: input.email.trim(),
        stylePreference: input.stylePreference, favoriteColors: input.favoriteColors,
        budget: input.budget,
      },
      password: input.password,
    },
    timeoutMs: 30000,
  });
}

export type Product = {
  id: number;
  name: string;
  description?: string | null;
  category: string;
  brand?: string | null;
  price: number;
  currency?: string;
  imageUrl?: string | null;
  partnerSlug?: string | null;
};

type Page<T> = { content?: T[]; totalElements?: number; totalPages?: number; last?: boolean };
export async function getCatalog(token?: string) {
  const products: Product[] = [];
  for (let page = 0; ; page++) {
    const result = await apiRequest<Page<Product> | Product[]>(
      `/api/v1/catalog/products?page=${page}&size=100&sort=id,asc`, { token, timeoutMs: 30000 },
    );
    if (Array.isArray(result)) return result;
    const entries = result.content ?? [];
    products.push(...entries);
    if (result.last === true || entries.length === 0 || page + 1 >= (result.totalPages ?? page + 1)) return products;
  }
}

export async function getFavorites(userId: number, token: string) {
  const result = await apiRequest<Array<{ id: number; userId: number; productId: number }>>(
    `/api/v1/favorites/users/${userId}`, { token },
  );
  return result.map((item) => item.productId);
}
export function addFavorite(userId: number, productId: number, token: string) {
  return apiRequest('/api/v1/favorites', { method: 'POST', token, body: { userId, productId } });
}
export function removeFavorite(userId: number, productId: number, token: string) {
  return apiRequest(`/api/v1/favorites/users/${userId}/products/${productId}`, { method: 'DELETE', token });
}

export type PlanResult = {
  id: number;
  profileId: number;
  occasion: string;
  budget: number;
  status: 'COMPLETE' | 'PARTIAL';
  looks: Array<{ title: string; description: string; totalPrice: number; withinBudget: boolean; items: Array<{ productId: number; name: string; category: string; brand?: string; price: number; imageUrl?: string; availability?: { status: string; quantity?: number | null } }> }>;
  routines: Array<{ type: string; title: string; steps: Array<{ order: number; action: string; productName?: string }> }>;
  warnings: string[];
};
export function generatePlan(body: {
  profileId: number; occasion: string; budget: number; style: string;
  preferredColors: string[]; categories: string[]; includeRoutine: boolean;
}, token: string) {
  return apiRequest<PlanResult>('/api/v1/plans/generate', {
    method: 'POST', token, body, timeoutMs: 30000,
  });
}

export type IngredientResult = {
  ingredient: string; screeningScore: number; assessment: string; explanation: string;
};
export type BeautyResult = {
  barcode: string; productName: string; source: string; brand?: string; category?: string;
  imageUrl?: string; averageScreeningScore: number; overallAssessment: string;
  ingredients: IngredientResult[]; disclaimer: string;
};
export function scanBeauty(barcode: string, skinType: string, token: string) {
  return apiRequest<BeautyResult>('/api/v1/beauty/scan', {
    method: 'POST', token,
    body: { barcode, productName: '', ingredients: [], skinType },
    timeoutMs: 25000,
  });
}

export type Challenge = {
  challengeId: string; title: string; description: string; category: string; target: number;
  pointsReward: number; startDate: string; endDate: string; badgeName: string;
  currentProgress: number; joined: boolean;
};
export async function getChallenges(userId: number, token: string) {
  return apiRequest<Challenge[]>(`/api/v1/challenges?userId=${encodeURIComponent(`profile-${userId}`)}`, { token });
}
export type ChallengeCoupons = {
  basketCoupons?: { challengeId: string; challengeTitle: string; couponCode: string; discountPercent: number }[];
  promoCoupons?: { couponId: number; couponCode: string; productName: string; discountPercent: number; expiresAt: string }[];
};
export function getChallengeCoupons(userId: number, token: string) {
  return apiRequest<ChallengeCoupons>(`/api/v1/benefits/${encodeURIComponent(`profile-${userId}`)}`, { token });
}
export function joinChallenge(challengeId: string, userId: number, token: string) {
  return apiRequest<{ success: boolean; message: string; currentProgress: number; completed: boolean; pointsAwarded: number; badgeUnlocked: string }>(
    `/api/v1/challenges/${encodeURIComponent(challengeId)}/join`,
    { method: 'POST', token, body: { userId: `profile-${userId}` } },
  );
}
export function submitChallengeProgress(challengeId: string, userId: number, token: string) {
  return apiRequest<{ success: boolean; message: string; currentProgress: number; completed: boolean; pointsAwarded: number; badgeUnlocked: string }>(
    `/api/v1/challenges/${encodeURIComponent(challengeId)}/progress`,
    { method: 'POST', token, body: { userId: `profile-${userId}`, progressIncrement: 1, proofNote: 'Progression envoyée depuis l’application mobile.' } },
  );
}

export type AssistantReply = { conversationId: string; answer: string; detectedIntent: string; suggestions: string[]; engine: string };
export function askAssistant(input: {
  userId: string; message: string; language: string; userName: string;
  stylePreference: string; favoriteColors: string; occasion: string; budget: number;
  categories: string[]; history: Array<{ role: 'user' | 'assistant'; text: string }>;
  conversationId?: string;
}, token: string) {
  return apiRequest<AssistantReply>('/api/v1/assistant/chat', {
    method: 'POST', token, body: input, timeoutMs: 90000,
  });
}

/** Appel SOAP via la Gateway : le mobile ne contacte jamais Partner Store en direct. */
export async function checkPartnerStock(productId: number, token: string) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10000);
  const namespace = 'http://glowmodest.com/partner-store';
  const xml = `<?xml version="1.0" encoding="UTF-8"?>\n<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ps="${namespace}"><soapenv:Header/><soapenv:Body><ps:CheckAvailabilityRequest><ps:productId>${productId}</ps:productId><ps:requestedQuantity>1</ps:requestedQuantity></ps:CheckAvailabilityRequest></soapenv:Body></soapenv:Envelope>`;
  try {
    const response = await fetch(`${API_BASE_URL}/ws`, {
      method: 'POST',
      headers: { 'Content-Type': 'text/xml; charset=utf-8', SOAPAction: '', Authorization: `Bearer ${token}` },
      body: xml,
      signal: controller.signal,
    });
    const text = await response.text();
    if (!response.ok || /<(?:\w+:)?Fault\b/i.test(text)) {
      return { status: 'unknown' as const, quantity: null as number | null, message: 'Stock indisponible ou réponse SOAP en erreur.' };
    }
    const readTag = (name: string) => {
      const match = text.match(new RegExp(`<(?:(?:\\w+):)?${name}[^>]*>([\\s\\S]*?)<\\/(?:(?:\\w+):)?${name}>`, 'i'));
      return match?.[1]?.trim() ?? null;
    };
    const available = readTag('available');
    const quantityText = readTag('availableQuantity');
    const quantity = quantityText === null ? null : Number(quantityText);
    if (available === null) return { status: 'unknown' as const, quantity, message: 'Réponse SOAP non reconnue.' };
    return available.toLowerCase() === 'true'
      ? { status: 'available' as const, quantity, message: `Disponible${quantity === null ? '' : ` · ${quantity} unité(s)`}` }
      : { status: 'unavailable' as const, quantity, message: 'Produit indisponible.' };
  } catch {
    return { status: 'unknown' as const, quantity: null, message: 'Service partenaire inaccessible.' };
  } finally {
    clearTimeout(timer);
  }
}
