import { defineStore } from 'pinia';
import type { HealthMetric } from '../api/metrics';
import type { HealthAlert } from '../api/alerts';

interface MonitoringState {
  metrics: HealthMetric[];
  alerts: HealthAlert[];
  latestMetric?: HealthMetric;
  newAlertCount: number;
}

export const useMonitoringStore = defineStore('monitoring', {
  state: (): MonitoringState => ({
    metrics: [],
    alerts: [],
    latestMetric: undefined,
    newAlertCount: 0
  }),
  actions: {
    setMetrics(metrics: HealthMetric[]) {
      this.metrics = metrics;
      this.latestMetric = metrics[metrics.length - 1];
    },
    appendMetric(metric: HealthMetric, max = 120) {
      this.metrics.push(metric);
      if (this.metrics.length > max) {
        this.metrics.splice(0, this.metrics.length - max);
      }
      this.latestMetric = metric;
    },
    setAlerts(alerts: HealthAlert[]) {
      this.alerts = alerts;
    },
    setNewAlertCount(count: number) {
      this.newAlertCount = count;
    }
  }
});
