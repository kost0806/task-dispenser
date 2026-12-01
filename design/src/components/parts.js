// 작은 조각: 메타 줄, 점수 내역, 미루기 메뉴.
import { esc, cx, icon } from './core.js';

/** 메타 한 줄: 일정·마감·예상 시간·출처. urgent 면 위험색. */
export function MetaList(items = []) {
  if (!items.length) return '';
  return `<ul class="td-meta">${items
    .map((m) => `<li class="${cx('td-meta__item', m.urgent && 'td-meta__item--urgent')}">${m.icon ? icon(m.icon) : ''}<span>${esc(m.text)}</span></li>`)
    .join('')}</ul>`;
}

/** 점수 내역 한 줄: "+109 마감까지 3시간 · +75 우선순위 높음". 큰 점수부터. */
export function ReasonLine(reasons = []) {
  return `<p class="td-reasons">${reasons.map((r) => `<span><strong>+${esc(r.points)}</strong>${esc(r.label)}</span>`).join('')}</p>`;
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
