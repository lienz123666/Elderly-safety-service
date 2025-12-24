import type { DefineComponent } from 'vue';

declare module 'vue' {
  export interface GlobalComponents {
    'video-rtc': DefineComponent<Record<string, never>, Record<string, never>, unknown>;
  }
}

export {};
