export const EARNING_METHODS = ['VISIT', 'DOLLAR'] as const;
export type EarningMethod = (typeof EARNING_METHODS)[number];

export const EARNING_POINTS_MIN = 1;
export const EARNING_POINTS_MAX = 1000;
export const REWARD_NAME_MAX_LENGTH = 80;
export const REWARD_DESCRIPTION_MAX_LENGTH = 255;
export const REWARD_POINTS_COST_MIN = 1;
export const REWARD_POINTS_COST_MAX = 100000;

export interface EarningRule {
  method: EarningMethod;
  points: number;
  updatedAt: string;
}

export interface EarningRuleRequest {
  method: EarningMethod;
  points: number;
}

export interface Reward {
  rewardId: string;
  name: string;
  description: string | null;
  pointsCost: number;
  active: boolean;
}

export interface RewardRequest {
  name: string;
  description: string | null;
  pointsCost: number;
  active: boolean;
}
