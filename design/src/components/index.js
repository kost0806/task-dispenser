export * from './core.js';
export * from './controls.js';
export * from './parts.js';
export * from './lists.js';
export * from './shell.js';
export * from './gacha.js';
export * from './pairing.js';
export * from './bot.js';
export * from './variants.js';
export * from './screens.js';
export * from './widget.js';

import { enhancePrioritySlider, enhanceDateTime } from './controls.js';
import { enhanceGacha, enhanceDialogs } from './gacha.js';

/** 화면에 들어간 컴포넌트의 동작(슬라이더, 빠른 선택, 뽑기 체험)을 살린다. 서버 웹도 같은 함수를 쓴다. */
export function enhance(root = document) {
  enhancePrioritySlider(root);
  enhanceDateTime(root);
  enhanceGacha(root);
  enhanceDialogs(root);
}

/** HTML 문자열을 요소로 만들고 동작을 살린다(Storybook 용). */
export function mount(html) {
  const el = document.createElement('div');
  el.innerHTML = html;
  enhance(el);
  return el;
}
