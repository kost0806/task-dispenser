// 번호표(지금 할 일), 점수 내역, 미루기 메뉴, 할 일 없음.
import { esc, cx, icon, levelClass } from './core.js';
import { Button, HeatMeter } from './controls.js';

/** 메타 한 줄: 일정·마감·예상 시간·출처. urgent 면 위험색. */
export function MetaList(items = []) {
  if (!items.length) return '';
  return `<ul class="td-meta">${items
    .map((m) => `<li class="${cx('td-meta__item', m.urgent && 'td-meta__item--urgent')}">${m.icon ? icon(m.icon) : ''}<span>${esc(m.text)}</span></li>`)
    .join('')}</ul>`;
}

/** "왜 지금?" 점수 내역. 점수가 큰 순서대로 둔다. */
export function ReasonList(reasons = []) {
  return `<ul class="td-reasons">${reasons
    .map((r) => `<li class="td-reason"><span class="td-reason__pts">+${esc(r.points)}</span><span>${esc(r.label)}</span></li>`)
    .join('')}</ul>`;
}

/**
 * 미루기 메뉴. <details> 라서 JS 없이 열고 닫힌다.
 * 서버 웹에서는 각 항목이 작은 POST 폼의 버튼이 된다.
 */
export function SnoozeMenu({ options = [], open = false } = {}) {
  return `<details class="td-menu" ${open ? 'open' : ''}>
  <summary class="td-btn td-btn--secondary">${icon('clock')}<span>미루기</span>${icon('chevron', 'td-icon--chevron')}</summary>
  <div class="td-menu__panel">${options
    .map((o) => `<button type="button" class="td-menu__item" data-preset="${esc(o.key)}">${esc(o.label)}<span class="td-menu__hint">${esc(o.hint)}</span></button>`)
    .join('')}</div>
</details>`;
}

/**
 * 번호표: 화면의 주인공. 한 화면에 하나만 둔다.
 *
 * 위(인쇄부): 발행 시각·대기 수 → 종류·우선순위·상태 → 제목 → 메타
 * 절취선
 * 아래(밑동): 왜 지금? + 점수 → 동작 버튼
 */
export function Ticket({
  kind = 'task',
  level = 3,
  title,
  note,
  meta = [],
  reasons = [],
  score,
  issuedAt,
  waiting,
  status, // 'overdue' | 'now' | 'review' | undefined
  source,
  snoozeOptions = [],
  snoozeOpen = false,
  enter = false,
} = {}) {
  const isShouldDo = kind === 'should_do';
  const statusPill = {
    overdue: '<span class="td-pill td-pill--danger">마감 지남</span>',
    now: '<span class="td-pill td-pill--focus">지금 일정</span>',
    review: `<span class="td-pill td-pill--review">${icon('bot')}확인 필요</span>`,
  }[status] ?? '';
  const sourceMeta = source ? [{ icon: 'bot', text: `${source}에서 넣음` }] : [];
  return `<article class="${cx('td-ticket', levelClass(level), enter && 'td-ticket--enter')}" aria-labelledby="ticket-title">
  <div class="td-ticket__print"><span>지금 할 일</span><span>발행 ${esc(issuedAt)}${waiting != null ? ` · 대기 ${esc(waiting)}` : ''}</span></div>
  <div class="td-ticket__head"><span class="td-chip">${isShouldDo ? '해야하는데' : '할 일'}</span>${HeatMeter({ level })}${statusPill}</div>
  <h2 class="td-ticket__title" id="ticket-title">${esc(title)}</h2>
  ${note ? `<p class="td-ticket__note">${esc(note)}</p>` : ''}
  ${MetaList([...meta, ...sourceMeta])}
  <div class="td-ticket__perf" aria-hidden="true"></div>
  <div class="td-ticket__stub">
    <div><p class="td-ticket__label">왜 지금?</p>${ReasonList(reasons)}</div>
    <div class="td-ticket__score"><p class="td-ticket__label">점수</p><p class="td-ticket__score-num">${esc(score)}</p></div>
  </div>
  <div class="td-ticket__controls">
    <div class="td-ticket__actions">
      ${Button({ label: isShouldDo ? '했다!' : '완료', variant: 'primary', iconName: 'check' })}
      ${SnoozeMenu({ options: snoozeOptions, open: snoozeOpen })}
      ${Button({ label: '다음 거', variant: 'ghost', iconName: 'next' })}
    </div>
    <div class="td-ticket__footer">
      ${Button({ label: '수정', variant: 'link' })}
      ${isShouldDo ? Button({ label: '이제 안 해도 돼', variant: 'link' }) : ''}
    </div>
  </div>
</article>`;
}

/** 할 일 없음: 뽑을 번호표가 없을 때. */
export function EmptyDispenser({ nextSchedule, skipped = 0 } = {}) {
  return `<section class="td-empty" aria-label="지금 할 일 없음">
  <h2 class="td-empty__title">지금 뽑을 번호표가 없어요</h2>
  <p class="td-empty__desc">${nextSchedule ? `다음 일정은 ${esc(nextSchedule)}이에요.` : '들어온 할 일을 다 끝냈어요.'}</p>
  <div class="td-ticket__actions">
    ${skipped ? Button({ label: `넘긴 ${skipped}개 다시 보기`, variant: 'secondary' }) : ''}
    ${Button({ label: '해야하는데 적어두기', variant: 'ghost', iconName: 'plus' })}
  </div>
</section>`;
}
