// 시안: "앱 · 뽑기 전" 화면을 요즘 디자인 언어 넷으로 다시 그린 것.
// 모두 DESIGN.md(디자인 대원칙)를 따른다:
//  1. 콘텐츠 위에 떠 있는 탭 막대. 유리·블러는 쓰지 않는다.
//  2. 색을 채운 버튼은 "돌려서 뽑기" 하나. 엄지가 닿는 아래쪽, 크게.
//  3. 중립 바탕 + 액센트 1개. 액센트는 온도색(캡슐 중요도)과 겹치지 않는 색. 라이트·다크·고대비.
//  4. 왼쪽 정렬, 강조는 굵기로.
//  5. 반경 토큰 몇 개 + 동심원(안쪽 반경 = 바깥 반경 - 여백).
//  6. 장식 움직임 없음. 누름 같은 상태 변화만, 동작 줄이기 대응.
//  7. 아이콘만 있는 버튼 없음(탭·캡슐 넣기 모두 글자), 터치 영역 48 이상.
// 캡슐 색은 콘텐츠라 어느 시안이든 온도색(.td-l1~5 의 --prio)을 그대로 쓴다.
import { esc, cx, icon, levelClass } from './core.js';
import * as F from './fixtures.js';
import { Machine } from './gacha.js';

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

const copy = {
  title: '뭐 할지 뽑아 볼까요?',
  desc: `점수가 비슷한 할 일 ${POOL}개 중에서 하나가 나와요.`,
};

/**
 * 공통 뼈대: 머리(날짜·이름) → 본문(기계·안내) → 아래쪽 주 버튼 → 떠 있는 탭 막대 + 캡슐 넣기.
 * p: 시안 접두어(vx, vg, vb, vs). machine: 기계 그림(장식이라 버튼이 아니다).
 */
function screen({ variant, p, label, machine, headline, extra = '' }) {
  const tabs = TABS.map(
    (t) => `<a href="#" class="${cx('v-tab', `${p}-tab`, t.key === 'now' && 'is-active')}" ${t.key === 'now' ? 'aria-current="page"' : ''}>${icon(t.icon)}<span>${t.label}</span></a>`,
  ).join('');
  return `<div class="td-phone td-v td-v--${variant}" role="region" aria-label="${esc(label)}">
  ${extra}
  <header class="v-top ${p}-top"><p class="v-date ${p}-date">${esc(DATE)}</p><h1 class="v-brand ${p}-brand">지금 뭐해?</h1></header>
  <main class="v-body ${p}-body">
    <section class="v-stage ${p}-stage" aria-hidden="true">${machine}</section>
    <h2 class="v-headline ${p}-headline">${headline}</h2>
    <p class="v-desc ${p}-desc">${esc(copy.desc)}</p>
    <div class="v-cta ${p}-cta"><button class="v-btn ${p}-btn" type="button">${icon('gacha')}<span>돌려서 뽑기</span></button></div>
  </main>
  <div class="v-dock ${p}-dock">
    <nav class="v-bar ${p}-bar" aria-label="탭">${tabs}</nav>
    <button class="v-add ${p}-add" type="button">${icon('plus')}<span>캡슐 넣기</span></button>
  </div>
</div>`;
}

// ------------------------------------------------------------------ E. 지금 디자인 + 대원칙
// 지금 디자인 언어(흰 바탕 한 면, 가는 선, 잉크 버튼, 지금 뽑기 기계)를 그대로 두고 DESIGN.md 만 적용.
// 색·글자·반경은 디자인 토큰(--td-*) 그대로. 기계 손잡이는 아이콘만 있는 버튼이 되지 않게 그림으로 바꾼다.
export function CurrentRefinedBefore() {
  const machine = Machine({ capsules: CAPS }).replace(
    /<button class="td-machine__knob"[^>]*>([\s\S]*?)<\/button>/,
    '<span class="td-machine__knob">$1</span>',
  );
  return screen({
    variant: 'now',
    p: 'vn',
    label: '시안 E 지금 디자인 대원칙 적용',
    headline: '뭐 할지<br>뽑아 볼까요?',
    machine,
  });
}

// ------------------------------------------------------------------ A. 익스프레시브 (Material 3 Expressive) · 한 가지 색
// 보라 한 가지 색만. 캡슐 중요도도 보라의 밝기로 (CSS 에서 .td-l1~5 를 보라 톤으로 바꾼다).
export function ExpressiveBefore() {
  return screen({
    variant: 'expr',
    p: 'vx',
    label: '시안 A 익스프레시브 한 가지 색',
    headline: '뭐 할지<br>뽑아 볼까요?',
    machine: `<div class="vx-cookie" style="clip-path:${cookieShape(9, 0.045)}"><div class="vx-pile">${pile('vx-cap')}</div></div>
      <span class="vx-knob" style="clip-path:${cookieShape(8, 0.1)}">${icon('reroll')}</span>`,
  });
}

// ------------------------------------------------------------------ B. 무채색 (유리 뺌)
export function GlassBefore() {
  return screen({
    variant: 'glass',
    p: 'vg',
    label: '시안 B 무채색',
    headline: esc(copy.title),
    machine: `<div class="vg-orb"><div class="vg-pile">${pile('vg-cap')}</div><span class="vg-shine"></span></div><span class="vg-floor"></span>`,
  });
}

// ------------------------------------------------------------------ C. 네오 브루탈
export function BrutalBefore() {
  return screen({
    variant: 'brut',
    p: 'vb',
    label: '시안 C 네오 브루탈',
    headline: '뭐 할지<br>뽑아 볼까요?',
    machine: `<div class="vb-machine">
        <div class="vb-dome"><div class="vb-pile">${pile('vb-cap')}</div></div>
        <div class="vb-base"><span class="vb-plate">지금 뭐해?</span><span class="vb-knob"><i></i></span><span class="vb-chute"></span></div>
      </div>
      <span class="vb-sticker">후보 ${POOL}개</span>`,
  });
}

// ------------------------------------------------------------------ D. 촉감 3D (소프트 3D)
export function SoftBefore() {
  return screen({
    variant: 'soft',
    p: 'vs',
    label: '시안 D 촉감 3D',
    headline: esc(copy.title),
    machine: `<div class="vs-machine">
        <div class="vs-dome"><div class="vs-pile">${pile('vs-cap')}</div><span class="vs-gloss"></span></div>
        <div class="vs-base"><span class="vs-knob"><i></i></span><span class="vs-chute"></span></div>
      </div>
      <span class="vs-floor"></span>`,
  });
}
