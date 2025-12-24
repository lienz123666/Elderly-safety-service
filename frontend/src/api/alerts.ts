import { http } from './http';

export interface HealthAlert {
  id: number;
  elderId: number;
  metricId?: number;
  alertTime: string;
  lastSeenTime?: string | null;
  alertType: string;
  severity: number;
  status: string;
  source: string;
  detailJson?: string;
  opBy?: string;
  opTime?: string;
  opNote?: string;
  hitCount?: number;
}

export interface AlertDetail {
  alert: HealthAlert;
  metrics: Array<{ metricTime: string; heart: number; breath: number; move: number; activityContext?: string }>;
  detail: unknown;
}

export const fetchAlerts = async (elderId: number, status: string, minSeverity: number, page: number, size: number) => {
  const { data } = await http.get('/alerts/list', {
    params: { elderId, status, minSeverity, page, size }
  });
  return data;
};

export const fetchAlertDetail = async (id: number, seconds = 120) => {
  const { data } = await http.get('/alerts/detail', {
    params: { id, seconds }
  });
  return data;
};

export const ackAlert = async (id: number, opBy: string) => {
  const { data } = await http.post('/alerts/ack', null, { params: { id, opBy } });
  return data;
};

export const resolveAlert = async (id: number, opBy: string) => {
  const { data } = await http.post('/alerts/resolve', null, { params: { id, opBy } });
  return data;
};

export const ignoreAlert = async (id: number, opBy: string, reason?: string) => {
  const { data } = await http.post('/alerts/ignore', null, { params: { id, opBy, reason } });
  return data;
};

export const ackAllAlerts = async (elderId: number, opBy: string) => {
  const { data } = await http.post('/alerts/ackAll', null, { params: { elderId, opBy } });
  return data;
};

export const fetchNewAlertCount = async (elderId: number) => {
  const { data } = await http.get('/alerts/countNew', { params: { elderId } });
  return data;
};
