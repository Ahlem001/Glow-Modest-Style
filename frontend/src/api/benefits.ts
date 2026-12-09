import { request } from "./http";

export type PromoCoupon = {
  couponId: number;
  challengeId: string;
  couponCode: string;
  productId: number;
  productName: string;
  partnerSlug: string;
  discountPercent: number;
  createdAt: string;
  expiresAt: string;
};

export type BasketCoupon = { challengeId: string; challengeTitle: string; couponCode: string; discountPercent: number };

export type UserBenefits = {
  userId: string;
  totalPoints: number;
  badges: string[];
  privileges: string[];
  profileStatus: string;
  partnerDiscountPercent: number;
  partnerCouponCode: string | null;
  promoCoupons: PromoCoupon[];
  basketCoupons?: BasketCoupon[];
};

/** Coupons are computed by Glow Challenges from persisted completed participations. */
export const getUserBenefits = (userId: string) =>
  request<UserBenefits>(`/api/v1/benefits/${encodeURIComponent(userId)}`);
