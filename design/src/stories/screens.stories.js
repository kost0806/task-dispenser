import { NowScreen, EmptyScreen, AddScreen, ListScreen, WebConnectScreen, WebNowScreen, WebAddScreen, WebListScreen, WebDevicesScreen, WebHelpScreen, AppPairScreen, AppSignInScreen, mount } from '../components/index.js';

export default {
  title: '화면',
  parameters: { layout: 'centered', controls: { disable: true } },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);

export const AppBefore = { name: '앱 · 뽑기 전', render: () => frame(NowScreen({ state: 'before' })) };
export const AppDrawn = { name: '앱 · 뽑은 뒤', render: () => frame(NowScreen({ state: 'drawn' })) };
export const AppWhy = { name: '앱 · 왜 이렇게 나왔나요? (다이얼로그)', render: () => frame(NowScreen({ state: 'drawn', why: true })) };
export const AppFixed = { name: '앱 · 확정 (일정 시각)', render: () => frame(NowScreen({ state: 'fixed' })) };
export const AppShouldDo = { name: '앱 · 해야하는데가 나옴', render: () => frame(NowScreen({ state: 'should' })) };
export const AppEmpty = { name: '앱 · 빈 기계', render: () => frame(EmptyScreen()) };
export const AppAdd = { name: '앱 · 캡슐 넣기', render: () => frame(AddScreen()) };
export const AppList = { name: '앱 · 목록', render: () => frame(ListScreen({ tab: 'task' })) };
export const AppListShouldDo = { name: '앱 · 목록 (해야하는데)', render: () => frame(ListScreen({ tab: 'should_do' })) };
export const AppPair = { name: '앱 · 기기 연결 (코드 만듦)', render: () => frame(AppPairScreen({ state: 'code' })) };
export const AppPairDone = { name: '앱 · 기기 연결 (연결됨)', render: () => frame(AppPairScreen({ state: 'done' })) };
export const AppSignIn = { name: '앱 · 처음 시작 (구글 계정)', render: () => frame(AppSignInScreen()) };
// 이름은 바뀌었지만 export 이름(WebLogin)은 그대로 둔다: 스토리 주소와 달린 댓글 위치를 지키려고.
export const WebLogin = { name: '봇 웹 · 기기 연결', parameters: { layout: 'fullscreen' }, render: () => WebConnectScreen() };
export const WebConnectError = { name: '봇 웹 · 기기 연결 (틀린 코드)', parameters: { layout: 'fullscreen' }, render: () => WebConnectScreen({ code: '4829 1347', error: '코드가 맞지 않거나 시간이 지났어요. 앱에서 새 코드를 만들어 주세요.' }) };
export const WebNow = { name: '봇 웹 · 지금 할 일', parameters: { layout: 'fullscreen' }, render: () => WebNowScreen() };
export const WebNowBefore = { name: '봇 웹 · 뽑기 전', parameters: { layout: 'fullscreen' }, render: () => WebNowScreen({ state: 'before' }) };
export const WebAdd = { name: '봇 웹 · 넣기', parameters: { layout: 'fullscreen' }, render: () => WebAddScreen() };
export const WebList = { name: '봇 웹 · 목록', parameters: { layout: 'fullscreen' }, render: () => WebListScreen() };
export const WebHelp = { name: '봇 웹 · 사용법', parameters: { layout: 'fullscreen' }, render: () => WebHelpScreen() };
export const WebDevices = { name: '봇 웹 · 연결된 기기', parameters: { layout: 'fullscreen' }, render: () => WebDevicesScreen() };
