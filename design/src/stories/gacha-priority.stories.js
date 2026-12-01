import { Capsule, Stars, PriorityMark, HeatSlider, LEVELS, RARITY, mount } from '../components/index.js';

export default {
  title: '시안 B · 가챠/캡슐과 우선순위',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '가챠 시안에서는 캡슐(알)의 윗반 색과 별 개수가 중요도다. 등급 이름은 게임 가챠에서 익숙한 순서(일반·고급·희귀·영웅·전설)를 따르고, 화면에는 우선순위 이름(언젠가~최우선)을 함께 쓴다. 해야하는데 캡슐은 윗반에 사선 무늬가 있다. 등급색과 겹치지 않도록 이 시안에서는 포커스·완료·확인 필요 표시를 잉크색으로 낮춘다.',
      },
    },
  },
};

const cell = (l, kind) =>
  `<div class="td-palette-cell td-l${l.level}">${Capsule({ level: l.level, size: 'lg', kind })}${Stars({ level: l.level })}<strong>${l.label}</strong><small>${RARITY[l.level]}</small></div>`;

export const Colors = {
  name: '캡슐 등급',
  render: () => `<div class="td-palette-compare">
    <div class="td-palette-row"><span class="td-palette-row__name">할 일</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div>
    <div class="td-palette-row"><span class="td-palette-row__name">해야하는데</span>${LEVELS.map((l) => cell(l, 'should_do')).join('')}</div>
  </div>`,
};

export const PaletteCompare = {
  name: '캡슐 색 후보 비교',
  render: () => `<div class="td-palette-compare">
    <p class="sb-note">위: 가챠 등급색(일반 회색 → 전설 금색). 아래: 시안 A 의 온도색(회색 → 진홍). 등급색은 가챠답고 단계가 또렷하지만, 게임을 안 하는 사람에게는 순서가 덜 직관적일 수 있다. 온도색은 뜨거울수록 급하다는 게 바로 읽힌다.</p>
    <div class="td-palette-row"><span class="td-palette-row__name">등급색</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div>
    <div class="td-gacha td-palette-heat"><div class="td-palette-row"><span class="td-palette-row__name">온도색</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div></div>
  </div>`,
};

export const OneCapsule = {
  name: '캡슐',
  args: { level: 5, size: 'xl', kind: 'task', open: false },
  argTypes: {
    level: { control: { type: 'range', min: 1, max: 5, step: 1 } },
    size: { control: 'inline-radio', options: ['xs', 'sm', 'md', 'lg', 'xl'] },
    kind: { control: 'inline-radio', options: ['task', 'should_do'] },
  },
  render: (args) => `<div class="sb-row" style="gap: 32px">${Capsule(args)}${Capsule({ ...args, open: true })}</div>`,
};

export const Marks = {
  name: '우선순위 표시',
  render: () => `<div style="display:grid; gap: 14px">
    <div class="sb-row">${LEVELS.map((l) => PriorityMark({ level: l.level, concept: 'gacha', size: 'md' })).join('')}</div>
    <div class="sb-row">${LEVELS.map((l) => PriorityMark({ level: l.level, concept: 'gacha' })).join('')}</div>
  </div>`,
};

export const Slider = {
  name: '슬라이더',
  args: { level: 3 },
  argTypes: { level: { control: { type: 'range', min: 1, max: 5, step: 1 } } },
  render: (args) => mount(`<div style="max-width: 420px">${HeatSlider({ ...args, concept: 'gacha' })}</div>`),
};
