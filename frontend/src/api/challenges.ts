/** Glow Challenges (gRPC + PostgreSQL) via le Gateway : /api/v1/challenges/**. */
import { json, request } from "./http";

export type RemoteChallenge = {
  challengeId: string;
  title: string;
  description: string;
  category: string;
  target: number;
  pointsReward: number;
  startDate: string;
  endDate: string;
  badgeName: string;
  currentProgress: number;
  joined: boolean;
};
export type Participation = {
  success: boolean;
  message: string;
  currentProgress: number;
  completed: boolean;
  pointsAwarded: number;
  badgeUnlocked: string;
};
export type Rewards = { userId: string; totalPoints: number; badges: string[] };

export const listChallenges = (userId: string) =>
  request<RemoteChallenge[]>(`/api/v1/challenges?userId=${encodeURIComponent(userId)}`);
export const joinChallenge = (challengeId: string, userId: string) =>
  request<Participation>(`/api/v1/challenges/${encodeURIComponent(challengeId)}/join`, {
    method: "POST",
    body: json({ userId }),
  });
export const submitProgress = (challengeId: string, userId: string, proofNote = "") =>
  request<Participation>(`/api/v1/challenges/${encodeURIComponent(challengeId)}/progress`, {
    method: "POST",
    body: json({ userId, progressIncrement: 1, proofNote }),
  });
export const getRewards = (userId: string) =>
  request<Rewards>(`/api/v1/challenges/rewards/${encodeURIComponent(userId)}`);
