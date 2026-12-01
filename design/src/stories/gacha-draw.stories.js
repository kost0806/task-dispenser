import { DrawResult, PoolList } from '../components/index.js';
import * as F from '../components/fixtures.js';

const onPaper = (html) => `<div class="sb-canvas-paper" style="max-width: 440px">${html}</div>`;

export default {
  title: '시안 B · 가챠/뽑은 캡슐',
  tags: ['autodocs'],
  render: (args) => onPaper(DrawResult(args)),
  args: F.GACHA_DRAWN,
  argTypes: {
    kind: { control: 'inline-radio', options: ['task', 'should_do'] },
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    rerollsLeft: { control: { type: 'range', min: 0, max: 2, step: 1 } },
  },
  parameters: {
    docs: {
      description: {
        component:
          '뽑은 캡슐 = 지금 할 일. 윗부분은 열린 캡슐과 등급, 아랫부분은 제목과 동작. "왜 이게 나왔어?"에는 후보와 확률을 그대로 공개하고, 뽑힌 할 일의 점수 내역을 붙인다. "다음 거" 대신 "다시 뽑기"(남은 횟수 표시).',
      },
    },
  },
};

export const Drawn = { name: '후보 중에서 뽑힘', args: F.GACHA_DRAWN };
export const Legendary = { name: '전설 등급 (피클이 넣음)', args: F.GACHA_DRAWN_PICKLE };
export const Fixed = { name: '확정 (일정 시각)', args: F.GACHA_FIXED };
export const ShouldDo = { name: '해야하는데가 나옴', args: F.GACHA_SHOULD_DO };
export const NoRerolls = { name: '다시 뽑기를 다 씀', args: { ...F.GACHA_DRAWN, rerollsLeft: 0 } };
export const Pool = { name: '후보와 확률만', render: () => `<div style="max-width: 400px">${PoolList(F.GACHA_POOL, '분기 보고서 제출')}</div>` };
