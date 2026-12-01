import 'pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css';
import '../src/styles/tokens.css';
import '../src/styles/base.css';
import '../src/styles/components.css';
import '../src/styles/gacha.css';
import '../src/styles/storybook.css';

/** @type { import('@storybook/html-vite').Preview } */
const preview = {
  globalTypes: {
    theme: {
      description: '라이트/다크 테마',
      toolbar: {
        title: '테마',
        icon: 'mirror',
        items: [
          { value: 'light', title: '라이트' },
          { value: 'dark', title: '다크' },
        ],
        dynamicTitle: true,
      },
    },
  },
  initialGlobals: { theme: 'light' },
  decorators: [
    (storyFn, context) => {
      document.documentElement.dataset.theme = context.globals.theme;
      const out = storyFn();
      // 시안 B 는 캡슐 등급색과 잉크 상태색을 쓰도록 .td-gacha 로 감싼다
      if (!context.title.startsWith('시안 B')) return out;
      const wrap = document.createElement('div');
      wrap.className = 'td-gacha';
      if (typeof out === 'string') wrap.innerHTML = out;
      else wrap.append(out);
      return wrap;
    },
  ],
  parameters: {
    layout: 'padded',
    controls: { expanded: true },
    options: {
      storySort: {
        order: ['소개', '시안 B · 가챠', ['화면', '뽑기 기계', '뽑은 캡슐', '캡슐과 우선순위', '목록'], '시안 A · 번호표', ['화면', '번호표', '우선순위', '목록'], '공통'],
      },
    },
  },
};

export default preview;
