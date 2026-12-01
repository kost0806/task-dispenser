import { Button } from '../components/index.js';

// ------------------------------------------------------------------ 버튼
export default {
  title: '컴포넌트/버튼',
  tags: ['autodocs'],
  render: (args) => Button(args),
  argTypes: {
    variant: { control: 'inline-radio', options: ['primary', 'secondary', 'ghost', 'danger', 'link'] },
    size: { control: 'inline-radio', options: ['lg', 'md', 'sm'] },
    iconName: { control: 'select', options: [undefined, 'check', 'clock', 'next', 'plus', 'edit', 'x', 'logout'] },
  },
  args: { label: '완료', variant: 'primary', size: 'md', block: false, disabled: false },
  parameters: {
    docs: {
      description: {
        component:
          '주 버튼(primary, 잉크 채움)은 화면에 하나만, 화면 아래쪽(탭 막대 바로 위)에 크게(lg, 56). 나머지는 secondary·ghost·link. 문구는 누르면 일어나는 일을 그대로 쓰고, 아이콘만 있는 버튼은 만들지 않는다. 누르는 영역은 48 이상: 기본 48, 작은 버튼은 보이는 40 + 누르는 영역 48 (DESIGN.md 원칙 2·7).',
      },
    },
  },
};

export const Primary = { name: '주 버튼', args: { label: '완료', iconName: 'check' } };
export const Large = { name: '주 버튼 (크게, 화면 아래)', args: { label: '돌려서 뽑기', size: 'lg', iconName: 'gacha' } };
export const Secondary = { name: '보조', args: { label: '미루기', variant: 'secondary', iconName: 'clock' } };
export const Ghost = { name: '고스트', args: { label: '닫기', variant: 'ghost' } };
export const Danger = { name: '위험', args: { label: '삭제', variant: 'danger' } };
export const Link = { name: '링크', args: { label: '이제 안 해도 돼', variant: 'link' } };
export const Small = { name: '작은 크기', args: { label: '완료', variant: 'secondary', size: 'sm', iconName: 'check' } };
export const Disabled = { name: '비활성', args: { label: '저장', disabled: true } };
export const All = {
  name: '모두',
  render: () => `<div class="sb-row">
    ${Button({ label: '완료', iconName: 'check' })}
    ${Button({ label: '미루기', variant: 'secondary', iconName: 'clock' })}
    ${Button({ label: '다음 거', variant: 'ghost', iconName: 'next' })}
    ${Button({ label: '삭제', variant: 'danger' })}
    ${Button({ label: '수정', variant: 'link' })}
    ${Button({ variant: 'ghost', iconName: 'x', attrs: 'aria-label="닫기"' })}
  </div>`,
};
