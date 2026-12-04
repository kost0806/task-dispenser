// 화면 뼈대(앱 바, 떠 있는 탭 막대, 캡슐 넣기), 안내, 기기 줄.
// DESIGN.md: 탭 막대는 콘텐츠 위에 떠 있고, 탭마다 글자가 있다. 캡슐 넣기는 색을 채우지 않는다(주 버튼은 화면에 하나).
import { esc, cx, icon } from './core.js';
import { Button } from './controls.js';

export function AppBar({ title, sub, action = '' } = {}) {
  return `<header class="td-appbar"><div><h1 class="td-appbar__title">${esc(title)}</h1>${sub ? `<p class="td-appbar__sub">${esc(sub)}</p>` : ''}</div>${action}</header>`;
}

const APP_TABS = [
  { key: 'now', label: '뽑기', icon: 'gacha' },
  { key: 'list', label: '목록', icon: 'list' },
  { key: 'settings', label: '설정', icon: 'settings' },
];

/** 떠 있는 탭 막대: 탭 3개, 아이콘 + 글자. */
export function BottomNav({ active = 'now' } = {}) {
  return `<nav class="td-tabbar" aria-label="메뉴">${APP_TABS.map(
    (t) => `<a class="td-tabbar__item" href="#" ${t.key === active ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`,
  ).join('')}</nav>`;
}

/** 캡슐 넣기: 탭 막대 바로 위 오른쪽에 뜨는 테두리 버튼. 색은 채우지 않는다. */
export function Fab({ label = '캡슐 넣기' } = {}) {
  return `<button class="td-dock__add" type="button">${icon('plus')}<span>${esc(label)}</span></button>`;
}

/**
 * 화면 아래 떠 있는 것들: 탭 막대 + 그 바로 위 오른쪽의 캡슐 넣기. add=false 면 탭 막대만.
 * 탭 막대는 늘 폭을 다 쓰므로 캡슐 넣기가 없는 화면(설정)으로 가도 탭 자리와 크기가 그대로다.
 */
export function AppDock({ active = 'now', add = true } = {}) {
  return `<div class="td-dock">${add ? Fab() : ''}${BottomNav({ active })}</div>`;
}

const NOTICE_ICON = { info: 'info', success: 'check', danger: 'alert', review: 'bot' };

/** 안내: 상자 없이 아이콘 + 한 줄. 문구는 무슨 일이 있었는지 + 어떻게 하면 되는지. */
export function Notice({ tone = 'info', text, linkLabel } = {}) {
  return `<div class="${cx('td-notice', tone === 'danger' && 'td-notice--danger')}" role="${tone === 'danger' ? 'alert' : 'status'}">${icon(NOTICE_ICON[tone])}<p>${esc(text)}${linkLabel ? ` <a href="#">${esc(linkLabel)}</a>` : ''}</p></div>`;
}

/** 연결된 기기 한 줄. */
export function DeviceRow({ name, kind = 'web', lastUsed, since, current = false } = {}) {
  return `<li class="td-device">
  <span class="td-device__icon">${icon(kind === 'api' ? 'phone' : 'globe')}</span>
  <div><p class="td-device__name">${esc(name)}${current ? '<span class="td-pill td-pill--now">지금 이 기기</span>' : ''}</p><p class="td-device__meta">${kind === 'api' ? '앱' : '웹'} · 마지막 사용 ${esc(lastUsed)} · 연결 ${esc(since)}</p></div>
  ${Button({ label: '연결 끊기', variant: 'secondary', size: 'sm' })}
</li>`;
}
