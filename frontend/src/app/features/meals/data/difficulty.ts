import { Difficulty } from './recipe-api';

export const DIFFICULTY_LABELS: Readonly<Record<Difficulty, string>> = {
  LOW: 'Snadný',
  MEDIUM: 'Střední',
  HIGH: 'Náročný',
};
