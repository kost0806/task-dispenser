import 'pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css';
import '../src/styles/tokens.css';
import '../src/styles/base.css';
import '../src/styles/components.css';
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
      return storyFn();
    },
  ],
  parameters: {
    layout: 'padded',
    controls: { expanded: true },
    options: { storySort: { order: ['소개', '파운데이션', '컴포넌트', '화면'] } },
  },
};

export default preview;
