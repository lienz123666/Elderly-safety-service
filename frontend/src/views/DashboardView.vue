<template>
  <div class="dashboard">
    <div class="page-title">老人智慧检测系统</div>

    <div class="flex-row">
      <div class="flex-column" style="flex: 2">
        <div class="card">
          <div class="card-title">实时生命体征</div>
          <div class="metric-grid">
            <div class="metric-item">
              <div class="metric-label">心率 (次/分钟)</div>
              <div class="metric-value">{{ latestMetric?.heart ?? '--' }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">呼吸频率 (次/分钟)</div>
              <div class="metric-value">{{ latestMetric?.breath ?? '--' }}</div>
            </div>
            <div class="metric-item">
              <div class="metric-label">体动指数</div>
              <div class="metric-value">{{ latestMetric?.move ?? '--' }}</div>
            </div>
          </div>
          <div style="margin-top: 12px; color: #8b97a8; font-size: 12px;">
            最近更新时间：{{ latestMetric?.metricTime ?? '--' }}
          </div>
        </div>

        <div class="card">
          <div class="card-title">实时数据流</div>
          <div class="metric-table">
            <el-table :data="metrics" height="280">
              <el-table-column prop="metricTime" label="时间" min-width="180" />
              <el-table-column prop="heart" label="心率" width="100" />
              <el-table-column prop="breath" label="呼吸" width="100" />
              <el-table-column prop="move" label="体动" width="100" />
              <el-table-column prop="activityContext" label="状态" min-width="120" />
            </el-table>
          </div>
        </div>
      </div>

      <div class="flex-column" style="flex: 1">
        <div class="card">
          <div class="card-title">视频监控</div>
          <div class="video-wrapper">
            <video-rtc
              :src="go2rtcStreamUrl"
              autoplay
              muted
              playsinline
              controls
            />
          </div>
        </div>

        <div class="card">
          <div class="card-title">告警摘要</div>
          <el-badge :value="newAlertCount" class="item">
            <el-statistic title="待处理告警" :value="newAlertCount" />
          </el-badge>
          <div style="margin-top: 12px; color: #8b97a8; font-size: 12px;">
            每 10 秒自动刷新告警统计
          </div>
          <div style="margin-top: 12px;">
            <el-button type="primary" @click="handleAckAll">一键确认</el-button>
          </div>
        </div>
      </div>
    </div>

    <div class="card" style="margin-top: 16px;">
      <div class="card-title" style="display: flex; justify-content: space-between; align-items: center;">
        <span>告警列表</span>
        <div class="alert-actions">
          <el-select v-model="statusFilter" placeholder="状态" size="small" style="width: 140px;">
            <el-option label="NEW" value="NEW" />
            <el-option label="ACKED" value="ACKED" />
            <el-option label="RESOLVED" value="RESOLVED" />
            <el-option label="IGNORED" value="IGNORED" />
          </el-select>
          <el-input-number v-model="minSeverity" :min="1" :max="3" size="small" />
          <el-button type="primary" size="small" @click="loadAlerts">刷新</el-button>
        </div>
      </div>

      <el-table :data="alerts" style="width: 100%" height="360">
        <el-table-column prop="alertType" label="告警类型" min-width="160" />
        <el-table-column prop="severity" label="级别" width="80">
          <template #default="scope">
            <el-tag :type="severityTag(scope.row.severity)">
              {{ scope.row.severity }}级
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" />
        <el-table-column prop="alertTime" label="首次发生" min-width="180" />
        <el-table-column prop="lastSeenTime" label="最后命中" min-width="180" />
        <el-table-column label="操作" width="260">
          <template #default="scope">
            <div class="alert-actions">
              <el-button size="small" @click="openDetail(scope.row)">详情</el-button>
              <el-button size="small" type="success" @click="handleAck(scope.row)">确认</el-button>
              <el-button size="small" type="warning" @click="handleResolve(scope.row)">解决</el-button>
              <el-button size="small" type="danger" @click="handleIgnore(scope.row)">忽略</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 12px; display: flex; justify-content: flex-end;">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="totalAlerts"
          :page-size="pageSize"
          :current-page="page"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <el-dialog v-model="detailVisible" width="720px" title="告警详情">
      <div v-if="alertDetail">
        <p>告警类型：{{ alertDetail.alert.alertType }}</p>
        <p>级别：{{ alertDetail.alert.severity }}级</p>
        <p>状态：{{ alertDetail.alert.status }}</p>
        <p>首次发生：{{ alertDetail.alert.alertTime }}</p>
        <p>最后命中：{{ alertDetail.alert.lastSeenTime }}</p>
        <div style="margin-top: 12px;">
          <div class="card-title">证据窗口数据</div>
          <el-table :data="alertDetail.metrics" height="200">
            <el-table-column prop="metricTime" label="时间" min-width="180" />
            <el-table-column prop="heart" label="心率" width="100" />
            <el-table-column prop="breath" label="呼吸" width="100" />
            <el-table-column prop="move" label="体动" width="100" />
          </el-table>
        </div>
        <div style="margin-top: 12px;">
          <div class="card-title">告警证据</div>
          <pre style="white-space: pre-wrap; color: #d6dbe3;">{{ formattedDetail }}</pre>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client/dist/sockjs';
import { fetchRecentMetrics } from '../api/metrics';
import {
  ackAlert,
  ackAllAlerts,
  fetchAlertDetail,
  fetchAlerts,
  fetchNewAlertCount,
  ignoreAlert,
  resolveAlert
} from '../api/alerts';
import { useMonitoringStore } from '../stores/monitoring';
import { elderId, go2rtcStreamUrl, wsBaseUrl } from '../utils/env';

const store = useMonitoringStore();
const page = ref(1);
const pageSize = ref(10);
const totalAlerts = ref(0);
const statusFilter = ref('NEW');
const minSeverity = ref(2);
const detailVisible = ref(false);
const alertDetail = ref<any>(null);

const metrics = computed(() => store.metrics);
const latestMetric = computed(() => store.latestMetric);
const alerts = computed(() => store.alerts);
const newAlertCount = computed(() => store.newAlertCount);

let stompClient: Client | null = null;
let countTimer: number | null = null;

const unwrap = (result: any) => {
  if (result && typeof result === 'object' && 'code' in result) {
    if (result.code !== 200) {
      throw new Error(result.message || '请求失败');
    }
    return result.data;
  }
  return result;
};

const loadMetrics = async () => {
  const result = await fetchRecentMetrics(elderId, 120);
  const data = unwrap(result);
  store.setMetrics(data || []);
};

const loadAlerts = async () => {
  const result = await fetchAlerts(elderId, statusFilter.value, minSeverity.value, page.value, pageSize.value);
  const data = unwrap(result);
  store.setAlerts(data?.records ?? []);
  totalAlerts.value = data?.total ?? 0;
};

const refreshCount = async () => {
  const result = await fetchNewAlertCount(elderId);
  const data = unwrap(result);
  store.setNewAlertCount(data ?? 0);
};

const connectWebSocket = () => {
  const baseUrl = wsBaseUrl || window.location.origin;
  stompClient = new Client({
    webSocketFactory: () => new SockJS(`${baseUrl}/ws`),
    reconnectDelay: 5000
  });

  stompClient.onConnect = () => {
    stompClient?.subscribe(`/topic/elder/${elderId}/metrics`, (message) => {
      try {
        const parsed = JSON.parse(message.body);
        if (parsed) {
          store.appendMetric({
            elderId,
            metricTime: parsed.metricTime,
            heart: parsed.heart,
            breath: parsed.breath,
            move: parsed.move,
            activityContext: parsed.activityContext
          });
        }
      } catch (error) {
        console.error('解析WS消息失败', error);
      }
    });
  };

  stompClient.activate();
};

const severityTag = (severity: number) => {
  if (severity >= 3) return 'danger';
  if (severity === 2) return 'warning';
  return 'info';
};

const handlePageChange = (value: number) => {
  page.value = value;
  loadAlerts();
};

const handleAck = async (row: any) => {
  await ackAlert(row.id, 'ui');
  ElMessage.success('已确认告警');
  await loadAlerts();
  await refreshCount();
};

const handleResolve = async (row: any) => {
  await resolveAlert(row.id, 'ui');
  ElMessage.success('已解决告警');
  await loadAlerts();
  await refreshCount();
};

const handleIgnore = async (row: any) => {
  const result = await ElMessageBox.prompt('请输入忽略原因', '忽略告警', {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    inputPlaceholder: '误报/已处理'
  }).catch(() => null);

  if (!result) return;

  await ignoreAlert(row.id, 'ui', result.value);
  ElMessage.success('已忽略告警');
  await loadAlerts();
  await refreshCount();
};

const handleAckAll = async () => {
  await ackAllAlerts(elderId, 'ui');
  ElMessage.success('已确认全部告警');
  await loadAlerts();
  await refreshCount();
};

const openDetail = async (row: any) => {
  const result = await fetchAlertDetail(row.id, 120);
  alertDetail.value = unwrap(result);
  detailVisible.value = true;
};

const formattedDetail = computed(() => {
  if (!alertDetail.value?.detail) return '';
  return JSON.stringify(alertDetail.value.detail, null, 2);
});

onMounted(async () => {
  await loadMetrics();
  await loadAlerts();
  await refreshCount();
  connectWebSocket();
  countTimer = window.setInterval(refreshCount, 10000);
});

onBeforeUnmount(() => {
  if (stompClient) {
    stompClient.deactivate();
  }
  if (countTimer) {
    window.clearInterval(countTimer);
  }
});
</script>
