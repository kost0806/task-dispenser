import { Queue, ItemList } from '../components/index.js';
import * as F from '../components/fixtures.js';

const narrow = (html) => `<div style="max-width: 420px">${html}</div>`;

export default {
  title: '시안 B · 가챠/목록',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: { component: '목록에서는 우선순위를 작은 캡슐 + 별 + 라벨로 보여준다. 구조는 시안 A 와 같다.' },
    },
  },
};

export const Tasks = { name: '할 일 목록', render: () => narrow(ItemList(F.LIST_TASKS, 'gacha')) };
export const ShouldDos = { name: '해야하는데 목록', render: () => narrow(ItemList(F.LIST_SHOULD_DO, 'gacha')) };
export const Finished = { name: '끝낸 것', render: () => narrow(ItemList(F.LIST_FINISHED, 'gacha')) };
export const Upcoming = { name: '다가오는 일정', render: () => narrow(Queue(F.UPCOMING, 'gacha')) };
