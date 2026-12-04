// 화면 단위 조합. 앱(휴대폰 틀)과 봇 웹 화면을 같은 컴포넌트로 만든다.
// 앱 화면은 DESIGN.md 를 따른다: 탭 막대·캡슐 넣기는 콘텐츠 위에 떠 있고, 색 채운 주 버튼은 화면에 하나,
// 엄지가 닿는 아래쪽(탭 막대 바로 위)에 크게. 아이콘만 있는 버튼 없음.
import { esc, cx } from './core.js';
import { Button, KindSwitch, TextField, PrioritySlider, DateTimeField } from './controls.js';
import { Queue, ItemList, Tabs } from './lists.js';
import { AppBar, AppDock, Notice, DeviceRow } from './shell.js';
import { ConnectForm, PairingPanel, SignInPanel } from './pairing.js';
import { BotPage, BotNow, BotCaptureForm, BotAddForm, BotTable, BotDevices, BotHelp } from './bot.js';
import { DrawResult, DrawActions, MachineStage, MachineStrip, EmptyMachine, WhyDialog } from './gacha.js';
import * as F from './fixtures.js';

/**
 * 휴대폰 틀.
 * nav: 떠 있는 탭 막대에서 고른 탭(false 면 탭 막대 없음: 넣기·처음 시작). add: 탭 막대 바로 위 오른쪽의 캡슐 넣기.
 * actions: 이 화면의 동작(주 버튼 포함). 탭 막대 위(캡슐 넣기가 있으면 그 위), 엄지가 닿는 곳에 고정.
 * bottom: 탭 막대 대신 화면 아래에 붙는 영역(넣기 화면의 "기계에 넣기").
 * fill: 본문을 세로로 채워 마지막 요소(주 버튼)를 아래로 민다.
 */
const phone = ({ top = '', body, nav = 'now', add = true, actions = '', bottom = '', overlay = '', fill = false }) => {
  const dock = nav ? AppDock({ active: nav, add }) : '';
  return `<div class="${cx('td-phone', dock && 'td-phone--dock', dock && add && 'td-phone--add', actions && 'td-phone--actions')}">${top}<main class="${cx('td-phone__body', fill && 'td-phone__body--fill')}">${body}</main>${bottom}${actions ? `<div class="td-phone__actions">${actions}</div>` : ''}${dock}${overlay}</div>`;
};

const section = (title, content) => `<section class="td-section"><h2 class="td-section__title">${esc(title)}</h2>${content}</section>`;
const closeButton = () => Button({ label: '닫기', variant: 'ghost' });

/** 앱 · 뽑기. state: before(뽑기 전) | drawn(뽑은 뒤) | fixed(확정) | should(해야하는데가 나옴) */
export function NowScreen({ state = 'drawn', why = false } = {}) {
  const top = AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL });
  if (state === 'before') {
    return phone({ top, body: MachineStage({ capsules: F.CANDIDATES, poolSize: F.POOL.length }), fill: true });
  }
  const result = { drawn: F.DRAWN, fixed: F.FIXED, should: F.DRAWN_SHOULD_DO }[state];
  const body = [
    state === 'drawn' ? Notice({ tone: 'review', text: '피클이 넣은 캡슐 1개를 확인해 주세요.', linkLabel: '목록에서 보기' }) : '',
    DrawResult({ ...result, actions: false }),
    MachineStrip({ capsules: F.REMAINING }),
    section('다가오는 일정', Queue(F.UPCOMING)),
  ];
  const actions = DrawActions({
    snoozeOptions: result.snoozeOptions,
    rerollsLeft: result.rerollsLeft,
    canReroll: (result.pool ?? []).length > 1,
    menuUp: true,
  });
  const overlay = why ? `<div class="td-phone__overlay">${WhyDialog({ ...result, id: 'why-open', open: true })}</div>` : '';
  return phone({ top, body: body.join(''), actions, overlay });
}

/** 앱 · 빈 기계. 할 일은 캡슐 넣기(탭 막대 옆)로 넣는다. */
export function EmptyScreen() {
  return phone({
    top: AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL }),
    body: EmptyMachine({ nextSchedule: '내일 14:00 치과' }),
  });
}

/** 앱 · 캡슐 넣기 / 수정 */
export function AddScreen({ level = 4, kind = 'task' } = {}) {
  return phone({
    top: AppBar({ title: '캡슐 넣기', action: closeButton() }),
    nav: false,
    bottom: `<div class="td-phone__bottom">${Button({ label: '기계에 넣기', variant: 'primary', size: 'lg', block: true, type: 'submit' })}</div>`,
    body: `<form class="td-section" style="gap: 24px" onsubmit="return false">
      ${KindSwitch({ value: kind })}
      ${TextField({ id: 'title', label: '제목', value: '분기 보고서 제출', placeholder: '예: 분기 보고서 제출 / 운동해야 하는데' })}
      ${PrioritySlider({ level })}
      ${DateTimeField({
        id: 'scheduled_at',
        label: '일정 (이 시각에 시작)',
        quickPicks: [
          { label: '오늘 저녁 7시', value: '2026-12-01T19:00' },
          { label: '내일 오전 9시', value: '2026-12-02T09:00' },
          { label: '토요일 10시', value: '2026-12-05T10:00' },
        ],
      })}
      ${DateTimeField({
        id: 'due_at',
        label: '마감',
        value: '2026-12-01T18:00',
        quickPicks: [
          { label: '오늘 18:00', value: '2026-12-01T18:00' },
          { label: '내일 18:00', value: '2026-12-02T18:00' },
          { label: '금요일 18:00', value: '2026-12-04T18:00' },
        ],
      })}
      ${TextField({ id: 'estimated_minutes', label: '예상 소요 시간(분)', type: 'number', value: '60', optional: true })}
      ${TextField({ id: 'note', label: '메모', multiline: true, optional: true, placeholder: '필요한 자료, 링크 등' })}
    </form>`,
  });
}

/** 앱 · 목록 */
export function ListScreen({ tab = 'task' } = {}) {
  const rows = { task: F.LIST_TASKS, should_do: F.LIST_SHOULD_DO, done: F.LIST_FINISHED }[tab];
  return phone({
    top: AppBar({ title: '목록' }),
    nav: 'list',
    body: [
      Tabs({
        active: tab,
        tabs: [
          { key: 'task', label: '할 일', count: F.LIST_TASKS.length },
          { key: 'should_do', label: '해야하는데', count: F.LIST_SHOULD_DO.length },
          { key: 'done', label: '끝낸 것', count: F.LIST_FINISHED.length },
        ],
      }),
      ItemList(rows),
    ].join(''),
  });
}

/** 봇 웹 · 기기 연결 (피클이 /connect?device=pickle 로 여는 화면). 비밀번호 대신 앱에서 만든 코드. */
export function WebConnectScreen({ error, code = '' } = {}) {
  return BotPage({ title: '기기 연결', nav: false, body: `<div style="max-width: 420px">${ConnectForm({ device: 'pickle', error, code })}</div>` });
}

/** 앱 · 설정 → 기기 연결. 코드를 만들고, 연결된 기기를 관리한다. */
const BOT_DEVICES = F.DEVICES.filter((d) => d.kind !== 'api');

export function AppPairScreen({ state = 'code' } = {}) {
  return phone({
    top: AppBar({ title: '기기 연결', action: closeButton() }),
    nav: 'settings',
    add: false,
    body: [
      PairingPanel({ state }),
      // 앱(구글 계정 주인)은 기기가 아니라 주인이라 목록에 없다. 연결된 기기 = 코드로 붙인 봇 브라우저.
      section('연결된 기기', `<ul class="td-list">${BOT_DEVICES.map((d) => DeviceRow({ ...d, current: false })).join('')}</ul>`),
    ].join(''),
  });
}

/** 앱 · 처음 시작 (구글 계정으로 들어오기). */
export function AppSignInScreen({ error } = {}) {
  return phone({
    nav: false,
    fill: true,
    body: SignInPanel({ error, screen: true }),
  });
}

/** 봇 웹 · 지금 할 일. state: drawn | before */
export function WebNowScreen({ state = 'drawn' } = {}) {
  return BotPage({
    title: '지금 할 일',
    active: 'now',
    body: [BotNow({ draw: state === 'before' ? null : { ...F.DRAWN_PICKLE, id: 'ktx' } }), BotCaptureForm()].join(''),
  });
}

/** 봇 웹 · 넣기 */
export function WebAddScreen() {
  return BotPage({ title: '넣기', active: 'add', body: BotAddForm() });
}

/** 봇 웹 · 목록 */
export function WebListScreen() {
  return BotPage({ title: '목록', active: 'list', body: `<div class="td-bot__scroll">${BotTable([...F.LIST_TASKS, ...F.LIST_SHOULD_DO])}</div>` });
}

/** 봇 웹 · 사용법 (봇이 처음 읽는 화면) */
export function WebHelpScreen() {
  return BotPage({ title: '사용법 (AI 비서용)', active: 'help', body: BotHelp() });
}

/** 봇 웹 · 연결된 기기 */
export function WebDevicesScreen() {
  return BotPage({
    title: '연결된 기기',
    active: 'devices',
    body: `<p>이 브라우저의 저장소를 지우거나 앱에서 끊을 때까지 연결돼 있어요. 다른 기기를 끊거나 새 기기를 붙이는 건 휴대폰 앱의 설정 → 기기 연결에서 해요.</p><div class="td-bot__scroll">${BotDevices(BOT_DEVICES)}</div>`,
  });
}
