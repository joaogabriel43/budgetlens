export type InsightType = 'TREND' | 'ALERT' | 'POSITIVE' | 'INFO';

export interface InsightResponse {
  id: string;
  type: string;
  content: string;
  period: string;
  createdAt: string;
}
