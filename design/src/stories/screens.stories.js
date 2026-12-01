import { NowScreen, EmptyScreen, AddScreen, ListScreen, WebLoginScreen, WebNowScreen, WebDevicesScreen, mount } from '../components/index.js';

export default {
  title: '화면',
  parameters: { layout: 'centered', controls: { disable: true } },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);

export const AppBefore = { name: '앱 · 뽑기 전', render: () => frame(NowScreen({ state: 'before' })) };
export const AppDrawn = { name: '앱 · 뽑은 뒤', render: () => frame(NowScreen({ state: 'drawn' })) };
export const AppFixed = { name: '앱 · 확정 (일정 시각)', render: () => frame(NowScreen({ state: 'fixed' })) };
export const AppShouldDo = { name: '앱 · 해야하는데가 나옴', render: () => frame(NowScreen({ state: 'should' })) };
export const AppEmpty = { name: '앱 · 빈 기계', render: () => frame(EmptyScreen()) };
export const AppAdd = { name: '앱 · 캡슐 넣기', render: () => frame(AddScreen()) };
export const AppList = { name: '앱 · 목록', render: () => frame(ListScreen({ tab: 'task' })) };
export const AppListShouldDo = { name: '앱 · 목록 (해야하는데)', render: () => frame(ListScreen({ tab: 'should_do' })) };
export const WebLogin = { name: '웹 · 로그인 (피클)', parameters: { layout: 'fullscreen' }, render: () => WebLoginScreen() };
export const WebNow = { name: '웹 · 뽑기 (피클)', parameters: { layout: 'fullscreen' }, render: () => mount(WebNowScreen()) };
export const WebDevices = { name: '웹 · 로그인된 기기', parameters: { layout: 'fullscreen' }, render: () => WebDevicesScreen() };
