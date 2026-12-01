import { HeatMeter, HeatSlider, LEVELS, mount } from '../components/index.js';

export default {
  title: '시안 A · 번호표/우선순위',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '우선순위는 1(언젠가)~5(최우선), 숫자가 클수록 중요하다. 표시는 열기 미터(막대 5칸 + 라벨), 입력은 슬라이더. 슬라이더 아래 눈금 버튼은 손가락으로 정확히 고르기 어려울 때와 브라우저 에이전트(피클)를 위한 대체 입력이다.',
      },
    },
  },
};

export const Slider = {
  name: '슬라이더',
  args: { level: 3 },
  argTypes: { level: { control: { type: 'range', min: 1, max: 5, step: 1 } } },
  render: (args) => mount(`<div style="max-width: 420px">${HeatSlider(args)}</div>`),
};

export const SliderAllLevels = {
  name: '슬라이더 단계별',
  render: () => mount(`<div style="display:grid; gap:28px; max-width: 420px">${LEVELS.map((l) => HeatSlider({ level: l.level, id: `p${l.level}`, name: `p${l.level}` })).join('')}</div>`),
};

export const Meter = {
  name: '열기 미터',
  args: { level: 4, showLabel: true, size: 'md', solid: false },
  argTypes: {
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    size: { control: 'inline-radio', options: ['md', 'sm'] },
  },
  render: (args) => HeatMeter(args),
};

export const MeterAll = {
  name: '열기 미터 모두',
  render: () => `<div style="display:grid; gap:16px">
    <div class="sb-row">${LEVELS.map((l) => HeatMeter({ level: l.level })).join('')}</div>
    <div class="sb-row">${LEVELS.map((l) => HeatMeter({ level: l.level, size: 'sm' })).join('')}</div>
    <div class="sb-row">${LEVELS.map((l) => HeatMeter({ level: l.level, solid: true })).join('')}</div>
  </div>`,
};
