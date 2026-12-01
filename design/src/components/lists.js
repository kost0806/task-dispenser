// 다가오는 일정 줄, 목록 줄, 탭, 한 줄로 넣기. 상자 없이 가는 선으로만 나눈다.
import { esc, cx, icon, levelClass } from './core.js';
import { Button, PriorityMark } from './controls.js';

/** 짧은 줄 (다가오는 일정 등). side 는 오른쪽 글자(예: "내일 14:00"). */
export function QueueRow({ title, level = 3, meta = '', side = '', kind = 'task' }) {
  return `<li class="${cx('td-queue-row', levelClass(level))}">
  <div class="td-queue-row__body"><a class="td-queue-row__title" href="#">${esc(title)}</a><p class="td-meta">${PriorityMark({ level, kind })}${meta ? `<span>${esc(meta)}</span>` : ''}</p></div>
  <span class="td-queue-row__side">${esc(side)}</span>
</li>`;
}

export function Queue(rows = []) {
  return `<ol class="td-queue">${rows.map(QueueRow).join('')}</ol>`;
}

/**
 * 목록 한 줄.
 * state: open | done | dropped. 해야하는데는 체크 대신 "완료" 버튼(완료해도 목록에 남으니까).
 */
export function ItemRow({ title, kind = 'task', level = 3, meta = '', state = 'open', needsReview = false, source }) {
  const isShouldDo = kind === 'should_do';
  // 아이콘만 있는 체크 원 대신 글자 버튼(DESIGN.md 원칙 7). 끝낸 것은 "다시 열기".
  const lead = '';
  const side = [
    needsReview ? `<span class="td-pill">${icon('bot')}확인 필요</span>` : '',
    state === 'dropped' ? '<span class="td-pill">그만둠</span>' : '',
    state === 'open'
      ? Button({ label: '완료', variant: 'secondary', size: 'sm', iconName: 'check' })
      : Button({ label: '다시 열기', variant: 'ghost', size: 'sm' }),
  ].join('');
  const metaLine = [meta, source ? `${source}에서 넣음` : ''].filter(Boolean).join(' · ');
  return `<li class="${cx('td-row', levelClass(level), !lead && 'td-row--no-check', state === 'done' && 'is-done', state === 'dropped' && 'is-dropped')}">
  ${lead}
  <div class="td-row__body"><a class="td-row__title" href="#">${esc(title)}</a><p class="td-meta">${PriorityMark({ level, kind })}${metaLine ? `<span>${esc(metaLine)}</span>` : ''}</p></div>
  <div class="td-row__side">${side}</div>
</li>`;
}

export function ItemList(rows = []) {
  return `<ul class="td-list">${rows.map(ItemRow).join('')}</ul>`;
}

/** 목록 탭. 개수는 실제 개수. */
export function Tabs({ tabs = [], active } = {}) {
  return `<nav class="td-tabs" aria-label="목록 종류">${tabs
    .map((t) => `<a class="td-tab" href="#" ${t.key === active ? 'aria-current="page"' : ''}>${esc(t.label)}${t.count != null ? `<span class="td-tab__count">${esc(t.count)}</span>` : ''}</a>`)
    .join('')}</nav>`;
}

/** 한 줄로 넣기: 들은 말을 그대로. 서버가 할 일/해야하는데·급함을 대충 분류한다. */
