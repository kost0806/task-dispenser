// 시안: "앱 · 뽑기 전" 화면을 요즘 디자인 언어 넷으로 다시 그려 본 것.
// 내용(날짜, 기계, 안내, 뽑기 버튼, 캡슐 넣기, 탭)은 지금 화면과 같고 겉모습만 다르다.
// 캡슐 색은 어느 시안이든 온도색(.td-l1~5 의 --prio)을 그대로 쓴다.
import { esc, cx, icon, levelClass } from './core.js';
import * as F from './fixtures.js';

const CAPS = F.CANDIDATES.map(({ level, kind }) => ({ level, kind }));
const POOL = F.POOL.length;
const DATE = F.NOW_LABEL;

// 둥근 기계 안 캡슐 자리 (x%, y%, 회전). 아래쪽부터 쌓인다.
const POS = [
  [30, 76, -20], [52, 80, 12], [73, 73, 30], [40, 62, 40], [62, 61, -15],
  [22, 58, 15], [80, 55, -35], [50, 46, 5], [33, 42, -30], [68, 42, 25], [50, 28, -10],
];

const pile = (cls) =>
  CAPS.slice(0, POS.length)
    .map(({ level, kind }, i) => {
      const [x, y, r] = POS[i];
      return `<span class="${cx(cls, levelClass(level), kind === 'should_do' && 'is-should')}" style="--x:${x}%;--y:${y}%;--r:${r}deg"><i></i></span>`;
    })
    .join('');

/** Material 3 Expressive 의 "쿠키"·"해" 모양: 가장자리가 물결치는 원을 clip-path 로. */
export function cookieShape(lobes = 9, depth = 0.05, steps = 144) {
  const pts = [];
  for (let i = 0; i < steps; i++) {
    const t = (i / steps) * Math.PI * 2;
    const r = 50 - depth * 100 * (1 - Math.cos(lobes * t)) * 0.5;
    pts.push(`${(50 + r * Math.cos(t)).toFixed(2)}% ${(50 + r * Math.sin(t)).toFixed(2)}%`);
  }
  return `polygon(${pts.join(', ')})`;
}

const TABS = [
  { key: 'now', label: '뽑기', icon: 'gacha' },
  { key: 'list', label: '목록', icon: 'list' },
  { key: 'settings', label: '설정', icon: 'settings' },
];

const shell = (variant, label, inner) =>
  `<div class="td-phone td-v td-v--${variant}" role="region" aria-label="${esc(label)}">${inner}</div>`;

const copy = {
  title: '뭐 할지 뽑아 볼까요?',
  desc: `점수가 비슷한 할 일 ${POOL}개 중에서 하나가 나와요.`,
};

// ------------------------------------------------------------------ A. 익스프레시브 (Material 3 Expressive)
export function ExpressiveBefore() {
  return shell('expr', '시안 A 익스프레시브', `
  <header class="vx-top"><p class="vx-date">${esc(DATE)}</p><h1 class="vx-brand">지금 뭐해?</h1></header>
  <main class="vx-body">
    <section class="vx-stage" aria-label="뽑기 기계">
      <div class="vx-cookie" style="clip-path:${cookieShape(9, 0.045)}"><div class="vx-pile">${pile('vx-cap')}</div></div>
      <button class="vx-knob" type="button" aria-label="손잡이 돌려서 뽑기" style="clip-path:${cookieShape(8, 0.1)}">${icon('reroll')}</button>
    </section>
    <h2 class="vx-headline">뭐 할지<br>뽑아 볼까요?</h2>
    <p class="vx-desc">${esc(copy.desc)}</p>
    <div class="vx-actions">
      <button class="vx-btn vx-btn--xl" type="button">${icon('gacha')}<span>돌려서 뽑기</span></button>
    </div>
  </main>
  <div class="vx-dock">
    <nav class="vx-toolbar" aria-label="탭">${TABS.map((t) => `<a href="#" class="${cx('vx-tab', t.key === 'now' && 'is-active')}" ${t.key === 'now' ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`).join('')}</nav>
    <button class="vx-fab" type="button" aria-label="캡슐 넣기">${icon('plus')}</button>
  </div>`);
}

// ------------------------------------------------------------------ B. 유리 (Liquid Glass 계열)
export function GlassBefore() {
  return shell('glass', '시안 B 유리', `
  <div class="vg-bg" aria-hidden="true"><i></i><i></i><i></i></div>
  <header class="vg-top"><div class="vg-pill"><strong>지금 뭐해?</strong><span>${esc(DATE)}</span></div></header>
  <main class="vg-body">
    <section class="vg-stage" aria-label="뽑기 기계">
      <div class="vg-orb"><div class="vg-pile">${pile('vg-cap')}</div><span class="vg-shine" aria-hidden="true"></span></div>
      <span class="vg-caustic" aria-hidden="true"></span>
    </section>
    <h2 class="vg-headline">${esc(copy.title)}</h2>
    <p class="vg-desc">${esc(copy.desc)}</p>
    <button class="vg-btn" type="button">${icon('gacha')}<span>돌려서 뽑기</span></button>
  </main>
  <div class="vg-dock">
    <nav class="vg-tabbar" aria-label="탭">${TABS.map((t) => `<a href="#" class="${cx('vg-tab', t.key === 'now' && 'is-active')}" ${t.key === 'now' ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`).join('')}</nav>
    <button class="vg-fab" type="button" aria-label="캡슐 넣기">${icon('plus')}</button>
  </div>`);
}

// ------------------------------------------------------------------ C. 네오 브루탈
export function BrutalBefore() {
  return shell('brut', '시안 C 네오 브루탈', `
  <header class="vb-top"><h1 class="vb-brand">지금 뭐해?</h1><span class="vb-date">${esc(DATE)}</span></header>
  <main class="vb-body">
    <section class="vb-stage" aria-label="뽑기 기계">
      <div class="vb-machine">
        <div class="vb-dome"><div class="vb-pile">${pile('vb-cap')}</div></div>
        <div class="vb-base"><span class="vb-plate">지금 뭐해?</span><button class="vb-knob" type="button" aria-label="손잡이 돌려서 뽑기"><span></span></button><span class="vb-chute"></span></div>
      </div>
      <span class="vb-sticker">후보 ${POOL}개!</span>
    </section>
    <h2 class="vb-headline">뭐 할지<br>뽑아 볼까요?</h2>
    <p class="vb-desc">${esc(copy.desc)}</p>
    <button class="vb-btn" type="button"><span>돌려서 뽑기</span>${icon('chevron')}</button>
  </main>
  <nav class="vb-nav" aria-label="탭">${TABS.map((t) => `<a href="#" class="${cx('vb-tab', t.key === 'now' && 'is-active')}" ${t.key === 'now' ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`).join('')}</nav>
  <button class="vb-fab" type="button">${icon('plus')}<span>캡슐 넣기</span></button>`);
}

// ------------------------------------------------------------------ D. 촉감 3D (소프트 3D · 손에 잡히는 장난감)
export function SoftBefore() {
  return shell('soft', '시안 D 촉감 3D', `
  <header class="vs-top"><p class="vs-date">${esc(DATE)}</p><h1 class="vs-brand">지금 뭐해?</h1></header>
  <main class="vs-body">
    <section class="vs-stage" aria-label="뽑기 기계">
      <div class="vs-machine">
        <div class="vs-dome"><div class="vs-pile">${pile('vs-cap')}</div><span class="vs-gloss" aria-hidden="true"></span></div>
        <div class="vs-base"><button class="vs-knob" type="button" aria-label="손잡이 돌려서 뽑기"><span></span></button><span class="vs-chute"></span></div>
      </div>
      <span class="vs-floor" aria-hidden="true"></span>
    </section>
    <h2 class="vs-headline">${esc(copy.title)}</h2>
    <p class="vs-desc">${esc(copy.desc)} 손잡이를 돌려 보세요.</p>
    <button class="vs-key" type="button">${icon('gacha')}<span>돌려서 뽑기</span></button>
  </main>
  <nav class="vs-nav" aria-label="탭">${TABS.map((t) => `<a href="#" class="${cx('vs-tab', t.key === 'now' && 'is-active')}" ${t.key === 'now' ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`).join('')}</nav>
  <button class="vs-fab" type="button" aria-label="캡슐 넣기">${icon('plus')}</button>`);
}
