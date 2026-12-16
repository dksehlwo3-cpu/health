import { Capacitor } from '@capacitor/core';
import { Preferences } from '@capacitor/preferences';

const KEY = 'sanggi_health_v3';

/** 폰에서는 앱 전용 저장소(SharedPreferences), 브라우저에서는 localStorage */
export const Storage = {
  async load(): Promise<string | null> {
    try {
      if (Capacitor.isNativePlatform()) return (await Preferences.get({ key: KEY })).value;
      return localStorage.getItem(KEY);
    } catch { return null; }
  },
  async save(v: string) {
    try {
      if (Capacitor.isNativePlatform()) await Preferences.set({ key: KEY, value: v });
      else localStorage.setItem(KEY, v);
    } catch { /* 저장 실패는 다음 저장에서 재시도 */ }
  }
};
