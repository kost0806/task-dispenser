import { NowScreen, EmptyScreen, AddScreen, ListScreen, WebLoginScreen, WebNowScreen, WebDevicesScreen, mount } from '../components/index.js';
import * as F from '../components/fixtures.js';

export default {
  title: '시안 A · 번호표/화면',
  parameters: { layout: 'centered', controls: { disable: true } },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);

export const AppNow = { name: '앱 · 지금 할 일', render: () => frame(NowScreen()) };
export const AppNowSchedule = { name: '앱 · 지금 할 일 (일정 시각)', render: () => frame(NowScreen({ ticket: F.SCHEDULE_NOW, review: 0 })) };
export const AppNowShouldDo = { name: '앱 · 지금 할 일 (해야하는데)', render: () => frame(NowScreen({ ticket: F.SHOULD_DO, review: 0 })) };
export const AppEmpty = { name: '앱 · 할 일 없음', render: () => frame(EmptyScreen()) };
export const AppAdd = { name: '앱 · 넣기', render: () => frame(AddScreen()) };
export const AppList = { name: '앱 · 목록', render: () => frame(ListScreen({ tab: 'task' })) };
export const AppListShouldDo = { name: '앱 · 목록 (해야하는데)', render: () => frame(ListScreen({ tab: 'should_do' })) };

export const WebLogin = { name: '웹 · 로그인 (피클)', parameters: { layout: 'fullscreen' }, render: () => WebLoginScreen() };
export const WebNow = { name: '웹 · 지금 할 일', parameters: { layout: 'fullscreen' }, render: () => mount(WebNowScreen()) };
export const WebDevices = { name: '웹 · 로그인된 기기', parameters: { layout: 'fullscreen' }, render: () => WebDevicesScreen() };
