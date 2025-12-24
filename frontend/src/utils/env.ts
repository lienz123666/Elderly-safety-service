const getEnv = (key: string, fallback?: string) => {
  const value = import.meta.env[key] as string | undefined;
  return value ?? fallback ?? '';
};

export const apiBaseUrl = getEnv('VITE_API_BASE_URL');
export const wsBaseUrl = getEnv('VITE_WS_BASE_URL');
export const elderId = Number(getEnv('VITE_ELDER_ID', '1'));
export const go2rtcStreamUrl = getEnv(
  'VITE_GO2RTC_STREAM_URL',
  'http://120.26.87.141:1984/api/webrtc?src=yolo_live'
);
