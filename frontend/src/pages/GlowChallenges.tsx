import { useCallback, useEffect, useMemo, useState } from "react";
import Icon from "../Icon";
import {
  advanceChallenge,
  canUnlockReward,
  challengeBadges,
  challengeRewards,
  earnedChallengePoints,
  joinChallenge as joinLocalChallenge,
  unlockedBadgeIds,
  weeklyChallenges,
  type Challenge,
  type ChallengeProgress,
} from "../services/glowChallengesService";
import {
  getRewards,
  joinChallenge,
  listChallenges,
  submitProgress,
  type RemoteChallenge,
} from "../api/challenges";
import { load, save } from "../lib/session";
import { InfoNotice, FeatureHeading, LoadingState, StatusBadge } from "../components/SmartShared";
import { Box, Button, Panel, Progress, Text } from "../components/glow-ui";

type ViewChallenge = Challenge & { progress: number; joined: boolean; completed: boolean };

/** Présentation française des défis hebdomadaires générés par le Glow Challenges Service. */
const presentation: { prefix: string; title: string; description: string; unit: string; icon: string; accent: Challenge["accent"] }[] = [
  {
    prefix: "beige-week-",
    title: "Semaine en beige",
    description: "Compose et enregistre trois tenues beiges cette semaine.",
    unit: "tenues",
    icon: "hanger",
    accent: "rose",
  },
  {
    prefix: "one-hijab-three-looks-",
    title: "Un hijab, trois looks",
    description: "Porte un même hijab avec trois tenues différentes.",
    unit: "looks",
    icon: "flower",
    accent: "lilac",
  },
  {
    prefix: "budget-look-",
    title: "Défi petit budget",
    description: "Crée deux looks complets qui respectent ton budget.",
    unit: "looks",
    icon: "bag",
    accent: "sage",
  },
];
const categoryNames: Record<string, Challenge["category"]> = {
  STYLE: "Style",
  STYLING: "Inspiration",
  BUDGET: "Style",
  BEAUTY: "Beauté",
};

function deadline(endDate: string) {
  const date = new Date(`${endDate}T23:59:00`);
  if (Number.isNaN(date.getTime())) return "Fin de semaine";
  return `Jusqu’au ${date.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "short" })} · 23:59`;
}

function fromRemote(item: RemoteChallenge): ViewChallenge {
  const style = presentation.find((entry) => item.challengeId.startsWith(entry.prefix));
  return {
    id: item.challengeId,
    title: style?.title || item.title,
    description: style?.description || item.description,
    category: categoryNames[item.category] || "Inspiration",
    points: item.pointsReward,
    goal: item.target,
    unit: style?.unit || "étapes",
    icon: style?.icon || "sparkles",
    deadline: deadline(item.endDate),
    accent: style?.accent || "rose",
    progress: item.currentProgress,
    joined: item.joined,
    completed: item.currentProgress >= item.target,
  };
}

export default function GlowChallenges({ name, userId, active }: { name: string; userId: string; active: boolean }) {
  const [remote, setRemote] = useState<ViewChallenge[] | null>(null);
  const [remotePoints, setRemotePoints] = useState(0);
  const [offline, setOffline] = useState(false);
  const [pending, setPending] = useState<string | null>(null);
  const [progress, setProgress] = useState<ChallengeProgress[]>([]);
  const [claimed, setClaimed] = useState<string[]>(() => load("claimed-rewards", []));
  const [notice, setNotice] = useState("");

  const refresh = useCallback(async () => {
    try {
      const [items, rewards] = await Promise.all([listChallenges(userId), getRewards(userId)]);
      setRemote(items.map(fromRemote));
      setRemotePoints(rewards.totalPoints);
      setOffline(false);
    } catch {
      setOffline(true);
      setRemote((current) => current ?? []);
    }
  }, [userId]);
  useEffect(() => {
    if (active) void refresh();
  }, [active, refresh]);
  useEffect(() => save("claimed-rewards", claimed), [claimed]);

  const challenges: ViewChallenge[] = offline
    ? weeklyChallenges.map((challenge) => {
        const entry = progress.find((item) => item.challengeId === challenge.id);
        return {
          ...challenge,
          progress: entry?.progress || 0,
          joined: !!entry,
          completed: !!entry?.completedAt,
        };
      })
    : remote || [];
  const points = offline ? earnedChallengePoints(progress) : remotePoints;
  const badgeIds = unlockedBadgeIds(points);
  const completed = challenges.filter((challenge) => challenge.completed).length;
  const nextReward = challengeRewards.find((reward) => points < reward.points);
  const activeBadge = [...challengeBadges].reverse().find((badge) => points >= badge.points);
  const activity = useMemo(
    () => challenges.filter((challenge) => challenge.completed).map((challenge) => ({ challengeId: challenge.id, challenge })),
    [challenges],
  );

  async function participate(challengeId: string) {
    if (offline) {
      setProgress((current) => joinLocalChallenge(current, challengeId));
      setNotice("Défi ajouté à ta semaine.");
      return;
    }
    setPending(challengeId);
    try {
      const result = await joinChallenge(challengeId, userId);
      setNotice(result.success ? "Défi ajouté à ta semaine. À toi de jouer !" : result.message);
      await refresh();
    } catch {
      setNotice("Ta participation n’a pas pu être enregistrée. Réessaie dans un instant.");
    } finally {
      setPending(null);
    }
  }

  async function advance(challengeId: string) {
    const challenge = challenges.find((item) => item.id === challengeId)!;
    if (offline) {
      const willComplete = challenge.progress + 1 >= challenge.goal;
      setProgress((items) => advanceChallenge(items, challengeId));
      setNotice(willComplete ? `Défi terminé : +${challenge.points} points.` : "Progression enregistrée.");
      return;
    }
    setPending(challengeId);
    try {
      const result = await submitProgress(challengeId, userId);
      setNotice(
        !result.success
          ? result.message
          : result.completed && result.pointsAwarded
            ? `Défi terminé : +${result.pointsAwarded} points${result.badgeUnlocked ? ` et le badge « ${result.badgeUnlocked} »` : ""} !`
            : "Progression enregistrée.",
      );
      await refresh();
    } catch {
      setNotice("Ta progression n’a pas pu être enregistrée. Réessaie dans un instant.");
    } finally {
      setPending(null);
    }
  }

  function claimReward(rewardId: string) {
    if (!canUnlockReward(points, rewardId)) return;
    setClaimed((current) => (current.includes(rewardId) ? current : [...current, rewardId]));
    setNotice("Avantage activé sur ton espace.");
  }

  return (
    <Box className="smart-feature challenge-feature">
      <FeatureHeading
        eyebrow="GLOW CHALLENGES · CETTE SEMAINE"
        title={name ? `À toi de jouer, ${name}` : "À toi de jouer"}
        description="Relève des défis de style et de beauté, collectionne des badges et débloque des attentions virtuelles."
      >
        <StatusBadge tone="gold">
          <Icon name="trophy" size={14} />
          {points} points
        </StatusBadge>
      </FeatureHeading>

      {offline && (
        <InfoNotice>
          Le service des défis est momentanément injoignable : ta progression de la semaine est
          conservée sur cet appareil le temps qu’il revienne.
        </InfoNotice>
      )}

      {notice && (
        <Box className="challenge-notice" role="status">
          <Icon name="check" size={16} />
          <Text>{notice}</Text>
          <Button variant="plain" aria-label="Fermer" onClick={() => setNotice("")}>
            <Icon name="close" size={14} />
          </Button>
        </Box>
      )}

      <Box className="challenge-overview">
        <Panel className="challenge-score-card">
          <Box
            className="challenge-score-ring"
            style={{ "--score": `${Math.min(points, 180) / 1.8}%` } as React.CSSProperties}
          >
            <Box>
              <Text as="strong">{points}</Text>
              <Text as="span">POINTS</Text>
            </Box>
          </Box>
          <Box>
            <Text as="span" className="smart-kicker">
              TON ÉLAN DE LA SEMAINE
            </Text>
            <Text as="h2">{activeBadge ? activeBadge.title : "Ton aventure commence"}</Text>
            <Text className="smart-muted">
              {completed} défi{completed > 1 ? "s" : ""} terminé{completed > 1 ? "s" : ""}
              {nextReward
                ? ` · encore ${nextReward.points - points} points avant ${nextReward.title}`
                : " · toutes les récompenses sont accessibles"}
            </Text>
          </Box>
        </Panel>
        <Panel className="challenge-badge-preview">
          <Box className="smart-row spread">
            <Box>
              <Text as="span" className="smart-kicker">
                MES BADGES
              </Text>
              <Text as="h2">
                {badgeIds.length} / {challengeBadges.length} collectionnés
              </Text>
            </Box>
            <Box className="challenge-badge-stack">
              {challengeBadges.map((badge) => (
                <Box
                  key={badge.id}
                  className={`challenge-mini-badge ${badgeIds.includes(badge.id) ? "unlocked" : ""}`}
                  title={`${badge.title} · ${badge.points} points`}
                >
                  <Icon name={badge.icon} size={18} />
                </Box>
              ))}
            </Box>
          </Box>
          <Progress
            max={challengeBadges.length}
            value={badgeIds.length}
            aria-label="Progression des badges"
          />
          <Text className="smart-muted">
            Chaque palier atteint ajoute automatiquement son badge à ta collection.
          </Text>
        </Panel>
      </Box>

      <Box className="smart-section-heading">
        <Text as="span" className="smart-kicker">
          SÉLECTION HEBDOMADAIRE
        </Text>
        <Text as="h2">Trois façons de révéler ton style</Text>
        <Text>Participe à ton rythme. Chaque étape accomplie fait avancer ton objectif.</Text>
      </Box>
      {remote === null && !offline && <LoadingState message="Chargement des défis de la semaine…" />}

      <Box className="challenge-grid">
        {challenges.map((challenge) => {
          const isComplete = challenge.completed;
          const value = challenge.progress;
          return (
            <Panel key={challenge.id} className={`challenge-card accent-${challenge.accent}`}>
              <Box className="challenge-card-top">
                <Box className="smart-icon-tile">
                  <Icon name={challenge.icon} size={22} />
                </Box>
                <StatusBadge tone={challenge.accent}>+{challenge.points} points</StatusBadge>
              </Box>
              <Text as="span" className="smart-kicker">
                {challenge.category}
              </Text>
              <Text as="h3">{challenge.title}</Text>
              <Text>{challenge.description}</Text>
              <Box className="challenge-deadline">
                <Icon name="calendar" size={14} />
                <Text as="span">{challenge.deadline}</Text>
              </Box>
              <Box className="challenge-progress-copy">
                <Text as="strong">
                  {value} / {challenge.goal}
                </Text>
                <Text as="span">{challenge.unit}</Text>
              </Box>
              <Progress max={challenge.goal} value={value} aria-label={challenge.title} />
              {!challenge.joined ? (
                <Button
                  variant="primary"
                  className="full"
                  disabled={pending === challenge.id}
                  onClick={() => void participate(challenge.id)}
                >
                  Participer au défi
                  <Icon name="arrow" size={14} />
                </Button>
              ) : isComplete ? (
                <Button variant="soft" className="full" disabled>
                  <Icon name="check" size={15} />
                  Défi accompli
                </Button>
              ) : (
                <Button
                  variant="outline"
                  className="full"
                  disabled={pending === challenge.id}
                  onClick={() => void advance(challenge.id)}
                >
                  <Icon name="plus" size={14} />
                  Ajouter une progression
                </Button>
              )}
            </Panel>
          );
        })}
      </Box>

      <Box className="smart-section-heading challenge-reward-heading">
        <Text as="span" className="smart-kicker">
          LA BOUTIQUE DES ATTENTIONS
        </Text>
        <Text as="h2">Tes points ouvrent de nouveaux détails</Text>
        <Text>Les points ne sont pas dépensés : atteindre un palier suffit pour l’activer.</Text>
      </Box>

      <Box className="challenge-reward-grid">
        {challengeRewards.map((reward) => {
          const unlocked = canUnlockReward(points, reward.id);
          const isClaimed = claimed.includes(reward.id);
          return (
            <Panel key={reward.id} className={`challenge-reward ${unlocked ? "available" : ""}`}>
              <Box className="challenge-reward-icon">
                <Icon name={unlocked ? reward.icon : "lock"} size={23} />
              </Box>
              <Box className="challenge-reward-copy">
                <Text as="span" className="smart-kicker">
                  {reward.kind}
                </Text>
                <Text as="h3">{reward.title}</Text>
                <Text>{reward.description}</Text>
              </Box>
              <Box className="challenge-reward-action">
                <Text as="strong">{reward.points} pts</Text>
                <Button
                  variant={unlocked ? "soft" : "plain"}
                  disabled={!unlocked || isClaimed}
                  onClick={() => claimReward(reward.id)}
                >
                  {isClaimed
                    ? "Activé"
                    : unlocked
                      ? "Activer"
                      : `${reward.points - points} pts restants`}
                </Button>
              </Box>
            </Panel>
          );
        })}
      </Box>

      <Box className="challenge-bottom-grid">
        <Panel>
          <Box className="smart-section-title">
            <Box as="span">
              <Icon name="trophy" size={17} />
            </Box>
            <Box>
              <Text as="h2">Ma collection de badges</Text>
              <Text>Une petite trace de chaque étape accomplie.</Text>
            </Box>
          </Box>
          <Box className="challenge-badge-list">
            {challengeBadges.map((badge) => {
              const unlocked = badgeIds.includes(badge.id);
              return (
                <Box key={badge.id} className={unlocked ? "unlocked" : ""}>
                  <Box className="challenge-badge-medal">
                    <Icon name={unlocked ? badge.icon : "lock"} size={21} />
                  </Box>
                  <Text as="strong">{badge.title}</Text>
                  <Text as="span">{unlocked ? "Collectionné" : `${badge.points} points`}</Text>
                </Box>
              );
            })}
          </Box>
        </Panel>
        <Panel>
          <Box className="smart-section-title">
            <Box as="span">
              <Icon name="history" size={17} />
            </Box>
            <Box>
              <Text as="h2">Mes derniers défis</Text>
              <Text>Tes défis accomplis cette semaine.</Text>
            </Box>
          </Box>
          {activity.length ? (
            <Box className="challenge-activity">
              {activity.map((item) => (
                <Box key={item.challengeId}>
                  <Box className="smart-icon-tile small">
                    <Icon name="check" size={14} />
                  </Box>
                  <Box>
                    <Text as="strong">{item.challenge.title}</Text>
                    <Text as="span">Terminé · +{item.challenge.points} points</Text>
                  </Box>
                </Box>
              ))}
            </Box>
          ) : (
            <Box className="challenge-empty-history">
              <Icon name="sparkles" size={25} />
              <Text as="strong">Ton premier succès apparaîtra ici</Text>
              <Text>Choisis un défi et ajoute ta progression pour commencer.</Text>
            </Box>
          )}
        </Panel>
      </Box>
    </Box>
  );
}
