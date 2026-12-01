// 버튼, 열기 미터, 우선순위 슬라이더, 종류 선택, 입력칸.
import { esc, cx, icon, LEVELS, levelLabel, levelClass } from './core.js';

/**
 * 버튼.
 * variant: primary(잉크 채움, 화면당 하나) | secondary | ghost | danger | link
 */
export function Button({ label, variant = 'primary', size = 'md', iconName, block = false, disabled = false, type = 'button', href, attrs = '' } = {}) {
  const className = cx('td-btn', `td-btn--${variant}`, size === 'sm' && 'td-btn--sm', block && 'td-btn--block', !label && 'td-btn--icon');
  const inner = `${iconName ? icon(iconName) : ''}${label ? `<span>${esc(label)}</span>` : ''}`;
  if (href) return `<a class="${className}" href="${esc(href)}" ${disabled ? 'aria-disabled="true"' : ''} ${attrs}>${inner}</a>`;
  return `<button class="${className}" type="${type}" ${disabled ? 'disabled' : ''} ${attrs}>${inner}</button>`;
}

/**
 * 열기 미터: 우선순위를 막대 5칸 + 글자로 보여준다. 색만으로 구분하지 않도록 막대 개수와 라벨을 늘 함께 쓴다.
 */
export function HeatMeter({ level = 3, showLabel = true, showNumber = false, size = 'md', solid = false } = {}) {
  const bars = LEVELS.map((l) => `<span class="${cx('td-heat__bar', l.level <= level && 'is-on')}"></span>`).join('');
  const text = showLabel ? `<span>${esc(levelLabel(level))}${showNumber ? ` ${level}` : ''}</span>` : '';
  return `<span class="${cx('td-heat', levelClass(level), size === 'sm' && 'td-heat--sm', solid && 'td-heat--solid')}" title="우선순위 ${esc(levelLabel(level))} (${level})"><span class="td-heat__bars" aria-hidden="true">${bars}</span>${text}${showLabel ? '' : `<span class="td-visually-hidden">우선순위 ${esc(levelLabel(level))}</span>`}</span>`;
}

/**
 * 우선순위 슬라이더. 왼쪽 언젠가(1) → 오른쪽 최우선(5).
 * - JS 없이도 range 입력만으로 동작한다(폼 전송 값 = 1~5).
 * - enhanceHeatSlider() 가 색·라벨·눈금 버튼을 살린다. 눈금 버튼은 브라우저 에이전트가 누르기 쉬운 대체 입력.
 */
/** 별 5개 (가챠 등급). */
export function Stars({ level = 3, size = 'md' } = {}) {
  const star = (on) => `<svg class="${cx('td-star', on && 'is-on')}" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.8l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 16.8l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z"/></svg>`;
  return `<span class="${cx('td-stars', size === 'lg' && 'td-stars--lg')}" role="img" aria-label="별 ${level}개">${LEVELS.map((l) => star(l.level <= level)).join('')}</span>`;
}

/** 캡슐(알). 윗반 색이 우선순위. 해야하는데는 윗반에 사선 무늬. */
export function Capsule({ level = 3, size = 'md', kind = 'task', open = false } = {}) {
  return `<span class="${cx('td-capsule', size !== 'md' && `td-capsule--${size}`, levelClass(level), kind === 'should_do' && 'td-capsule--should', open && 'is-open')}" aria-hidden="true"><span class="td-capsule__top"></span><span class="td-capsule__bottom"></span></span>`;
}

/**
 * 우선순위 표시. 시안마다 모양이 다르다.
 * - ticket(시안 A): 열기 미터(막대 5칸) + 라벨
 * - gacha(시안 B): 캡슐 + 별 + 라벨
 */
export function PriorityMark({ level = 3, concept = 'ticket', size = 'sm', kind = 'task', showLabel = true } = {}) {
  if (concept !== 'gacha') return HeatMeter({ level, size, showLabel });
  return `<span class="${cx('td-pmark', size === 'sm' && 'td-pmark--sm', levelClass(level))}" title="우선순위 ${esc(levelLabel(level))} (${level})">${Capsule({ level, size: size === 'sm' ? 'xs' : 'sm', kind })}${Stars({ level })}${showLabel ? `<span>${esc(levelLabel(level))}</span>` : ''}</span>`;
}

export function HeatSlider({ level = 3, name = 'priority', id = 'priority', label = '우선순위', concept = 'ticket' } = {}) {
  const ticks = LEVELS.map(
    (l) => `<button type="button" class="td-slider__tick ${levelClass(l.level)}" data-level="${l.level}" aria-pressed="${l.level === level}" aria-label="우선순위를 ${esc(l.label)}(${l.level})로">${esc(l.label)}</button>`,
  ).join('');
  return `<div class="${cx('td-slider', levelClass(level))}" data-td-slider style="--level:${level}">
  <div class="td-slider__head">
    <label class="td-field__label" for="${esc(id)}">${esc(label)}</label>
    <output class="td-slider__value" for="${esc(id)}" data-td-slider-value>${concept === 'gacha' ? `${Capsule({ level, size: 'sm' })}${Stars({ level })}` : HeatMeter({ level, showLabel: false })}<span data-td-slider-label>${esc(levelLabel(level))}</span><span class="td-slider__num">${level}/5</span></output>
  </div>
  <div class="td-slider__rail">
    <input class="td-slider__input" type="range" id="${esc(id)}" name="${esc(name)}" min="1" max="5" step="1" value="${level}" aria-valuetext="${esc(levelLabel(level))}">
  </div>
  <div class="td-slider__ticks" role="group" aria-label="우선순위 바로 고르기">${ticks}</div>
</div>`;
}

/** 슬라이더 살리기: 값이 바뀌면 색·라벨·미터·눈금을 맞춘다. */
export function enhanceHeatSlider(root) {
  root.querySelectorAll('[data-td-slider]').forEach((el) => {
    if (el.dataset.tdReady) return;
    el.dataset.tdReady = '1';
    const input = el.querySelector('input[type=range]');
    const sync = () => {
      const v = Number(input.value);
      el.className = el.className.replace(/td-l\d/, levelClass(v));
      el.style.setProperty('--level', v);
      input.setAttribute('aria-valuetext', levelLabel(v));
      el.querySelector('[data-td-slider-label]').textContent = levelLabel(v);
      el.querySelector('.td-slider__num').textContent = `${v}/5`;
      el.querySelectorAll('.td-slider__value .td-heat__bar, .td-slider__value .td-star').forEach((b, i) => b.classList.toggle('is-on', i < v));
      el.querySelectorAll('.td-slider__value .td-capsule').forEach((c) => (c.className = c.className.replace(/td-l\d/, levelClass(v))));
      el.querySelectorAll('.td-slider__tick').forEach((t) => t.setAttribute('aria-pressed', String(Number(t.dataset.level) === v)));
    };
    input.addEventListener('input', sync);
    el.querySelectorAll('.td-slider__tick').forEach((t) =>
      t.addEventListener('click', () => {
        input.value = t.dataset.level;
        sync();
        input.dispatchEvent(new Event('change', { bubbles: true }));
      }),
    );
    sync();
  });
}

/** 종류 선택: 할 일 / 해야하는데. 라디오 두 개라 JS 없이 동작. */
export function KindSwitch({ value = 'task', name = 'kind' } = {}) {
  const opt = (v, title, desc) => `<label class="td-segment__option"><input type="radio" name="${esc(name)}" value="${v}" id="${esc(name)}-${v}" ${value === v ? 'checked' : ''}><span class="td-segment__title">${title}</span><span class="td-segment__desc">${desc}</span></label>`;
  return `<fieldset class="td-segment"><legend class="td-field__label">종류</legend><div class="td-segment__options">${opt('task', '할 일', '일정·마감이 있는 일')}${opt('should_do', '해야하는데', '기한 없는 다짐')}</div></fieldset>`;
}

/** 입력칸. multiline 이면 textarea. */
export function TextField({ id, label, value = '', placeholder = '', hint, error, multiline = false, optional = false, type = 'text', attrs = '' } = {}) {
  const describedBy = hint || error ? `aria-describedby="${esc(id)}-desc"` : '';
  const control = multiline
    ? `<textarea class="td-input" id="${esc(id)}" name="${esc(id)}" placeholder="${esc(placeholder)}" ${describedBy} ${attrs}>${esc(value)}</textarea>`
    : `<input class="td-input" type="${esc(type)}" id="${esc(id)}" name="${esc(id)}" value="${esc(value)}" placeholder="${esc(placeholder)}" ${describedBy} ${error ? 'aria-invalid="true"' : ''} ${attrs}>`;
  const desc = error
    ? `<p class="td-field__error" id="${esc(id)}-desc">${esc(error)}</p>`
    : hint ? `<p class="td-field__hint" id="${esc(id)}-desc">${esc(hint)}</p>` : '';
  return `<div class="${cx('td-field', error && 'td-field--error')}"><label class="td-field__label" for="${esc(id)}">${esc(label)}${optional ? '<span class="td-field__optional">선택</span>' : ''}</label>${control}${desc}</div>`;
}

/**
 * 날짜·시간 칸. 브라우저 기본 datetime-local + 지우기 + 빠른 선택 칩.
 * 빠른 선택 칩은 enhanceDateTime() 이 값을 채운다(에이전트도 칩을 누르면 된다).
 */
export function DateTimeField({ id, label, value = '', hint, quickPicks = [] } = {}) {
  const picks = quickPicks.length
    ? `<div class="td-quickpicks" role="group" aria-label="${esc(label)} 빠르게 고르기">${quickPicks
        .map((p) => `<button type="button" class="td-quickpick" data-td-set="${esc(p.value)}" data-td-target="${esc(id)}">${esc(p.label)}</button>`)
        .join('')}</div>`
    : '';
  return `<div class="td-field"><label class="td-field__label" for="${esc(id)}">${esc(label)}<span class="td-field__optional">선택</span></label>
  <div class="td-datetime"><input class="td-input" type="datetime-local" id="${esc(id)}" name="${esc(id)}" value="${esc(value)}">${Button({ variant: 'ghost', iconName: 'x', attrs: `aria-label="${esc(label)} 지우기" data-td-clear="${esc(id)}"` })}</div>
  ${picks}${hint ? `<p class="td-field__hint">${esc(hint)}</p>` : ''}</div>`;
}

export function enhanceDateTime(root) {
  root.querySelectorAll('[data-td-set]').forEach((b) => {
    b.addEventListener('click', () => {
      const input = root.querySelector(`#${CSS.escape(b.dataset.tdTarget)}`);
      if (input) input.value = b.dataset.tdSet;
    });
  });
  root.querySelectorAll('[data-td-clear]').forEach((b) => {
    b.addEventListener('click', () => {
      const input = root.querySelector(`#${CSS.escape(b.dataset.tdClear)}`);
      if (input) input.value = '';
    });
  });
}
