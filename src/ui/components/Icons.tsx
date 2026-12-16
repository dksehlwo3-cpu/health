const P = (d: string, sw = 2) => () => (
  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={sw} strokeLinecap="round" strokeLinejoin="round"><path d={d} /></svg>
);
export const IcHome = P('M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z');
export const IcChart = P('M4 20V10M10 20V4M16 20v-7M22 20H2');
export const IcBody = P('M12 4a2 2 0 1 0 0-.01M7 9h10M12 9v5m0 0-3 7m3-7 3 7');
export const IcGear = P('M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z', 1.7);
export const IcCheck = P('M5 12.5 10 17.5 19 7', 3);
export const IcClose = P('M6 6l12 12M18 6 6 18');
export const IcChevL = P('M15 18l-6-6 6-6', 2.4);
export const IcChevR = P('M9 18l6-6-6-6', 2.4);
export const IcMore = P('M5 12h.01M12 12h.01M19 12h.01', 3.4);
export const IcPlay = P('M7 4.5v15l12-7.5z');
export const IcInfo = P('M12 16v-5M12 8h.01M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z');
export const IcSwap = P('M7 7h11l-3-3M17 17H6l3 3');
export const IcPlus = P('M12 5v14M5 12h14');
export const IcMinus = P('M5 12h14');
export const IcTrash = P('M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3');
export const IcUp = P('M12 19V5M6 11l6-6 6 6');
export const IcDown = P('M12 5v14M6 13l6 6 6-6');
