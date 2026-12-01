// 화면 뼈대(앱 바, 하단 탭, 웹 상단 메뉴, 넣기 버튼), 안내, 로그인, 기기 줄.
import { esc, cx, icon } from './core.js';
import { Button, TextField } from './controls.js';

export function AppBar({ title, sub, action = '' } = {}) {
  return `<header class="td-appbar"><div><h1 class="td-appbar__title">${esc(title)}</h1>${sub ? `<p class="td-appbar__sub">${esc(sub)}</p>` : ''}</div>${action}</header>`;
}

const APP_TABS = [
  { key: 'now', label: '지금', icon: 'ticket' },
  { key: 'list', label: '목록', icon: 'list' },
  { key: 'settings', label: '설정', icon: 'settings' },
];

/** 앱 하단 탭 3개. */
export function BottomNav({ active = 'now', concept = 'ticket' } = {}) {
  const tabs = concept === 'gacha' ? [{ key: 'now', label: '뽑기', icon: 'gacha' }, ...APP_TABS.slice(1)] : APP_TABS;
  return `<nav class="td-bottomnav" aria-label="메뉴">${tabs.map(
    (t) => `<a class="td-bottomnav__item" href="#" ${t.key === active ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`,
  ).join('')}</nav>`;
}

const WEB_LINKS = [
  { key: 'now', label: '지금 할 일', href: '/' },
  { key: 'add', label: '넣기', href: '/add' },
  { key: 'list', label: '목록', href: '/items' },
  { key: 'settings', label: '기기', href: '/settings' },
  { key: 'help', label: '도움말', href: '/help' },
];

/** 웹(사람·피클) 상단 메뉴. */
export function TopNav({ active = 'now', brandIcon = 'ticket' } = {}) {
  return `<header class="td-topnav"><nav class="td-topnav__inner" aria-label="메뉴">
  <a class="td-topnav__brand" href="/">${icon(brandIcon)}지금 뭐해?</a>
  ${WEB_LINKS.map((l) => `<a class="td-topnav__link" href="${l.href}" ${l.key === active ? 'aria-current="page"' : ''}>${l.label}</a>`).join('')}
</nav></header>`;
}

export function Fab({ label = '넣기' } = {}) {
  return `<button class="td-fab" type="button">${icon('plus')}${esc(label)}</button>`;
}

const NOTICE_ICON = { info: 'info', success: 'check', danger: 'alert', review: 'bot' };

/** 안내. 문구는 무슨 일이 있었는지 + 어떻게 하면 되는지. */
export function Notice({ tone = 'info', text, linkLabel } = {}) {
  return `<div class="${cx('td-notice', tone !== 'info' && `td-notice--${tone}`)}" role="${tone === 'danger' ? 'alert' : 'status'}">${icon(NOTICE_ICON[tone])}<p>${esc(text)}${linkLabel ? ` <a href="#">${esc(linkLabel)}</a>` : ''}</p></div>`;
}

/** 로그인 카드. device 는 피클이 /login?device=pickle 로 열면 미리 채워진다. */
export function LoginCard({ device = '', error, keepDays = 90, disabled = false, brandIcon = 'ticket' } = {}) {
  return `<form class="td-login" onsubmit="return false">
  <div class="td-login__brand"><span class="td-login__mark">${icon(brandIcon)}</span><div><h1 class="td-login__title">지금 뭐해?</h1><p class="td-login__sub">로그인하면 이 브라우저에서 계속 쓸 수 있어요</p></div></div>
  ${disabled ? '<div class="td-notice td-notice--danger">서버에 비밀번호가 설정되지 않아 로그인할 수 없어요.</div>' : ''}
  ${TextField({ id: 'password', label: '비밀번호', type: 'password', error, attrs: 'autocomplete="current-password" required' })}
  ${TextField({ id: 'device', label: '이 기기 이름', value: device, placeholder: '예: pickle, 회사 노트북', hint: `이 기기에서 넣은 할 일에 이 이름이 붙어요. ${keepDays}일 동안 안 쓰면 로그아웃돼요.`, optional: true })}
  ${Button({ label: '로그인', variant: 'primary', type: 'submit', block: true, attrs: 'id="login-submit"' })}
</form>`;
}

/** 로그인된 기기 한 줄. */
export function DeviceRow({ name, kind = 'web', lastUsed, since, current = false } = {}) {
  return `<li class="td-device">
  <span class="td-device__icon">${icon(kind === 'api' ? 'phone' : 'globe')}</span>
  <div><p class="td-device__name">${esc(name)}${current ? '<span class="td-pill td-pill--success">지금 이 기기</span>' : ''}</p><p class="td-device__meta">${kind === 'api' ? '앱' : '웹'} · 마지막 사용 ${esc(lastUsed)} · 로그인 ${esc(since)}</p></div>
  ${Button({ label: '로그아웃', variant: 'secondary', size: 'sm' })}
</li>`;
}
