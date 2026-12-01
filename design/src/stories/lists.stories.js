import { Queue, ItemList, ItemRow, Tabs, QuickCapture } from '../components/index.js';
import * as F from '../components/fixtures.js';

const narrow = (html) => `<div style="max-width: 420px">${html}</div>`;

export default {
  title: '컴포넌트/목록',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '목록은 상자 없이 가는 선으로만 나눈다. 할 일은 체크 원, 해야하는데는 "했다" 버튼(했다고 해도 목록에 남으니까). 우선순위는 작은 캡슐 + 별 + 라벨. 봇·공유로 들어온 항목에는 "확인 필요" 표시가 붙고, 열어서 저장하면 사라진다.',
      },
    },
  },
};

export const Tasks = { name: '할 일 목록', render: () => narrow(ItemList(F.LIST_TASKS)) };
export const ShouldDos = { name: '해야하는데 목록', render: () => narrow(ItemList(F.LIST_SHOULD_DO)) };
export const Finished = { name: '끝낸 것', render: () => narrow(ItemList(F.LIST_FINISHED)) };
export const Row = {
  name: '목록 줄',
  args: { title: '분기 보고서 제출', kind: 'task', level: 4, meta: '마감 오늘 18:00', state: 'open', needsReview: false, source: '' },
  argTypes: {
    kind: { control: 'inline-radio', options: ['task', 'should_do'] },
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    state: { control: 'inline-radio', options: ['open', 'done', 'dropped'] },
  },
  render: (args) => narrow(`<ul class="td-list">${ItemRow(args)}</ul>`),
};
export const Upcoming = { name: '다가오는 일정', render: () => narrow(Queue(F.UPCOMING)) };
export const ListTabs = {
  name: '탭',
  render: () =>
    narrow(Tabs({
      active: 'task',
      tabs: [
        { key: 'task', label: '할 일', count: 7 },
        { key: 'should_do', label: '해야하는데', count: 3 },
        { key: 'done', label: '끝낸 것', count: 12 },
      ],
    })),
};
export const Capture = { name: '한 줄로 넣기', render: () => narrow(QuickCapture({})) };
