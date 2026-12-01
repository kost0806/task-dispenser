// 화면 뼈대(앱 바, 하단 탭, 웹 상단 메뉴, 넣기 버튼), 안내, 기기 줄.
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

/** 앱 하단 탭 3개. */
export function BottomNav({ active = 'now' } = {}) {
  return `<nav class="td-bottomnav" aria-label="메뉴">${APP_TABS.map(
    (t) => `<a class="td-bottomnav__item" href="#" ${t.key === active ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`,
  ).join('')}</nav>`;
}

export function Fab({ label = '캡슐 넣기' } = {}) {
  return `<button class="td-fab" type="button">${icon('plus')}${esc(label)}</button>`;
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
