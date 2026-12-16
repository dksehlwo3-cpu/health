import { Capacitor, registerPlugin, type PluginListenerHandle } from '@capacitor/core';
import { LocalNotifications } from '@capacitor/local-notifications';
import type { AlertMode, AlertRoute } from '../domain/types';

export interface TimerSync {
  workoutStart: number; title: string; restEndAt: number; restTotal: number; label: string; next: string;
  mode: AlertMode; volume: number; preBeep: boolean; keepAwake: boolean;
  route: AlertRoute; voice: string; rate: number; pitch: number; pipTitle: string; pipLine: string;
}
export interface VoiceOpt { mode: AlertMode; volume: number; route: AlertRoute; voice: string; rate: number; pitch: number }
export interface Voice { name: string; network: boolean; quality: number }
export interface AlarmHealth { notifications: boolean; battery: boolean; exact: boolean; native: boolean }

/** 안드로이드 네이티브 모듈: 포그라운드 서비스 + 이어폰 알림음/음성 + 진동 + 화면 켜짐 */
interface RestTimerPlugin {
  sync(o: TimerSync): Promise<void>;
  stop(): Promise<void>;
  test(o: VoiceOpt & { text: string }): Promise<void>;
  testBackground(o: VoiceOpt & { seconds: number; text: string }): Promise<void>;
  voices(): Promise<{ voices: Voice[]; engine: string }>;
  health(): Promise<AlarmHealth>;
  fixBattery(): Promise<void>;
  openTtsSettings(): Promise<void>;
  addListener(ev: 'restChanged', fn: (e: { restEndAt: number }) => void): Promise<PluginListenerHandle>;
  addListener(ev: 'pipAction', fn: (e: { action: string }) => void): Promise<PluginListenerHandle>;
  addListener(ev: 'pipMode', fn: (e: { pip: boolean }) => void): Promise<PluginListenerHandle>;
}
const Native = registerPlugin<RestTimerPlugin>('RestTimer');
const isNative = Capacitor.isNativePlatform();

// ───────── 브라우저용 대체 (개발 · 미리보기) ─────────
let ctx: AudioContext | null = null;
let timers: ReturnType<typeof setTimeout>[] = [];
let wakeLock: { release(): Promise<void> } | null = null;

function beep(freq: number, ms: number, vol: number, at = 0) {
  try {
    ctx = ctx ?? new AudioContext();
    const o = ctx.createOscillator(), g = ctx.createGain(), t = ctx.currentTime + at;
    o.frequency.value = freq; o.connect(g); g.connect(ctx.destination);
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(vol * 0.6, t + 0.01);
    g.gain.exponentialRampToValueAtTime(0.0001, t + ms / 1000);
    o.start(t); o.stop(t + ms / 1000 + 0.02);
  } catch { /* 무시 */ }
}
function webFinish(mode: AlertMode, vol: number, text: string, rate = 0.85, pitch = 1.05) {
  navigator.vibrate?.([250, 120, 250, 120, 450]);
  if (mode === 'vibrate') return;
  beep(880, 160, vol); beep(880, 160, vol, 0.25); beep(1320, 380, vol, 0.5);
  if (mode === 'voice' && 'speechSynthesis' in window) {
    setTimeout(() => { const u = new SpeechSynthesisUtterance(text); u.lang = 'ko-KR'; u.volume = vol; u.rate = rate; u.pitch = pitch; speechSynthesis.speak(u); }, 950);
  }
}

export const RestTimer = {
  sync(o: TimerSync) {
    if (isNative) { Native.sync(o).catch(() => {}); return; }
    timers.forEach(clearTimeout); timers = [];
    if (o.keepAwake && !wakeLock && 'wakeLock' in navigator) {
      (navigator as unknown as { wakeLock: { request(t: string): Promise<{ release(): Promise<void> }> } }).wakeLock.request('screen').then(l => { wakeLock = l; }).catch(() => {});
    }
    const left = o.restEndAt - Date.now();
    if (o.restEndAt > 0 && left > 0) {
      if (o.preBeep && o.mode !== 'vibrate') for (const s of [3, 2, 1]) if (left - s * 1000 > 0) timers.push(setTimeout(() => beep(660, 90, o.volume * 0.7), left - s * 1000));
      timers.push(setTimeout(() => webFinish(o.mode, o.volume, o.next ? `휴식 끝! ${o.next}.` : '휴식 끝! 다음 세트 시작하세요.', o.rate, o.pitch), left));
    }
  },
  stopWorkout() {
    if (isNative) { Native.stop().catch(() => {}); return; }
    timers.forEach(clearTimeout); timers = [];
    wakeLock?.release().catch(() => {}); wakeLock = null;
  },
  test(o: VoiceOpt) {
    const text = '휴식 끝! 레그 프레스, 2세트, 60킬로.';
    if (isNative) { Native.test({ ...o, text }).catch(() => {}); return; }
    webFinish(o.mode, o.volume, text, o.rate, o.pitch);
  },
  /** 실전 테스트: 앱을 내리고 유튜브를 켜도 울리는지 */
  testBackground(o: VoiceOpt, seconds = 10) {
    const text = '테스트 성공! 휴식 알람이 잘 들려요.';
    if (isNative) { Native.testBackground({ ...o, seconds, text }).catch(() => {}); return; }
    setTimeout(() => webFinish(o.mode, o.volume, text, o.rate, o.pitch), seconds * 1000);
  },
  async voices(): Promise<{ voices: Voice[]; engine: string }> {
    if (isNative) { try { return await Native.voices(); } catch { return { voices: [], engine: '' }; } }
    const vs = 'speechSynthesis' in window ? speechSynthesis.getVoices().filter(v => v.lang.startsWith('ko')) : [];
    return { voices: vs.map(v => ({ name: v.name, network: !v.localService, quality: 300 })), engine: 'browser' };
  },
  async health(): Promise<AlarmHealth> {
    if (!isNative) return { notifications: true, battery: true, exact: true, native: false };
    try { return { ...(await Native.health()), native: true }; } catch { return { notifications: false, battery: false, exact: false, native: true }; }
  },
  fixBattery() { if (isNative) Native.fixBattery().catch(() => {}); },
  openTtsSettings() { if (isNative) Native.openTtsSettings().catch(() => {}); },
  onNativeChange(fn: (endAt: number) => void) {
    if (isNative) Native.addListener('restChanged', e => fn(e.restEndAt)).catch(() => {});
  },
  onPipAction(fn: (action: string) => void) {
    if (isNative) Native.addListener('pipAction', e => fn(e.action)).catch(() => {});
  },
  onPipMode(fn: (pip: boolean) => void) {
    if (isNative) Native.addListener('pipMode', e => fn(e.pip)).catch(() => {});
  },
  async scheduleReminder(on: boolean, hour: number, minute: number) {
    if (!isNative) return;
    try {
      await LocalNotifications.cancel({ notifications: [{ id: 9001 }] });
      if (!on) return;
      const perm = await LocalNotifications.requestPermissions();
      if (perm.display !== 'granted') return;
      await LocalNotifications.schedule({ notifications: [{
        id: 9001, title: '오늘 운동할 시간이에요 💪', body: '앱이 오늘 루틴과 시간을 정해뒀어요. 20분만 해도 출석!',
        schedule: { on: { hour, minute }, allowWhileIdle: true }
      }] });
    } catch { /* 권한 거부 등 */ }
  }
};
