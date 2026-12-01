// 화면 단위 조합. 앱(휴대폰 틀)과 웹(사람·피클) 화면을 같은 컴포넌트로 만든다.
import { esc } from './core.js';
import { Button, KindSwitch, TextField, PrioritySlider, DateTimeField } from './controls.js';
import { Queue, ItemList, Tabs } from './lists.js';
import { AppBar, BottomNav, Fab, Notice, DeviceRow } from './shell.js';
import { ConnectForm, PairingPanel, SignInPanel } from './pairing.js';
import { BotPage, BotNow, BotCaptureForm, BotAddForm, BotTable, BotDevices, BotHelp } from './bot.js';
import { DrawResult, MachineStage, MachineStrip, EmptyMachine, WhyDialog } from './gacha.js';
import * as F from './fixtures.js';

const phone = ({ top, body, bottom = BottomNav(), fab = Fab(), overlay = '' }) =>
  `<div class="td-phone">${top}<main class="td-phone__body">${body}</main>${bottom}${fab ? `<div class="td-phone__fab">${fab}</div>` : ''}${overlay}</div>`;

const section = (title, content) => `<section class="td-section"><h2 class="td-section__title">${esc(title)}</h2>${content}</section>`;

/** 앱 · 뽑기. state: before(뽑기 전) | drawn(뽑은 뒤) | fixed(확정) | should(해야하는데가 나옴) */
export function NowScreen({ state = 'drawn', why = false } = {}) {
  const result = { drawn: F.DRAWN, fixed: F.FIXED, should: F.DRAWN_SHOULD_DO }[state];
  const body =
    state === 'before'
      ? [MachineStage({ capsules: F.CANDIDATES, poolSize: F.POOL.length })]
      : [
          state === 'drawn' ? Notice({ tone: 'review', text: '피클이 넣은 캡슐 1개를 확인해 주세요.', linkLabel: '목록에서 보기' }) : '',
          DrawResult({ ...result, whyOpen: false }),
          MachineStrip({ capsules: F.REMAINING }),
          section('다가오는 일정', Queue(F.UPCOMING)),
          '<div style="height:48px"></div>',
        ];
  const overlay = why ? `<div class="td-phone__overlay">${WhyDialog({ ...result, id: 'why-open', open: true })}</div>` : '';
  return phone({ top: AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL }), body: body.join(''), overlay });
}

/** 앱 · 빈 기계 */
export function EmptyScreen() {
  return phone({
    top: AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL }),
    fab: '',
    body: EmptyMachine({ nextSchedule: '내일 14:00 치과' }),
  });
}

/** 앱 · 캡슐 넣기 / 수정 */
export function AddScreen({ level = 4, kind = 'task' } = {}) {
  const close = Button({ variant: 'ghost', iconName: 'x', attrs: 'aria-label="닫기"' });
  return phone({
    top: AppBar({ title: '캡슐 넣기', action: close }),
    bottom: `<div style="padding: 12px 16px; border-top: 1px solid var(--td-line)">${Button({ label: '기계에 넣기', variant: 'primary', block: true, type: 'submit' })}</div>`,
    fab: '',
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
    bottom: BottomNav({ active: 'list' }),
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
  const back = Button({ variant: 'ghost', iconName: 'x', attrs: 'aria-label="닫기"' });
  return phone({
    top: AppBar({ title: '기기 연결', action: back }),
    bottom: BottomNav({ active: 'settings' }),
    fab: '',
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
    top: '',
    bottom: '',
    fab: '',
    body: `<div style="padding-top: 72px">${SignInPanel({ error })}</div>`,
  });
}

/** 봇 웹 · 지금 할 일. state: drawn | before */
export function WebNowScreen({ state = 'drawn' } = {}) {
  return BotPage({
    title: '지금 할 일',
    active: 'now',
    body: [BotNow({ draw: state === 'before' ? null : { ...F.DRAWN_PICKLE, id: 'ktx' }, snoozeOptions: F.SNOOZE_OPTIONS }), BotCaptureForm()].join(''),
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
