import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.sanggi.health',
  appName: '상기s 헬스',
  webDir: 'dist',
  android: { backgroundColor: '#0d0f12' },
  plugins: {
    LocalNotifications: { iconColor: '#D4FF3A' }
  }
};
export default config;
