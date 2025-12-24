import { http } from './http';

export interface HealthMetric {
  id?: number;
  elderId: number;
  metricTime: string;
  heart: number;
  breath: number;
  move: number;
  activityContext?: string | null;
}

export const fetchRecentMetrics = async (elderId: number, seconds: number) => {
  const { data } = await http.get('/metrics/recent', {
    params: { elderId, seconds }
  });
  return data;
};
