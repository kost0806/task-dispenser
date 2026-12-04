// 시안: 홈 화면 위젯 (안드로이드). 앱을 열지 않고 홈 화면에서 바로 뽑고, 끝내고, 다시 뽑는다.
// 디자인 언어는 E(지금 디자인 + DESIGN.md) 그대로다.
//  1. 위젯은 배경화면 위에 뜬 도구 층이라 불투명한 바탕 한 장만 깐다. 안쪽은 카드·유리 없이 여백과 글자로 묶는다.
//  2. 색을 채운 버튼은 위젯마다 하나(돌려서 뽑기 / 완료 / 앱 열기). 아래쪽에 가장 넓게.
//  3. 채도 있는 색은 캡슐(등급)에만. Material You 동적 색은 쓰지 않는다.
//  4. 제목만 굵게, 왼쪽 정렬. 글자를 키우면 제목을 한 줄로 줄이고, 더 키우면 메타·버튼 아이콘을 뺀다.
//  5. 바깥 반경은 시스템 위젯 반경, 가장자리 버튼은 캡슐 모양.
//  6. 움직임은 뽑는 중에만: 기계 안 캡슐(한 줄 위젯은 후보 캡슐 셋)이 튄다. 위젯은 미리 그린 그림 8장을 70ms 마다
//     넘길 뿐이라 8단으로 끊어 움직인다. 뽑기가 빨리 끝나도 1.2초는 튄다. 동작 줄이기면 멈추고 "뽑는 중" 글자로만 알린다.
//     그 밖의 상태 변화는 내용이 바로 바뀐다.
//  7. 모든 버튼에 글자, 누르는 영역 48 이상.
// 앱에서는 Jetpack Glance 로 만든다. 같은 상태·문구를 쓰고, 크기는 SizeMode.Responsive 로 고른다.
import { esc, cx, icon, levelClass, levelLabel } from './core.js';
import { Button, Capsule, Stars } from './controls.js';
import { Machine, bounceVars } from './gacha.js';
import * as F from './fixtures.js';

/** 위젯 크기 (칸 수). 치수는 widget.css 의 휴대폰 기준값(4열 홈 화면, 칸 83.5×92 + 간격 8). */
export const WIDGET_SIZES = {
  s: { cells: '2×2', label: '작게' },
  m: { cells: '4×2', label: '기본' },
  row: { cells: '4×1', label: '한 줄' },
};

// ------------------------------------------------------------------ 예시 데이터 (스토리용)
// 위젯은 분마다 새로 그리지 않으므로 "3시간 28분 남음" 대신 "마감 오늘 18:00" 처럼 시각을 쓴다.
const PICK = (c, extra) => ({ kind: c.kind, level: c.level, title: c.title, ...extra });
const MACHINE_CAPS = F.CANDIDATES.map(({ level, kind }) => ({ level, kind }));

export const WIDGET_STATES = {
  before: { state: 'before', capsules: MACHINE_CAPS, pool: F.POOL },
  drawing: { state: 'drawing', capsules: MACHINE_CAPS, pool: F.POOL },
  drawn: {
    state: 'drawn',
    draw: PICK(F.DRAWN, { meta: { icon: 'flag', text: '마감 오늘 18:00' }, drawnAt: '14:32', rerollsLeft: 2 }),
  },
  fixed: {
    state: 'drawn',
    draw: PICK(F.FIXED, { meta: { icon: 'calendar', text: '일정 오늘 14:30' }, status: 'now', fixed: true, rerollsLeft: 0 }),
  },
  should: {
    state: 'drawn',
    draw: PICK(F.DRAWN_SHOULD_DO, { meta: { icon: 'clock', text: '마지막으로 한 지 6일' }, drawnAt: '20:10', rerollsLeft: 2 }),
  },
  rerollsUsed: {
    state: 'drawn',
    draw: PICK(F.DRAWN_PICKLE, { meta: { icon: 'flag', text: '마감 오늘 23:59' }, status: 'review', drawnAt: '14:32', rerollsLeft: 0 }),
  },
  done: { state: 'done', title: F.DRAWN.title, capsules: F.REMAINING, pool: F.POOL },
  stale: { state: 'stale', capsules: MACHINE_CAPS, pool: F.POOL },
  offline: { state: 'offline', capsules: MACHINE_CAPS, pool: F.POOL },
  empty: { state: 'empty', next: '내일 14:00 치과' },
  signedOut: { state: 'signedOut' },
};

// ------------------------------------------------------------------ 문구
// 크기마다 들어가는 글자 수가 달라서 짧은 문구를 따로 둔다. s·row 가 없으면 m 문구를 쓴다.
const COPY = {
  before: (d) => ({
    m: { title: '뭐 할지 뽑아 볼까요?', caption: `점수가 비슷한 할 일 ${d.pool.length}개 중에서 하나가 나와요.` },
    row: { title: '뽑아 볼까요?', caption: `후보 ${d.pool.length}개 중 하나` },
  }),
  drawing: (d) => ({
    m: { title: '뭐 할지 뽑아 볼까요?', caption: '뽑는 중이에요.' },
    row: { title: '뽑아 볼까요?', caption: '뽑는 중이에요' },
  }),
  done: (d) => ({
    m: { title: '끝냈어요', caption: d.title, titleIcon: 'check' },
    row: { title: '끝냈어요', caption: d.title },
  }),
  stale: () => ({
    m: { title: '다시 뽑아 볼까요?', caption: '더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요.', captionIcon: 'info' },
    s: { title: '밀려났어요', caption: '더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요.', titleIcon: 'info' },
    row: { title: '밀려났어요', caption: '급한 일이 생겼어요' },
  }),
  offline: () => ({
    m: { title: '뽑지 못했어요', caption: '인터넷 연결이 없어요. 연결되면 다시 눌러 주세요.', captionIcon: 'alert', danger: true },
    s: { title: '뽑지 못했어요', caption: '인터넷 연결이 없어요. 연결되면 다시 눌러 주세요.', titleIcon: 'alert', danger: true },
    row: { title: '뽑지 못했어요', caption: '인터넷이 끊겼어요', danger: true },
  }),
  empty: (d) => ({
    m: { title: '뽑을 캡슐이 없어요', caption: `다음 일정은 ${d.next}예요.` },
    s: { title: '캡슐이 없어요', caption: `다음 일정은 ${d.next}예요.` },
    row: { title: '캡슐이 없어요', caption: `다음 일정 ${d.next.split(' ').slice(0, 2).join(' ')}` },
  }),
  signedOut: () => ({
    m: { title: '로그인이 필요해요', caption: '앱에서 구글 계정으로 들어오면 여기서 바로 뽑을 수 있어요.' },
    row: { title: '로그인이 필요해요', caption: '앱에서 들어와 주세요' },
  }),
};

// ------------------------------------------------------------------ 버튼 (모두 글자 붙음, 48)
// o.bare: 글자를 아주 크게 키웠을 때 아이콘을 빼서 폭을 아낀다. o.short: 좁은 크기에서 "돌려서 뽑기" → "뽑기".
const BTN = {
  draw: (o) => Button({ label: o.short ? '뽑기' : '돌려서 뽑기', variant: 'primary', iconName: o.bare ? undefined : 'gacha', block: o.block, attrs: 'data-widget-action="draw"' }),
  drawing: (o) => Button({ label: '뽑는 중', variant: 'primary', iconName: o.bare ? undefined : 'gacha', block: o.block, disabled: true }),
  complete: (o) => Button({ label: '완료', variant: 'primary', iconName: o.bare ? undefined : 'check', block: o.block, attrs: 'data-widget-action="complete"' }),
  reroll: (o, n) => Button({ label: '다시 뽑기', variant: 'secondary', iconName: o.bare ? undefined : 'reroll', count: n, countLabel: `오늘 ${n}번 남음`, attrs: 'data-widget-action="reroll"' }),
  snooze: (o) => Button({ label: '미루기', variant: 'secondary', iconName: o.bare ? undefined : 'clock', attrs: 'data-widget-action="snooze" aria-haspopup="menu"' }),
  undo: (o, variant = 'secondary') => Button({ label: '되돌리기', variant, block: o.block && variant !== 'link', attrs: 'data-widget-action="undo"' }),
  add: (o) => Button({ label: '캡슐 넣기', variant: 'secondary', iconName: o.bare ? undefined : 'plus', block: o.block, attrs: 'data-widget-action="add"' }),
  open: (o) => Button({ label: '앱 열기', variant: 'primary', block: o.block, attrs: 'data-widget-action="open"' }),
};

/** 상태별 주 버튼(색 채움, 하나)과 보조 동작. */
function actionsFor(d, o) {
  switch (d.state) {
    case 'before':
    case 'stale':
    case 'offline':
      return { primary: BTN.draw(o) };
    case 'drawing':
      return { primary: BTN.drawing(o) };
    case 'done':
      return { primary: BTN.draw(o), undo: true };
    case 'empty':
      return { secondary: BTN.add(o) };
    case 'signedOut':
      return { primary: BTN.open(o) };
    default:
      return {};
  }
}

// ------------------------------------------------------------------ 조각
/** 별 + 라벨(색만으로 말하지 않는다) + 덧붙임. */
function grade(level, extra = []) {
  return `<p class="td-widget__grade">${Stars({ level })}<span class="td-widget__labels"><span class="td-widget__level">${esc(levelLabel(level))}</span>${extra
    .filter(Boolean)
    .map((t) => `<span class="td-widget__extra">${esc(t)}</span>`)
    .join('')}</span></p>`;
}

const STATUS_PILL = {
  now: '<span class="td-pill td-pill--now">지금 일정</span>',
  overdue: '<span class="td-pill td-pill--danger">마감 지남</span>',
  review: `<span class="td-pill">${icon('bot')}확인 필요</span>`,
};

function meta(draw) {
  const m = draw.meta;
  if (!m) return '';
  return `<p class="${cx('td-widget__meta', m.urgent && 'is-urgent')}">${STATUS_PILL[draw.status] ?? ''}${icon(m.icon)}<span>${esc(m.text)}</span></p>`;
}

/** 뽑은 캡슐(열림) + 뒤의 은은한 등급 빛. */
const capsuleHero = (draw) => `<span class="td-widget__capsule" aria-hidden="true">${Capsule({ level: draw.level, kind: draw.kind, size: 'lg', open: true })}</span>`;

/** 뽑기 기계(그림). 캡슐이 없으면 빈 기계. */
const machine = (capsules = []) => `<span class="td-widget__machine">${Machine({ capsules, disabled: !capsules.length })}</span>`;

/** 한 줄 위젯의 그림: 후보 캡슐 세 개를 모아 둔다. 없으면 빈 캡슐 자리. 뽑는 중에는 기계 캡슐과 다른 박자로 낮게 튄다. */
function cluster(pool = []) {
  if (!pool.length) return '<span class="td-widget__cluster is-empty" aria-hidden="true"><span></span></span>';
  return `<span class="td-widget__cluster" aria-hidden="true">${pool
    .slice(0, 3)
    .map((p, i) => Capsule({ level: p.level, kind: p.kind, size: 'sm' }).replace('<span class="td-capsule', `<span style="${bounceVars(i + 3, 0.55)}" class="td-capsule`))
    .join('')}</span>`;
}

const extrasFor = (draw, size, o) => {
  if (draw.fixed) return ['확정'];
  // 한 줄 위젯은 폭이 모자라 "해야하는데"를 뺀다(사선 무늬가 색 아닌 표시로 남는다)
  if (draw.kind === 'should_do') return size === 'row' ? [] : ['해야하는데'];
  return size === 'm' && !o.huge && draw.drawnAt ? [`${draw.drawnAt}에 뽑음`] : [];
};

/** M·S 에서 뽑은 캡슐 쪽 보조 버튼: 다시 뽑기를 쓸 수 있으면 다시 뽑기, 못 쓰면(확정·오늘 다 씀) 미루기. */
const secondaryFor = (draw, o) => (!draw.fixed && draw.rerollsLeft > 0 ? BTN.reroll(o, draw.rerollsLeft) : BTN.snooze(o));

// ------------------------------------------------------------------ 크기별 배치
/** 4×2 (기본). 뽑은 뒤: 캡슐 | 등급·제목·메타 / 아래 줄에 동작. 그 밖: 기계 | 제목·설명·동작. */
function layoutM(d, o) {
  if (d.state === 'drawn') {
    const draw = d.draw;
    return `<a class="td-widget__open td-widget__top" href="#" data-widget-action="open">${capsuleHero(draw)}<div class="td-widget__text">${grade(draw.level, extrasFor(draw, 'm', o))}<h3 class="td-widget__title" style="--lines:${o.big ? 1 : 2}"><span>${esc(draw.title)}</span></h3>${o.huge ? '' : meta(draw)}</div></a>
  <div class="td-widget__actions">${BTN.complete({ ...o, block: true })}${secondaryFor(draw, o)}</div>`;
  }
  const all = COPY[d.state](d);
  const c = o.big ? { ...all.m, ...all.row } : all.m; // 큰 글자: 한 줄 위젯의 짧은 문구
  const a = actionsFor(d, { ...o, block: true });
  return `${machine(d.capsules)}<div class="td-widget__text td-widget__text--stack">
    <h3 class="td-widget__title" style="--lines:${o.big ? 1 : 2}">${c.titleIcon ? icon(c.titleIcon) : ''}<span>${esc(c.title)}</span></h3>
    <p class="${cx('td-widget__caption', c.danger && 'is-danger')}" style="--lines:${o.huge ? 1 : 2}">${c.captionIcon ? icon(c.captionIcon) : ''}<span>${esc(c.caption)}</span></p>
    ${a.undo ? `<div class="td-widget__link">${BTN.undo(o, 'link')}</div>` : ''}
    <div class="td-widget__actions td-widget__actions--end">${a.primary ?? ''}${a.secondary ?? ''}</div>
  </div>`;
}

/** 2×2 (작게). 뽑기 전: 기계 + 버튼. 뽑은 뒤: 캡슐·별·라벨 / 제목 / 완료. 그 밖: 제목·설명 / 버튼. */
function layoutS(d, o) {
  if (d.state === 'before' || d.state === 'drawing') {
    return `${machine(d.capsules)}<div class="td-widget__actions">${actionsFor(d, { ...o, block: true }).primary}</div>`;
  }
  if (d.state === 'drawn') {
    const draw = d.draw;
    return `<a class="td-widget__open td-widget__stack" href="#" data-widget-action="open"><div class="td-widget__head">${capsuleHero(draw)}${grade(draw.level, extrasFor(draw, 's', o))}</div><h3 class="td-widget__title" style="--lines:${o.huge ? 1 : 2}"><span>${esc(draw.title)}</span></h3></a>
  <div class="td-widget__actions">${BTN.complete({ ...o, block: true })}</div>`;
  }
  const all = COPY[d.state](d);
  const c = { ...all.m, ...all.s };
  const a = actionsFor(d, { ...o, block: true });
  return `<div class="td-widget__stack">
    <h3 class="td-widget__title" style="--lines:${o.big ? 1 : 2}">${c.titleIcon ? icon(c.titleIcon) : ''}<span>${esc(c.title)}</span></h3>
    <p class="${cx('td-widget__caption', c.danger && 'is-danger')}" style="--lines:${o.big ? 2 : 3}"><span>${esc(c.caption)}</span></p>
  </div>
  <div class="td-widget__actions td-widget__actions--column">${a.undo ? BTN.undo({ ...o, block: true }) : ''}${a.primary ?? ''}${a.secondary ?? ''}</div>`;
}

/** 4×1 (한 줄). 그림 | 제목·한 줄 설명 | 버튼. 주 버튼은 오른쪽 끝. */
function layoutRow(d, o) {
  if (d.state === 'drawn') {
    const draw = d.draw;
    // 한 줄에는 별·라벨까지만 (메타를 붙이면 둘 다 말줄임으로 잘린다)
    const extra = extrasFor(draw, 'row', o);
    return `<a class="td-widget__open td-widget__row" href="#" data-widget-action="open">${o.huge ? '' : capsuleHero(draw)}<div class="td-widget__text"><h3 class="td-widget__title" style="--lines:1"><span>${esc(draw.title)}</span></h3>${grade(draw.level, extra)}</div></a>
  <div class="td-widget__actions">${BTN.complete(o)}</div>`;
  }
  const all = COPY[d.state](d);
  const c = { ...all.m, ...all.row };
  const a = actionsFor(d, o);
  // 끝낸 직후는 버튼이 둘이라 그림을 뺀다. 글자 200% 에서는 그림을 빼고, 끝낸 직후는 글자까지 빼서 두 버튼만 남긴다
  const visual = d.state === 'done' || o.huge ? '' : cluster(d.state === 'empty' || d.state === 'signedOut' ? [] : d.pool);
  const words = o.huge && d.state === 'done' ? '' : `<div class="td-widget__text">
    <h3 class="td-widget__title" style="--lines:1"><span>${esc(c.title)}</span></h3>
    <p class="${cx('td-widget__caption', c.danger && 'is-danger')}" style="--lines:1"><span>${esc(c.caption)}</span></p>
  </div>`;
  return `<div class="td-widget__row">${visual}${words}</div>
  <div class="td-widget__actions">${a.undo ? BTN.undo(o) : ''}${a.secondary ?? ''}${a.primary ?? ''}</div>`;
}

const LAYOUT = { s: layoutS, m: layoutM, row: layoutRow };

/**
 * 홈 화면 위젯 하나.
 * size: s(2×2) | m(4×2) | row(4×1). data: WIDGET_STATES 의 값.
 * textScale: 1 | 1.3 | 2 (휴대폰 글자 크기. 2 는 안드로이드 14 비선형 200% 를 흉내 낸다). 칸 크기는 그대로라 배치를 줄인다.
 *   1.3 이상: 기본 크기는 제목 한 줄 + 한 줄 위젯의 짧은 문구.
 *   2: 모든 크기에서 제목 한 줄, 버튼 아이콘·메타·"N시에 뽑음"을 빼고, 좁은 크기는 "뽑기"로 줄이고 한 줄 위젯은 그림을 뺀다.
 */
export function Widget({ size = 'm', data = WIDGET_STATES.before, textScale = 1 } = {}) {
  const o = { big: textScale >= 1.3, huge: textScale >= 2, bare: textScale >= 2, short: textScale >= 2 && size !== 'm' };
  const label = `홈 화면 위젯 ${WIDGET_SIZES[size].cells}`;
  return `<section class="${cx('td-widget', `td-widget--${size}`, `td-widget--${data.state}`, data.state === 'drawn' && levelClass(data.draw.level), textScale >= 2 ? 'td-widget--text-200' : textScale >= 1.3 && 'td-widget--text-130')}" aria-label="${esc(label)}" ${data.state === 'drawing' ? 'aria-busy="true"' : ''}>
  ${LAYOUT[size](data, o)}
</section>`;
}

/** 배경화면 위에 크기별 위젯을 나란히. items: [{size, data, textScale}] */
export function WidgetWall(items = [], { title } = {}) {
  return `<div class="td-wall">${title ? `<p class="td-wall__title">${esc(title)}</p>` : ''}<div class="td-wall__row">${items
    .map(
      (it) =>
        `<figure class="${cx('td-wall__item', `td-wall__item--${it.size}`)}">${Widget(it)}<figcaption class="td-wall__label">${esc(WIDGET_SIZES[it.size].cells)} ${esc(WIDGET_SIZES[it.size].label)}${it.textScale && it.textScale !== 1 ? ` · 글자 ${Math.round(it.textScale * 100)}%` : ''}</figcaption></figure>`,
    )
    .join('')}</div></div>`;
}

/** 한 상태를 세 크기로. */
export const WidgetTrio = (data, opts = {}) => WidgetWall(['s', 'm', 'row'].map((size) => ({ size, data, ...opts })));

// ------------------------------------------------------------------ 홈 화면 (스토리용 틀)
const APPS = ['사진', '지도', '캘린더', '시계', '설정', '계산기', '메모', '날씨'];
const DOCK = ['전화', '메시지', '브라우저', '카메라'];
const app = (name) => `<span class="td-home__app"><i></i><b>${esc(name)}</b></span>`;

/**
 * 휴대폰 홈 화면에 위젯을 놓은 모습. 4열 격자(칸 83.5×92, 간격 8).
 * widgets: [{size, data}] 위에서부터 차례로. apps: 아래에 깔 앱 아이콘 수.
 */
export function HomeScreen({ widgets = [], apps = 4, label = '홈 화면' } = {}) {
  return `<div class="td-home" role="region" aria-label="${esc(label)}">
  <div class="td-home__status" aria-hidden="true"><span>14:32</span><span class="td-home__sys"><i></i><i></i><i></i></span></div>
  <p class="td-home__date" aria-hidden="true">12월 1일 화요일</p>
  <div class="td-home__grid">
    ${widgets.map((w) => `<div class="td-home__slot td-home__slot--${w.size}">${Widget(w)}</div>`).join('')}
    ${APPS.slice(0, apps).map(app).join('')}
  </div>
  <div class="td-home__dock" aria-hidden="true">${DOCK.map(app).join('')}</div>
  <div class="td-home__search" aria-hidden="true"><i></i></div>
</div>`;
}
