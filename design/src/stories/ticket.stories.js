import { Ticket, EmptyDispenser, SnoozeMenu, ReasonList } from '../components/index.js';
import * as F from '../components/fixtures.js';

const onPaper = (html) => `<div class="sb-canvas-paper" style="max-width: 440px">${html}</div>`;

export default {
  title: '시안 A · 번호표/번호표',
  tags: ['autodocs'],
  render: (args) => onPaper(Ticket(args)),
  args: F.DUE_SOON,
  argTypes: {
    kind: { control: 'inline-radio', options: ['task', 'should_do'] },
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    status: { control: 'inline-radio', options: [undefined, 'now', 'overdue', 'review'] },
  },
  parameters: {
    docs: {
      description: {
        component:
          '지금 할 일 하나를 크게 보여주는 번호표. 한 화면에 하나만 둔다. 윗부분(인쇄부)은 무엇을 해야 하는지, 절취선 아래(밑동)는 왜 지금인지와 할 수 있는 동작. 우선순위 색은 미터·점수 숫자에만 쓰고 카드 바탕은 늘 종이색이다. 양옆 노치는 화면 바탕색(--td-bg)으로 뚫는다. 다른 바탕 위에 올리면 --td-ticket-notch 를 그 색으로 지정한다.',
      },
    },
  },
};

export const DueSoon = { name: '마감 임박', args: F.DUE_SOON };
export const ScheduleNow = { name: '지금 일정', args: F.SCHEDULE_NOW };
export const Overdue = { name: '마감 지남', args: F.OVERDUE };
export const ShouldDo = { name: '해야하는데', args: F.SHOULD_DO };
export const FromPickle = { name: '피클이 넣음 (확인 필요)', args: F.FROM_PICKLE };
export const SnoozeOpen = {
  name: '미루기 메뉴 열림',
  args: { ...F.DUE_SOON, snoozeOpen: true },
  render: (args) => onPaper(`${Ticket(args)}<div style="height: 160px"></div>`),
};
export const Empty = {
  name: '할 일 없음',
  render: () => onPaper(EmptyDispenser({ nextSchedule: '내일 14:00 치과', skipped: 2 })),
};
export const Reasons = {
  name: '점수 내역만',
  render: () => ReasonList(F.DUE_SOON.reasons),
};
export const Snooze = {
  name: '미루기 메뉴만',
  render: () => `<div style="height: 260px">${SnoozeMenu({ options: F.SNOOZE_OPTIONS, open: true })}</div>`,
};
