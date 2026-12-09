/**
 * Glow Challenges : présentation des défis et coupons de réduction.
 * Les défis, la progression et les points proviennent du Glow Challenges Service.
 */
export type Challenge = {
  id: string;
  title: string;
  description: string;
  category: "Style" | "Beauté" | "Inspiration";
  points: number;
  goal: number;
  unit: string;
  icon: string;
  deadline: string;
  accent: "rose" | "lilac" | "sage";
};

export type ChallengeProgress = {
  challengeId: string;
  progress: number;
  joined: boolean;
  completedAt?: string;
};

export const weeklyChallenges: Challenge[] = [
  {
    id: "capsule-neutre",
    title: "Capsule trois nuances",
    description: "Imagine un look modeste harmonieux autour de trois tons neutres.",
    category: "Style",
    points: 40,
    goal: 1,
    unit: "look imaginé",
    icon: "hanger",
    deadline: "Dimanche · 23:59",
    accent: "rose",
  },
  {
    id: "routine-douce",
    title: "Cinq jours de douceur",
    description: "Coche un rituel beauté simple pendant cinq jours.",
    category: "Beauté",
    points: 60,
    goal: 5,
    unit: "jours",
    icon: "drop",
    deadline: "Dimanche · 23:59",
    accent: "sage",
  },
  {
    id: "inspiration-semaine",
    title: "Mon trio d’inspiration",
    description: "Compose une mini sélection de trois inspirations qui te ressemblent.",
    category: "Inspiration",
    points: 80,
    goal: 3,
    unit: "inspirations",
    icon: "sparkles",
    deadline: "Dimanche · 23:59",
    accent: "lilac",
  },
];

export function joinChallenge(
  progress: ChallengeProgress[],
  challengeId: string,
): ChallengeProgress[] {
  if (!weeklyChallenges.some((challenge) => challenge.id === challengeId))
    throw new Error("Défi introuvable");
  if (progress.some((entry) => entry.challengeId === challengeId)) return progress;
  return [...progress, { challengeId, progress: 0, joined: true }];
}

export function advanceChallenge(
  progress: ChallengeProgress[],
  challengeId: string,
  completedAt = new Date().toISOString(),
): ChallengeProgress[] {
  const challenge = weeklyChallenges.find((item) => item.id === challengeId);
  if (!challenge) throw new Error("Défi introuvable");
  return progress.map((entry) => {
    if (entry.challengeId !== challengeId || entry.completedAt) return entry;
    const next = Math.min(challenge.goal, entry.progress + 1);
    return {
      ...entry,
      progress: next,
      completedAt: next === challenge.goal ? completedAt : undefined,
    };
  });
}

export function earnedChallengePoints(progress: ChallengeProgress[]): number {
  return progress.reduce((sum, entry) => {
    if (!entry.completedAt) return sum;
    return (
      sum + (weeklyChallenges.find((challenge) => challenge.id === entry.challengeId)?.points || 0)
    );
  }, 0);
}

/** Informational discount rate for a weekly challenge; codes always come from the API. */
export function challengeDiscountPercent(challengeId: string): number | null {
  if (challengeId.startsWith("beige-week-")) return 10;
  if (challengeId.startsWith("one-hijab-three-looks-")) return 20;
  if (challengeId.startsWith("budget-look-")) return 30;
  return null;
}
