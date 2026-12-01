import { GachaNowScreen, GachaEmptyScreen, AddScreen, ListScreen, GachaWebLoginScreen, GachaWebNowScreen, mount } from '../components/index.js';

export default {
  title: '시안 B · 가챠/화면',
  parameters: { layout: 'centered', controls: { disable: true } },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);

export const AppBefore = { name: '앱 · 뽑기 전', render: () => frame(GachaNowScreen({ state: 'before' })) };
export const AppDrawn = { name: '앱 · 뽑은 뒤', render: () => frame(GachaNowScreen({ state: 'drawn' })) };
export const AppFixed = { name: '앱 · 확정 (일정 시각)', render: () => frame(GachaNowScreen({ state: 'fixed' })) };
export const AppShouldDo = { name: '앱 · 해야하는데가 나옴', render: () => frame(GachaNowScreen({ state: 'should' })) };
export const AppEmpty = { name: '앱 · 빈 기계', render: () => frame(GachaEmptyScreen()) };
export const AppAdd = { name: '앱 · 캡슐 넣기', render: () => frame(AddScreen({ concept: 'gacha' })) };
export const AppList = { name: '앱 · 목록', render: () => frame(ListScreen({ tab: 'task', concept: 'gacha' })) };
export const WebLogin = { name: '웹 · 로그인 (피클)', parameters: { layout: 'fullscreen' }, render: () => GachaWebLoginScreen() };
export const WebNow = { name: '웹 · 뽑기 (피클)', parameters: { layout: 'fullscreen' }, render: () => mount(GachaWebNowScreen()) };
