import { Queue, ItemList, ItemRow, Tabs, QuickCapture } from '../components/index.js';
import * as F from '../components/fixtures.js';

const narrow = (html) => `<div style="max-width: 420px">${html}</div>`;

export default {
  title: '시안 A · 번호표/목록',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '대기열(그 다음)은 나올 순서대로 순번과 점수를 보여준다. 목록 줄은 할 일이면 체크 원, 해야하는데면 "했다" 버튼(했다고 해도 목록에 남으니까). 봇·공유로 들어온 항목은 보라색 "확인 필요" 표시가 붙고, 열어서 저장하면 사라진다.',
      },
    },
  },
};

export const QueueRows = { name: '대기열 (그 다음)', render: () => narrow(Queue(F.QUEUE)) };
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
export const ListTabs = {
  name: '탭',
  render: () =>
    narrow(Tabs({
      active: 'task',
      tabs: [
        { key: 'task', label: '할 일', count: 6 },
        { key: 'should_do', label: '해야하는데', count: 3 },
        { key: 'done', label: '끝낸 것', count: 12 },
      ],
    })),
};
export const Capture = { name: '한 줄로 넣기', render: () => narrow(QuickCapture({})) };
