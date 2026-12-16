import { Capacitor, registerPlugin } from '@capacitor/core';
import { Browser } from '@capacitor/browser';
import type { OcrLine } from '../domain/ocr';

/** 안드로이드 네이티브: 폰 캘린더 · 사진 글자 인식(ML Kit, 인터넷 없이 폰 안에서) */
interface SanggiPlugin {
  calendars(): Promise<{ granted: boolean; list: { id: string; name: string; account: string; color: number }[] }>;
  insertEvent(o: { calendarId: string; date: string; title: string; description: string }): Promise<{ eventId: string }>;
  deleteEvent(o: { eventId: string }): Promise<void>;
  ocr(o: { image: string }): Promise<{ lines: OcrLine[] }>;
}
const Native = registerPlugin<SanggiPlugin>('Sanggi');
export const isNative = Capacitor.isNativePlatform();

export const Calendar = {
  /** 권한을 요청하고 캘린더 목록을 돌려줌 */
  async list() {
    if (!isNative) return { granted: false, list: [] as { id: string; name: string; account: string; color: number }[] };
    try { return await Native.calendars(); } catch { return { granted: false, list: [] }; }
  },
  async insert(calendarId: string, date: string, title: string, description: string): Promise<string | null> {
    if (!isNative || !calendarId) return null;
    try { return (await Native.insertEvent({ calendarId, date, title, description })).eventId || null; } catch { return null; }
  },
  async remove(eventId: string) { if (isNative) await Native.deleteEvent({ eventId }).catch(() => {}); }
};

export async function readText(dataUrl: string): Promise<OcrLine[] | null> {
  if (!isNative) return null;
  try { return (await Native.ocr({ image: dataUrl.split(',')[1] ?? dataUrl })).lines; } catch { return null; }
}

/** 앱 안에서 열고 X로 닫으면 바로 돌아옴 */
export function openUrl(url: string) {
  if (isNative) Browser.open({ url, toolbarColor: '#0d0f12' }).catch(() => window.open(url, '_blank'));
  else window.open(url, '_blank');
}

/** 사진 고르기 → 긴 변 1800px로 줄인 JPEG dataURL */
export function pickImage(): Promise<string | null> {
  return new Promise(resolve => {
    const inp = document.createElement('input');
    inp.type = 'file'; inp.accept = 'image/*';
    inp.onchange = () => {
      const f = inp.files?.[0]; if (!f) { resolve(null); return; }
      const img = new Image();
      img.onload = () => {
        const k = Math.min(1, 1800 / Math.max(img.width, img.height));
        const c = document.createElement('canvas');
        c.width = Math.round(img.width * k); c.height = Math.round(img.height * k);
        c.getContext('2d')!.drawImage(img, 0, 0, c.width, c.height);
        URL.revokeObjectURL(img.src);
        resolve(c.toDataURL('image/jpeg', 0.9));
      };
      img.onerror = () => resolve(null);
      img.src = URL.createObjectURL(f);
    };
    inp.click();
  });
}
