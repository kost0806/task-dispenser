import { GachaDemo, Machine, MachineStage, EmptyMachine, MachineStrip, mount } from '../components/index.js';
import * as F from '../components/fixtures.js';

export default {
  title: '컴포넌트/뽑기 기계',
  tags: ['autodocs'],
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component:
          '손잡이를 돌리면 캡슐이 하나 나온다. 후보는 1등과 점수가 비슷한 할 일들(1등에서 15점 또는 1등의 10% 이내, 최대 5개)이고, 후보 안에서 점수에 비례한 확률로 뽑는다. 후보가 하나뿐이면 확정이다. 뽑힌 캡슐은 끝내거나 미루거나 다시 뽑기 전까지 그대로 있다. 다시 뽑기는 같은 후보에서 이미 나온 것을 빼고 뽑으며, 한 번 뽑을 때 2번까지. 기계는 이 화면의 유일한 그림이라 상자 없이 바탕 위에 둔다.',
      },
    },
  },
};

export const Demo = {
  name: '뽑기 체험',
  render: () => mount(`<div style="width: min(420px, 100%)">${GachaDemo({ candidates: F.CANDIDATES })}</div>`),
};
export const Idle = { name: '기계', render: () => Machine({ capsules: F.CANDIDATES }) };
export const Before = { name: '뽑기 전', render: () => `<div style="width: min(360px, 100%)">${MachineStage({ capsules: F.CANDIDATES, poolSize: F.POOL.length })}</div>` };
export const Empty = { name: '빈 기계', render: () => `<div style="width: min(360px, 100%)">${EmptyMachine({ nextSchedule: '내일 14:00 치과' })}</div>` };
export const Strip = { name: '남은 캡슐', render: () => `<div style="width: min(400px, 100%)">${MachineStrip({ capsules: F.REMAINING })}</div>` };
