// 뽑기: 기계, 뽑은 캡슐(지금 할 일), 후보(확률 공개), 남은 캡슐, 빈 기계, 뽑기 체험.
// 뽑은 캡슐은 상자(카드) 없이 바탕 위에 바로 놓는다.
import { esc, cx, icon, levelClass, levelLabel } from './core.js';
import { Button, Capsule, Stars } from './controls.js';
import { MetaList, ReasonLine, SnoozeMenu } from './parts.js';

/** 뽑기 규칙 (tokens.json 의 gacha 와 같다). */
export const GACHA = { minBand: 15, bandRatio: 0.1, maxPool: 5, rerollsPerDay: 2 };

/**
 * 후보 고르기: 1등 점수에서 max(15점, 1등의 10%) 안에 드는 할 일, 최대 5개.
 * 확률은 점수에 비례한다. 후보가 하나면 확정.
 */
export function gachaPool(items, exclude = []) {
  const sorted = items.filter((i) => !exclude.includes(i.title)).sort((a, b) => b.score - a.score);
  if (!sorted.length) return [];
  const top = sorted[0].score;
  const band = Math.max(GACHA.minBand, top * GACHA.bandRatio);
  const pool = sorted.filter((i) => i.score >= top - band).slice(0, GACHA.maxPool);
  const total = pool.reduce((s, i) => s + i.score, 0);
  return pool.map((i) => ({ ...i, odds: Math.round((i.score / total) * 100) }));
}

/** 점수에 비례한 무작위 선택. rand 는 0~1. */
export function weightedPick(pool, rand = Math.random()) {
  const total = pool.reduce((s, i) => s + i.score, 0);
  let r = rand * total;
  for (const i of pool) {
    r -= i.score;
    if (r < 0) return i;
  }
  return pool[pool.length - 1];
}

// 유리 통 안 캡슐 자리(x%, y%, 회전). 진짜 기계처럼 바닥부터 쌓인다.
const SLOTS = [
  [29, 80, -20], [50, 85, 10], [71, 80, 30], [39, 67, 40], [61, 68, -15],
  [21, 63, 15], [79, 64, -35], [50, 53, 5], [32, 50, -30], [68, 51, 25], [50, 38, -10],
];

/**
 * 뽑는 중에 캡슐이 튀는 박자(components.css 의 td-hop, 앱의 ui/components/Bounce.kt 와 같은 값). 앱 기계와 위젯이 같이 쓴다.
 * 한 바퀴 8장 중 몇 번째 장면에서 출발하는지(--k)와 가장 높이 뜰 때 높이(--a, 캡슐 지름 배수).
 * scale: 한 줄 위젯의 후보 캡슐은 자리가 좁아 0.55 배.
 */
export function bounceVars(i, scale = 1) {
  const frac = (x) => x - Math.floor(x);
  const amp = (0.45 + 0.5 * frac(i * 0.381966 + 0.3)) * scale;
  return `--k:${(i * 5) % 8};--a:${amp.toFixed(3)}`;
}

/**
 * 뽑기 기계(가챠 머신). capsules 는 기계 안 캡슐들({level, kind}). out 은 꺼내는 곳에 나온 캡슐.
 * 위에서부터: 뚜껑 → 유리 통(캡슐) → 이음 고리 → 몸통(돌림 손잡이 · 동전 넣는 곳 · 꺼내는 곳) → 받침. 글자는 없다.
 */
export function Machine({ capsules = [], out, turning = false, disabled = false } = {}) {
  const pile = capsules
    .slice(0, SLOTS.length)
    .map((c, i) => {
      const [x, y, r] = SLOTS[i];
      return Capsule({ level: c.level, kind: c.kind, size: 'md' }).replace('<span class="td-capsule', `<span style="--x:${x}%;--y:${y}%;--r:${r}deg;${bounceVars(i)}" class="td-capsule`);
    })
    .join('');
  // 기계는 그림이다(aria-hidden). 뽑기는 글자가 있는 "돌려서 뽑기" 버튼으로 한다(아이콘만 있는 버튼 없음).
  return `<div class="${cx('td-machine', turning && 'is-turning', !capsules.length && 'is-empty', disabled && 'is-disabled')}" data-td-machine aria-hidden="true">
  <span class="td-machine__cap"></span>
  <div class="td-machine__dome"><span class="td-machine__pile">${pile}</span></div>
  <span class="td-machine__collar"></span>
  <div class="td-machine__body">
    <span class="td-machine__knob"><span></span></span>
    <span class="td-machine__slot"></span>
    <span class="td-machine__chute">${out ? Capsule({ level: out.level, kind: out.kind, size: 'sm' }) : ''}</span>
  </div>
  <span class="td-machine__foot"></span>
</div>`;
}

/** 뽑기 전: 기계 그림 + 큰 안내, 주 버튼("돌려서 뽑기")은 엄지가 닿는 아래쪽에 크게. */
export function MachineStage({ capsules = [], poolSize = 0 } = {}) {
  return `<section class="td-stage" aria-labelledby="stage-title">
  ${Machine({ capsules })}
  <h2 class="td-stage__title" id="stage-title">뭐 할지<br>뽑아 볼까요?</h2>
  <p class="td-stage__desc">점수가 비슷한 할 일 ${poolSize}개 중에서 하나가 나와요.</p>
  <div class="td-stage__cta">${Button({ label: '돌려서 뽑기', variant: 'primary', size: 'lg', iconName: 'gacha', block: true, attrs: 'data-td-draw' })}</div>
</section>`;
}

/** 후보와 확률. 뽑힌 것은 굵게, 이미 나온 것은 "나옴". */
export function PoolList(pool = [], chosenTitle) {
  return `<ul class="td-pool" aria-label="이번 후보">${pool
    .map(
      (p) => `<li class="${cx('td-pool__item', levelClass(p.level), p.odds === 0 && 'is-out')}" ${p.title === chosenTitle ? 'aria-current="true"' : ''}>${Capsule({ level: p.level, kind: p.kind, size: 'xs' })}<span class="td-pool__title">${esc(p.title)}</span><span class="td-pool__score">${esc(p.score)}점</span><span class="td-pool__odds">${p.odds === 0 ? '나옴' : `${esc(p.odds)}%`}</span></li>`,
    )
    .join('')}</ul>`;
}

/**
 * 뽑은 캡슐의 동작: 완료(주 버튼, 크게) · 미루기 · 다시 뽑기.
 * 화면에서는 엄지가 닿는 아래쪽(탭 막대 바로 위)에 둔다. menuUp: 미루기 메뉴를 위로 연다.
 */
export function DrawActions({ snoozeOptions = [], snoozeOpen = false, rerollsLeft = GACHA.rerollsPerDay, canReroll = true, menuUp = false } = {}) {
  return `<div class="${cx('td-draw__actions', menuUp && 'td-draw__actions--up')}">
    ${Button({ label: '완료', variant: 'primary', size: 'lg', iconName: 'check' })}
    ${SnoozeMenu({ options: snoozeOptions, open: snoozeOpen })}
    ${Button({ label: '다시 뽑기', variant: 'secondary', iconName: 'reroll', count: rerollsLeft, countLabel: `오늘 ${rerollsLeft}번 남음`, disabled: !canReroll || rerollsLeft <= 0, attrs: 'data-td-reroll' })}
  </div>`;
}

/** 문자열로 짧은 id 만들기 (한 페이지에 결과가 여럿일 때 다이얼로그 id 가 겹치지 않게). */
const shortId = (text) => {
  let h = 0;
  for (const ch of String(text)) h = (h * 31 + ch.codePointAt(0)) >>> 0;
  return h.toString(36);
};

const whyText = (fixed, status, poolSize) =>
  fixed
    ? status === 'now'
      ? '일정 시각이 돼서 이번엔 확정이에요.'
      : status === 'overdue'
        ? '마감이 지나서 이번엔 확정이에요.'
        : '점수가 비슷한 다른 할 일이 없어서 확정이에요.'
    : `점수가 비슷한 후보 ${poolSize}개 중에서 점수에 비례한 확률로 뽑았어요.`;

/**
 * "왜 이렇게 나왔나요?" 다이얼로그: 후보·확률·점수 내역·오늘 남은 다시 뽑기.
 * 화면에는 간단히 두고, 궁금할 때만 여기서 자세히 본다.
 * open: 열린 채로 그리기(스토리용). 앱에서는 AlertDialog.
 */
export function WhyDialog({ id, title, pool = [], score, reasons = [], rerollsLeft = GACHA.rerollsPerDay, status, open = false } = {}) {
  const fixed = pool.length <= 1;
  return `<dialog class="td-dialog" id="${esc(id)}" aria-labelledby="${esc(id)}-title" ${open ? 'open' : ''}>
  <form method="dialog" class="td-dialog__body">
    <h2 class="td-dialog__title" id="${esc(id)}-title">왜 이렇게 나왔나요?</h2>
    <p class="td-dialog__text">${esc(whyText(fixed, status, pool.length))}</p>
    ${fixed ? '' : `<p class="td-draw__label">이번 후보</p>${PoolList(pool, title)}`}
    <p class="td-draw__label">"${esc(title)}" 점수 ${esc(score)}</p>
    ${ReasonLine(reasons)}
    <p class="td-dialog__text td-dialog__text--small">다시 뽑기는 하루 ${GACHA.rerollsPerDay}번까지예요. 오늘 ${esc(rerollsLeft)}번 남았어요. 다시 뽑으면 이미 나온 건 빼고 뽑아요.</p>
    <div class="td-dialog__actions">${Button({ label: '닫기', variant: 'secondary', type: 'submit' })}</div>
  </form>
</dialog>`;
}

/**
 * 뽑은 캡슐 = 지금 할 일. 상자 없이 바탕 위에:
 * 머리(열린 캡슐 + 별·중요도) → 제목·메타 → 동작 → "왜 이렇게 나왔나요?" (누르면 다이얼로그)
 * rerollsLeft: 오늘 남은 다시 뽑기. canReroll=false 면 더 뽑을 후보가 없음.
 */
export function DrawResult({
  kind = 'task',
  level = 3,
  title,
  note,
  meta = [],
  reasons = [],
  score,
  pool = [],
  drawnAt,
  rerollsLeft = GACHA.rerollsPerDay,
  canReroll = true,
  whyOpen = false,
  actions = true,
  status, // 'now' | 'overdue' | 'review' | undefined
  source,
  snoozeOptions = [],
  snoozeOpen = false,
  enter = false,
} = {}) {
  const isShouldDo = kind === 'should_do';
  const fixed = pool.length <= 1;
  const statusPill = {
    now: '<span class="td-pill td-pill--now">지금 일정</span>',
    overdue: '<span class="td-pill td-pill--danger">마감 지남</span>',
    review: `<span class="td-pill">${icon('bot')}확인 필요</span>`,
  }[status] ?? '';
  const dialogId = `why-${shortId(title)}`;
  const sourceMeta = source ? [{ icon: 'bot', text: `${source}에서 넣음` }] : [];
  return `<article class="${cx('td-draw', levelClass(level), enter && 'td-draw--enter')}" aria-labelledby="draw-title">
  <header class="td-draw__head">
    <span class="td-draw__capsule">${Capsule({ level, kind, size: 'lg', open: true })}</span>
    <div class="td-draw__grade">
      <p class="td-draw__eyebrow">${fixed ? '확정 캡슐' : '뽑은 캡슐'} · ${esc(drawnAt)}</p>
      <p class="td-draw__level">${Stars({ level, size: 'lg' })}<span>${esc(levelLabel(level))}</span></p>
      <p class="td-tags"><span>${isShouldDo ? '해야하는데' : '할 일'}</span>${statusPill}</p>
    </div>
  </header>
  <div class="td-draw__main">
    <h2 class="td-draw__title" id="draw-title">${esc(title)}</h2>
    ${note ? `<p class="td-note">${esc(note)}</p>` : ''}
    ${MetaList([...meta, ...sourceMeta])}
  </div>
  ${actions ? DrawActions({ snoozeOptions, snoozeOpen, rerollsLeft, canReroll: !fixed && canReroll }) : ''}
  <div class="td-draw__footer">
    ${Button({ label: '왜 이렇게 나왔나요?', variant: 'link', iconName: 'help', attrs: `data-td-dialog="${dialogId}" aria-haspopup="dialog"` })}
    ${Button({ label: '수정', variant: 'link' })}
    ${isShouldDo ? Button({ label: '이제 안 해도 돼', variant: 'link' }) : ''}
  </div>
  ${WhyDialog({ id: dialogId, title, pool, score, reasons, rerollsLeft, status, open: whyOpen })}
</article>`;
}

/** 뽑은 뒤 화면 아래: 기계 안에 남은 캡슐. */
export function MachineStrip({ capsules = [] } = {}) {
  return `<div class="td-strip">${icon('gacha')}<div class="td-strip__caps">${capsules.map((c) => Capsule({ level: c.level, kind: c.kind, size: 'sm' })).join('')}</div><span class="td-strip__text">남은 캡슐 ${capsules.length}개</span></div>`;
}

/** 빈 기계. */
export function EmptyMachine({ nextSchedule } = {}) {
  return `<section class="td-stage td-stage--empty" aria-labelledby="empty-title">
  ${Machine({ capsules: [], disabled: true })}
  <h2 class="td-stage__title" id="empty-title">뽑을 캡슐이 없어요</h2>
  <p class="td-stage__desc">${nextSchedule ? `다음 일정은 ${esc(nextSchedule)}이에요.` : '들어온 할 일을 다 끝냈어요.'} 새 할 일은 아래 캡슐 넣기로 넣어요.</p>
</section>`;
}

/**
 * 뽑기 체험: 실제 규칙(gachaPool + weightedPick)으로 후보 안에서 무작위로 뽑는다.
 * candidates: [{title, level, kind, score, meta, reasons}]
 */
export function GachaDemo({ candidates = [], drawnAt = '14:32' } = {}) {
  const data = esc(JSON.stringify({ candidates, drawnAt }));
  return `<div class="td-gacha-demo" data-td-gacha="${data}">
  ${Machine({ capsules: candidates })}
  <div class="td-gacha-demo__controls">${Button({ label: '돌려서 뽑기', variant: 'primary', iconName: 'gacha', attrs: 'data-td-draw' })}${Button({ label: '처음부터', variant: 'ghost', attrs: 'data-td-reset' })}</div>
  <div class="td-gacha-demo__result" aria-live="polite"></div>
</div>`;
}

/** [data-td-dialog="id"] 버튼을 누르면 그 다이얼로그를 연다. */
export function enhanceDialogs(root) {
  root.querySelectorAll('[data-td-dialog]').forEach((btn) => {
    if (btn.dataset.tdReady) return;
    btn.dataset.tdReady = '1';
    btn.addEventListener('click', () => {
      const dlg = document.getElementById(btn.dataset.tdDialog);
      if (dlg && !dlg.open) dlg.showModal();
    });
  });
}

export function enhanceGacha(root) {
  root.querySelectorAll('[data-td-gacha]').forEach((demo) => {
    if (demo.dataset.tdReady) return;
    demo.dataset.tdReady = '1';
    const { candidates, drawnAt } = JSON.parse(demo.dataset.tdGacha);
    const machine = demo.querySelector('[data-td-machine]');
    const result = demo.querySelector('.td-gacha-demo__result');
    const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
    // 다시 뽑기 횟수는 하루 기준이라 새로 뽑아도 채워지지 않는다. "처음부터" = 다음 날.
    const fresh = () => ({ current: null, rerollsLeft: GACHA.rerollsPerDay, pool: [], excluded: [], canReroll: true });
    let state = fresh();

    const setDrawPrimary = (on) =>
      demo.querySelectorAll('.td-gacha-demo__controls [data-td-draw]').forEach((b) => {
        b.classList.toggle('td-btn--primary', on);
        b.classList.toggle('td-btn--secondary', !on);
      });
    const show = (pick, pool) => {
      result.innerHTML = DrawResult({ ...pick, pool, drawnAt, rerollsLeft: state.rerollsLeft, canReroll: state.canReroll, enter: true });
      result.querySelector('[data-td-reroll]')?.addEventListener('click', () => draw());
      enhanceDialogs(result);
      // 결과의 "완료"가 주 버튼이 되므로 체험의 "돌려서 뽑기"는 테두리 버튼으로 (색 채운 버튼은 하나)
      setDrawPrimary(false);
    };

    // 튀는 동안은 "돌려서 뽑기"를 잠근다(앱과 같다. 두 번 눌러 두 번 뽑히지 않게)
    const lock = (on) => demo.querySelectorAll('.td-gacha-demo__controls [data-td-draw]').forEach((b) => (b.disabled = on));
    let timer = 0;
    const draw = () => {
      if (machine.classList.contains('is-turning')) return;
      const reroll = Boolean(state.current);
      if (reroll && state.rerollsLeft <= 0) return;
      // 처음엔 전체에서 후보를 만들고, 다시 뽑기는 같은 후보에서 이미 나온 것만 빼고 뽑는다
      const basePool = reroll ? state.pool : gachaPool(candidates);
      const excluded = reroll ? [...state.excluded, state.current.title] : [];
      const remaining = gachaPool(basePool.filter((p) => !excluded.includes(p.title)));
      if (!remaining.length) return;
      const pick = weightedPick(remaining);
      state = { current: pick, pool: basePool, excluded, rerollsLeft: state.rerollsLeft - (reroll ? 1 : 0), canReroll: remaining.some((p) => p.title !== pick.title) };
      machine.classList.remove('is-turning');
      void machine.offsetWidth; // 애니메이션 다시 시작
      machine.classList.add('is-turning');
      lock(true);
      machine.querySelector('.td-machine__chute').innerHTML = '';
      const shown = basePool.map((p) => ({ ...p, odds: remaining.find((o) => o.title === p.title)?.odds ?? 0 }));
      // 캡슐이 1.2초 튄 뒤(앱 Bounce.MIN_MS) 꺼내는 곳으로 떨어지고 결과가 나온다. 동작 줄이기면 바로.
      timer = setTimeout(() => {
        machine.classList.remove('is-turning');
        lock(false);
        machine.querySelector('.td-machine__chute').innerHTML = Capsule({ level: pick.level, kind: pick.kind, size: 'sm' });
        show(pick, shown);
      }, reduce ? 0 : 1200);
    };

    demo.querySelectorAll('[data-td-draw]').forEach((b) => b.addEventListener('click', draw));
    demo.querySelector('[data-td-reset]')?.addEventListener('click', () => {
      clearTimeout(timer);
      machine.classList.remove('is-turning');
      lock(false);
      state = fresh();
      result.innerHTML = '';
      setDrawPrimary(true);
      machine.querySelector('.td-machine__chute').innerHTML = '';
    });
  });
}
