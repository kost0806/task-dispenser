// 화면 단위 조합. 앱(휴대폰 틀)과 웹(사람·피클) 화면을 같은 컴포넌트로 만든다.
import { esc } from './core.js';
import { Button, KindSwitch, TextField, PrioritySlider, DateTimeField } from './controls.js';
import { Queue, ItemList, Tabs, QuickCapture } from './lists.js';
import { AppBar, BottomNav, TopNav, Fab, Notice, LoginForm, DeviceRow } from './shell.js';
import { DrawResult, MachineStage, MachineStrip, EmptyMachine } from './gacha.js';
import * as F from './fixtures.js';

const phone = ({ top, body, bottom = BottomNav(), fab = Fab() }) =>
  `<div class="td-phone">${top}<main class="td-phone__body">${body}</main>${bottom}${fab ? `<div class="td-phone__fab">${fab}</div>` : ''}</div>`;

const section = (title, content) => `<section class="td-section"><h2 class="td-section__title">${esc(title)}</h2>${content}</section>`;

/** 앱 · 뽑기. state: before(뽑기 전) | drawn(뽑은 뒤) | fixed(확정) | should(해야하는데가 나옴) */
export function NowScreen({ state = 'drawn' } = {}) {
  const result = { drawn: F.DRAWN, fixed: F.FIXED, should: F.DRAWN_SHOULD_DO }[state];
  const body =
    state === 'before'
      ? [MachineStage({ capsules: F.CANDIDATES, poolSize: F.POOL.length }), QuickCapture({ hint: false })]
      : [
          state === 'drawn' ? Notice({ tone: 'review', text: '피클이 넣은 캡슐 1개를 확인해 주세요.', linkLabel: '목록에서 보기' }) : '',
          DrawResult(result),
          MachineStrip({ capsules: F.REMAINING }),
          QuickCapture({ hint: false }),
          section('다가오는 일정', Queue(F.UPCOMING)),
          '<div style="height:48px"></div>',
        ];
  return phone({ top: AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL }), body: body.join('') });
}

/** 앱 · 빈 기계 */
export function EmptyScreen() {
  return phone({
    top: AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL }),
    fab: '',
    body: [EmptyMachine({ nextSchedule: '내일 14:00 치과' }), QuickCapture({})].join(''),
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

/** 웹 · 로그인 (피클이 /login?device=pickle 로 띄우는 화면) */
export function WebLoginScreen({ error } = {}) {
  return `<div class="td-web" style="display:grid; place-items:center; min-height: 720px; padding: 24px 16px">
  <div style="width: 100%; max-width: 380px">${LoginForm({ device: 'pickle', error })}</div>
</div>`;
}

/** 웹 · 뽑기 (사람·피클 공용) */
export function WebNowScreen() {
  return `<div class="td-web">${TopNav({ active: 'now' })}<main class="td-web__main">
  ${Notice({ tone: 'success', text: '로그인했어요. 이 브라우저는 계속 로그인돼 있어요.' })}
  ${DrawResult(F.DRAWN_PICKLE)}
  ${MachineStrip({ capsules: F.REMAINING })}
  ${QuickCapture({})}
</main></div>`;
}

/** 웹 · 로그인된 기기 */
export function WebDevicesScreen() {
  return `<div class="td-web">${TopNav({ active: 'settings' })}<main class="td-web__main">
  <div class="td-section"><h1 class="td-text-title">로그인된 기기</h1><p class="td-field__hint">한 번 로그인한 기기는 계속 쓸 수 있어요. 90일 동안 안 쓰면 자동으로 로그아웃돼요.</p></div>
  <ul class="td-list">${F.DEVICES.map(DeviceRow).join('')}</ul>
  ${Button({ label: '이 기기에서 로그아웃', variant: 'danger', iconName: 'logout' })}
</main></div>`;
}
