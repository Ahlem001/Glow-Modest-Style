package tn.iit.glow.challenges.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import tn.iit.glow.challenges.api.UserBenefitsResponse;
import tn.iit.glow.challenges.api.PromoCouponResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChallengeCouponTest {
    @Test
    void couponPercentAndIdentityAreStableAndAccountSpecific() {
        String user = "profile-1";
        var beige = ChallengeService.basketCoupon(user, "beige-week-2026-W50", "Beige Week");
        var hijab = ChallengeService.basketCoupon(user, "one-hijab-three-looks-2026-W50", "One Hijab");
        var budget = ChallengeService.basketCoupon(user, "budget-look-2026-W50", "Budget Challenge");
        assertEquals(10, beige.discountPercent());
        assertEquals(20, hijab.discountPercent());
        assertEquals(30, budget.discountPercent());
        assertEquals(beige, ChallengeService.basketCoupon(user, "beige-week-2026-W50", "Beige Week"));
        assertNotEquals(beige.couponCode(), ChallengeService.basketCoupon("profile-2", "beige-week-2026-W50", "Beige Week").couponCode());
        assertNotEquals(beige.couponCode(), ChallengeService.basketCoupon(user, "beige-week-2026-W51", "Beige Week").couponCode());
        assertNull(ChallengeService.basketCoupon(user, "unknown-challenge", "Unknown"));
    }

    @Test
    void historicalBadgesDoNotUnlockAnyCosmeticPrivilege() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        String user = "profile-1";
        var coupon = ChallengeService.basketCoupon(user, "beige-week-2026-W50", "Beige Week");
        when(jdbc.queryForObject(contains("FROM user_rewards"), eq(Integer.class), eq(user))).thenReturn(100);
        when(jdbc.query(contains("FROM user_badges"), org.mockito.ArgumentMatchers.<RowMapper<String>>any(), eq(user)))
                .thenReturn(List.of("Beige Icon", "Creative Stylist", "Smart Shopper"));
        when(jdbc.query(contains("FROM participations p JOIN challenges c"), org.mockito.ArgumentMatchers.<RowMapper<UserBenefitsResponse.BasketCoupon>>any(), eq(user)))
                .thenReturn(List.of(coupon));
        when(jdbc.query(contains("FROM user_promo_coupons"), org.mockito.ArgumentMatchers.<RowMapper<PromoCouponResponse>>any(), eq(user)))
                .thenReturn(List.of());
        var service = new ChallengeService(jdbc, mock(GeminiChallengeValidator.class));
        var benefits = service.benefits(user);
        assertEquals(List.of("PARTNER_DISCOUNT"), benefits.privileges());
        assertEquals("Membre Glow", benefits.profileStatus());
        assertEquals(100, benefits.totalPoints());
        assertEquals(List.of(coupon), benefits.basketCoupons());
        assertEquals(coupon.couponCode(), benefits.partnerCouponCode());
        assertEquals(10, benefits.partnerDiscountPercent());
    }
    @Test
    void noCompletedParticipationMeansNoBasketCouponEvenWithOldBadges() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        String user = "profile-1";
        when(jdbc.queryForObject(contains("FROM user_rewards"), eq(Integer.class), eq(user))).thenReturn(180);
        when(jdbc.query(contains("FROM user_badges"), org.mockito.ArgumentMatchers.<RowMapper<String>>any(), eq(user)))
                .thenReturn(List.of("Beige Icon", "Creative Stylist"));
        when(jdbc.query(contains("FROM participations p JOIN challenges c"), org.mockito.ArgumentMatchers.<RowMapper<UserBenefitsResponse.BasketCoupon>>any(), eq(user)))
                .thenReturn(List.of());
        when(jdbc.query(contains("FROM user_promo_coupons"), org.mockito.ArgumentMatchers.<RowMapper<PromoCouponResponse>>any(), eq(user)))
                .thenReturn(List.of());
        var benefits = new ChallengeService(jdbc, mock(GeminiChallengeValidator.class)).benefits(user);
        assertTrue(benefits.privileges().isEmpty());
        assertTrue(benefits.basketCoupons().isEmpty());
        assertNull(benefits.partnerCouponCode());
        assertEquals(0, benefits.partnerDiscountPercent());
    }
}
