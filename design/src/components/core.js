// 공통 도구: HTML 이스케이프, 아이콘, 우선순위 단계.
// 컴포넌트 함수는 전부 "HTML 문자열"을 돌려준다. 서버(kotlinx.html)와 앱(Compose)은 이 마크업·클래스를 그대로 따라 만든다.

export const esc = (v) =>
  String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

export const cx = (...parts) => parts.filter(Boolean).join(' ');

/** 우선순위 5단계. 숫자가 클수록 중요. */
export const LEVELS = [
  { level: 1, label: '언젠가' },
  { level: 2, label: '낮음' },
  { level: 3, label: '보통' },
  { level: 4, label: '높음' },
  { level: 5, label: '최우선' },
];

export const levelLabel = (level) => LEVELS.find((l) => l.level === Number(level))?.label ?? '보통';
export const levelClass = (level) => `td-l${Math.min(5, Math.max(1, Number(level) || 3))}`;

/** 가챠 시안의 등급 이름. 우선순위 라벨과 함께 쓴다. */
export const RARITY = { 1: '일반', 2: '고급', 3: '희귀', 4: '영웅', 5: '전설' };

// 24px 선 아이콘. 굵기 2, 둥근 끝. 필요한 것만 직접 그렸다.
const PATHS = {
  ticket: '<path d="M4 6h16a1 1 0 0 1 1 1v3a2 2 0 0 0 0 4v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-3a2 2 0 0 0 0-4V7a1 1 0 0 1 1-1z"/><path d="M9 6.5v2M9 11v2M9 15.5v2"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  clock: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/>',
  next: '<path d="M5 12h13M13 6l6 6-6 6"/>',
  edit: '<path d="M4 20h4L19 9l-4-4L4 16v4z"/><path d="M13.5 6.5l4 4"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  list: '<path d="M9 6h11M9 12h11M9 18h11"/><path d="M4.5 6h.01M4.5 12h.01M4.5 18h.01"/>',
  settings: '<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>',
  bot: '<rect x="4.5" y="8" width="15" height="11" rx="3"/><path d="M12 4v4M9.5 13h.01M14.5 13h.01M2.5 12.5v2M21.5 12.5v2"/>',
  calendar: '<rect x="4" y="5" width="16" height="15" rx="2"/><path d="M4 10h16M8.5 3v4M15.5 3v4"/>',
  flag: '<path d="M5.5 21V4.5"/><path d="M5.5 4.5H17l-2 4 2 4H5.5"/>',
  timer: '<circle cx="12" cy="13.5" r="7.5"/><path d="M10 2.5h4M12 13.5l3-3"/>',
  x: '<path d="M6.5 6.5l11 11M17.5 6.5l-11 11"/>',
  chevron: '<path d="M6 9.5l6 6 6-6"/>',
  logout: '<path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 16.5L14.5 12 10 7.5M14.5 12H4"/>',
  help: '<circle cx="12" cy="12" r="8.5"/><path d="M9.6 9.4a2.5 2.5 0 1 1 3.4 2.4c-.6.3-1 .8-1 1.5v.4M12 16.8h.01"/>',
  phone: '<rect x="7" y="3" width="10" height="18" rx="2.5"/><path d="M11 17.5h2"/>',
  globe: '<circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17M12 3.5c2.4 2.6 3.5 5.4 3.5 8.5s-1.1 5.9-3.5 8.5c-2.4-2.6-3.5-5.4-3.5-8.5S9.6 6.1 12 3.5z"/>',
  stop: '<circle cx="12" cy="12" r="8.5"/><path d="M8.5 12h7"/>',
  inbox: '<path d="M4 13.5l2.4-7.2A2 2 0 0 1 8.3 5h7.4a2 2 0 0 1 1.9 1.3l2.4 7.2V18a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z"/><path d="M4 13.5h4.5l1.5 2h4l1.5-2H20"/>',
  info: '<circle cx="12" cy="12" r="8.5"/><path d="M12 11v5M12 8h.01"/>',
  alert: '<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17h.01"/>',
  gacha: '<circle cx="12" cy="8.5" r="5.5"/><path d="M6 13.5h12v6.5a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1z"/><path d="M14 17.5h2"/><circle cx="10" cy="8" r="1.2"/>',
  reroll: '<path d="M19.5 12a7.5 7.5 0 0 1-13.1 5M4.5 12a7.5 7.5 0 0 1 13.1-5"/><path d="M17.6 3.5V7h-3.5M6.4 20.5V17h3.5"/>',
};

export const ICON_NAMES = Object.keys(PATHS);

export const icon = (name, extra = '') =>
  `<svg class="${cx('td-icon', extra)}" viewBox="0 0 24 24" aria-hidden="true">${PATHS[name] ?? ''}</svg>`;
