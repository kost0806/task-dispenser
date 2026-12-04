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
          '"돌려서 뽑기"를 누르면 기계 손잡이가 돌고 통 안 캡슐들이 튀다가 하나가 꺼내는 곳으로 나온다. 뽑기가 빨리 끝나도 1.2초는 튀고(홈 화면 위젯과 같은 움직임), 휴대폰에서 애니메이션을 끄면 돌지도 튀지도 않고 바로 결과가 나온다. 기계는 그림이라 누르는 곳이 아니다(아이콘만 있는 버튼 없음). 후보는 1등과 점수가 비슷한 할 일들(1등에서 15점 또는 1등의 10% 이내, 최대 5개)이고, 후보 안에서 점수에 비례한 확률로 뽑는다. 후보가 하나뿐이면 확정이다. 뽑힌 캡슐은 끝내거나 미루거나 다시 뽑기 전까지 그대로 있다. 다시 뽑기는 같은 후보에서 이미 나온 것을 빼고 뽑으며, 하루 2번까지. 뽑기 체험에서는 뽑은 뒤 결과의 "완료"가 주 버튼이 되어 "돌려서 뽑기"는 테두리 버튼으로 바뀐다.',
      },
    },
  },
};

export const Demo = {
  name: '뽑기 체험',
  render: () => mount(`<div style="width: min(420px, 100%)">${GachaDemo({ candidates: F.CANDIDATES })}</div>`),
};
export const Idle = { name: '기계', render: () => Machine({ capsules: F.CANDIDATES }) };
export const Turning = { name: '뽑는 중', render: () => Machine({ capsules: F.CANDIDATES, turning: true }) };
export const Before = { name: '뽑기 전', render: () => `<div style="width: min(360px, 100%)">${MachineStage({ capsules: F.CANDIDATES, poolSize: F.POOL.length })}</div>` };
export const Empty = { name: '빈 기계', render: () => `<div style="width: min(360px, 100%)">${EmptyMachine({ nextSchedule: '내일 14:00 치과' })}</div>` };
export const Strip = { name: '남은 캡슐', render: () => `<div style="width: min(400px, 100%)">${MachineStrip({ capsules: F.REMAINING })}</div>` };
