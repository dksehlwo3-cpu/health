import { useEffect, useRef, useState } from 'react';
import { App as CapApp } from '@capacitor/app';
import { Capacitor } from '@capacitor/core';
import { completeNextSet, restFromNative, useLoaded, useStore, useToast } from '../domain/store';
import { RestTimer } from '../native/restTimer';
import { IcBody, IcChart, IcGear, IcHome } from './components/Icons';
import { Home } from './screens/Home';
import { Onboarding } from './screens/Onboarding';
import { PipView, Workout } from './screens/Workout';
import { History } from './screens/History';
import { Body } from './screens/Body';
import { Settings } from './screens/Settings';

type Tab = 'home' | 'history' | 'body' | 'settings';

export function App() {
  const loaded = useLoaded();
  const onboarded = useStore(s => s.onboarded);
  const active = useStore(s => !!s.active);
  const [tab, setTab] = useState<Tab>('home');
  const [showWo, setShowWo] = useState(false);
  const t = useToast();
  const [toastOn, setToastOn] = useState(false);

  const [pip, setPip] = useState(false);
  const [small, setSmall] = useState(() => window.innerHeight < 320 && window.innerWidth < 420);
  useEffect(() => {
    RestTimer.onNativeChange(restFromNative);
    RestTimer.onPipAction(a => { if (a === 'done') completeNextSet(); });
    RestTimer.onPipMode(setPip);
    const r = () => setSmall(window.innerHeight < 320 && window.innerWidth < 420);
    window.addEventListener('resize', r);
    return () => window.removeEventListener('resize', r);
  }, []);
  // 안드로이드 뒤로가기: 운동 화면이면 내리기, 다른 탭이면 홈, 홈이면 앱 내리기(운동 타이머는 계속)
  const nav = useRef({ showWo, tab });
  nav.current = { showWo, tab };
  useEffect(() => {
    if (!Capacitor.isNativePlatform()) return;
    const h = CapApp.addListener('backButton', () => {
      if (document.querySelector('.sheet-bg')) { (document.querySelector('.sheet-bg') as HTMLElement).click(); return; }
      if (nav.current.showWo) { setShowWo(false); return; }
      if (nav.current.tab !== 'home') { setTab('home'); return; }
      CapApp.minimizeApp();
    });
    return () => { h.then(x => x.remove()); };
  }, []);
  useEffect(() => { if (loaded && active) setShowWo(true); }, [loaded]); // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { if (!t) return; setToastOn(true); const i = setTimeout(() => setToastOn(false), 2600); return () => clearTimeout(i); }, [t]);

  if (!loaded) return null;
  if (!onboarded) return <div className="app"><Onboarding /></div>;
  if ((pip || small) && active) return <PipView />;

  const tabs: [Tab, string, () => JSX.Element][] = [['home', '홈', IcHome], ['history', '기록', IcChart], ['body', '몸', IcBody], ['settings', '설정', IcGear]];
  return (
    <div className="app">
      {tab === 'home' && <Home openWorkout={() => setShowWo(true)} goBody={() => setTab('body')} />}
      {tab === 'history' && <History />}
      {tab === 'body' && <Body />}
      {tab === 'settings' && <Settings />}
      <nav className="nav">
        {active && !showWo && <button className="live" onClick={() => setShowWo(true)}>● 운동 중 · 눌러서 돌아가기</button>}
        {tabs.map(([k, label, Ic]) => (
          <button key={k} className={tab === k ? 'on' : ''} onClick={() => setTab(k)}><Ic />{label}</button>
        ))}
      </nav>
      {(showWo) && <Workout onMinimize={() => setShowWo(false)} onDone={() => { setShowWo(false); setTab('home'); window.scrollTo(0, 0); }} />}
      {toastOn && t && <div className="toast">{t.text}</div>}
    </div>
  );
}
