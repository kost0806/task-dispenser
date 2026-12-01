// 대기열 줄(그 다음), 목록 줄, 탭, 한 줄로 넣기.
import { esc, cx, icon, levelClass } from './core.js';
import { Button, PriorityMark } from './controls.js';

/** "그 다음" 대기열 한 줄. 순번은 실제로 나올 순서다. */
export function QueueRow({ rank, title, level = 3, meta = '', score, kind = 'task', concept = 'ticket' }) {
  return `<li class="${cx('td-queue-row', levelClass(level))}">
  <span class="td-queue-row__rank">${esc(rank)}</span>
  <div class="td-queue-row__body"><a class="td-queue-row__title" href="#">${esc(title)}</a><p class="td-meta">${PriorityMark({ level, concept, kind })}${meta ? `<span>${esc(meta)}</span>` : ''}</p></div>
  <span class="td-queue-row__score">${score === '' || score == null ? '' : `${esc(score)}점`}</span>
</li>`;
}

export function Queue(rows = [], concept = 'ticket') {
  return `<ol class="td-queue">${rows.map((r) => QueueRow({ ...r, concept })).join('')}</ol>`;
}

/**
 * 목록 한 줄.
 * state: open | done | dropped. 해야하는데는 체크 대신 "했다" 버튼(목록에 남으니까).
 */
export function ItemRow({ title, kind = 'task', level = 3, meta = '', state = 'open', needsReview = false, source, concept = 'ticket' }) {
  const isShouldDo = kind === 'should_do';
  const lead = isShouldDo && state === 'open'
    ? ''
    : `<button class="td-check" type="button" aria-label="${state === 'open' ? '완료' : '다시 열기'}">${icon('check')}</button>`;
  const side = [
    needsReview ? `<span class="td-pill td-pill--review">${icon('bot')}확인 필요</span>` : '',
    state === 'dropped' ? '<span class="td-pill">그만둠</span>' : '',
    isShouldDo && state === 'open' ? Button({ label: '했다', variant: 'secondary', size: 'sm', iconName: 'check' }) : '',
  ].join('');
  const metaLine = [meta, source ? `${source}에서 넣음` : ''].filter(Boolean).join(' · ');
  return `<li class="${cx('td-row', levelClass(level), !lead && 'td-row--no-check', state === 'done' && 'is-done', state === 'dropped' && 'is-dropped', needsReview && 'needs-review')}">
  ${lead}
  <div class="td-row__body"><a class="td-row__title" href="#">${esc(title)}</a><p class="td-meta">${PriorityMark({ level, concept, kind })}${metaLine ? `<span>${esc(metaLine)}</span>` : ''}</p></div>
  <div class="td-row__side">${side}</div>
</li>`;
}

export function ItemList(rows = [], concept = 'ticket') {
  return `<ul class="td-list">${rows.map((r) => ItemRow({ ...r, concept })).join('')}</ul>`;
}

/** 목록 탭. 개수는 실제 개수. */
export function Tabs({ tabs = [], active } = {}) {
  return `<nav class="td-tabs" aria-label="목록 종류">${tabs
    .map((t) => `<a class="td-tab" href="#" ${t.key === active ? 'aria-current="page"' : ''}>${esc(t.label)}${t.count != null ? `<span class="td-tab__count">${esc(t.count)}</span>` : ''}</a>`)
    .join('')}</nav>`;
}

/** 한 줄로 넣기: 들은 말을 그대로. 서버가 할 일/해야하는데·급함을 대충 분류한다. */
export function QuickCapture({ value = '', hint = true } = {}) {
  return `<form class="td-capture" onsubmit="return false">
  <label class="td-visually-hidden" for="capture-text">한 줄로 넣기</label>
  <div class="td-capture__row">
    <input class="td-input" id="capture-text" name="text" value="${esc(value)}" placeholder="한 줄로 넣기  예: 아 운동해야 하는데" autocomplete="off">
    ${Button({ label: '넣기', variant: 'primary', type: 'submit' })}
  </div>
  ${hint ? '<p class="td-field__hint">"~해야 하는데"는 해야하는데로, "급"은 최우선으로 들어가요. 나중에 목록에서 고칠 수 있어요.</p>' : ''}
</form>`;
}
