import { Capsule, Stars, PriorityMark, PrioritySlider, LEVELS, mount } from '../components/index.js';

export default {
  title: '컴포넌트/캡슐과 우선순위',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '캡슐(알)의 윗반 색과 별 개수가 중요도다. 색은 가챠 등급으로 읽는다: 회색(언젠가·일반) → 초록(낮음·고급) → 파랑(보통·희귀) → 보라(높음·영웅) → 골드(최우선·전설). 최우선을 빨강 대신 골드로 해서 오류 빨강과 겹치지 않는다(DESIGN.md 원칙 3). 색만으로 말하지 않게 별 개수와 라벨을 늘 같이 쓴다. 해야하는데 캡슐은 윗반에 사선 무늬가 있다. 채도 있는 색은 이것뿐이고, 포커스·완료·확인 필요 표시는 잉크색이다. 팔레트는 tokens.json 의 priority.palette 하나로 바꾼다.',
      },
    },
  },
};

const cell = (l, kind) =>
  `<div class="td-palette-cell td-l${l.level}">${Capsule({ level: l.level, size: 'lg', kind })}${Stars({ level: l.level })}<strong>${l.label}</strong><small>${l.level}단계</small></div>`;

export const Colors = {
  name: '캡슐 색',
  render: () => `<div class="td-palette-compare">
    <div class="td-palette-row"><span class="td-palette-row__name">할 일</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div>
    <div class="td-palette-row"><span class="td-palette-row__name">해야하는데</span>${LEVELS.map((l) => cell(l, 'should_do')).join('')}</div>
  </div>`,
};

export const CompareHeat = {
  name: '이전 온도색과 비교',
  render: () => `<div class="td-palette-compare">
    <div class="td-palette-row"><span class="td-palette-row__name">등급색 (지금)</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div>
    <div class="td-palette-row td-palette--heat"><span class="td-palette-row__name">온도색 (이전)</span>${LEVELS.map((l) => cell(l, 'task')).join('')}</div>
    <p class="sb-note">온도색의 최우선 진홍은 오류 빨강과 거의 같아서 "한 색에 한 의미"(DESIGN.md 원칙 3)에 걸렸다. 등급색은 최우선이 골드라 오류색과 겹치지 않는다.</p>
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
    <div class="sb-row">${LEVELS.map((l) => PriorityMark({ level: l.level, size: 'md' })).join('')}</div>
    <div class="sb-row">${LEVELS.map((l) => PriorityMark({ level: l.level })).join('')}</div>
  </div>`,
};

export const Slider = {
  name: '슬라이더',
  args: { level: 3 },
  argTypes: { level: { control: { type: 'range', min: 1, max: 5, step: 1 } } },
  render: (args) => mount(`<div style="max-width: 420px">${PrioritySlider(args)}</div>`),
};
