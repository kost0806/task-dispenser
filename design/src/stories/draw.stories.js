import { DrawResult, PoolList } from '../components/index.js';
import * as F from '../components/fixtures.js';

const narrow = (html) => `<div style="max-width: 400px">${html}</div>`;

export default {
  title: '컴포넌트/뽑은 캡슐',
  tags: ['autodocs'],
  render: (args) => narrow(DrawResult(args)),
  args: F.DRAWN,
  argTypes: {
    kind: { control: 'inline-radio', options: ['task', 'should_do'] },
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    rerollsLeft: { control: { type: 'range', min: 0, max: 2, step: 1 } },
  },
  parameters: {
    docs: {
      description: {
        component:
          '뽑은 캡슐 = 지금 할 일. 카드로 감싸지 않고 바탕 위에 바로 놓는다. 위에서부터 열린 캡슐과 등급(별·라벨), 제목과 메타, 동작 버튼, 가는 선 아래 "왜 이게 나왔어?"(후보·확률·점수). 캡슐 뒤에만 등급색 빛을 은은하게 깐다. "다음 거" 대신 "다시 뽑기"(남은 횟수 표시).',
      },
    },
  },
};

export const Drawn = { name: '후보 중에서 뽑힘', args: F.DRAWN };
export const Legendary = { name: '전설 등급 (피클이 넣음)', args: F.DRAWN_PICKLE };
export const Fixed = { name: '확정 (일정 시각)', args: F.FIXED };
export const ShouldDo = { name: '해야하는데가 나옴', args: F.DRAWN_SHOULD_DO };
export const NoRerolls = { name: '다시 뽑기를 다 씀', args: { ...F.DRAWN, rerollsLeft: 0 } };
export const SnoozeOpen = { name: '미루기 메뉴 열림', args: { ...F.DRAWN, snoozeOpen: true } };
export const Pool = { name: '후보와 확률만', render: () => narrow(PoolList(F.POOL, F.DRAWN.title)) };
