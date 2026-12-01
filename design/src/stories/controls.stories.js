import { Button } from '../components/index.js';

// ------------------------------------------------------------------ 버튼
export default {
  title: '컴포넌트/버튼',
  tags: ['autodocs'],
  render: (args) => Button(args),
  argTypes: {
    variant: { control: 'inline-radio', options: ['primary', 'secondary', 'ghost', 'danger', 'link'] },
    size: { control: 'inline-radio', options: ['md', 'sm'] },
    iconName: { control: 'select', options: [undefined, 'check', 'clock', 'next', 'plus', 'edit', 'x', 'logout'] },
  },
  args: { label: '완료', variant: 'primary', size: 'md', block: false, disabled: false },
  parameters: {
    docs: {
      description: {
        component:
          '주 버튼(primary, 잉크 채움)은 화면에 하나만: 번호표의 "완료/했다!" 또는 폼의 "저장". 나머지는 secondary/ghost. 문구는 누르면 일어나는 일을 그대로 쓴다.',
      },
    },
  },
};

export const Primary = { name: '주 버튼', args: { label: '완료', iconName: 'check' } };
export const Secondary = { name: '보조', args: { label: '미루기', variant: 'secondary', iconName: 'clock' } };
export const Ghost = { name: '고스트', args: { label: '다음 거', variant: 'ghost', iconName: 'next' } };
export const Danger = { name: '위험', args: { label: '삭제', variant: 'danger' } };
export const Link = { name: '링크', args: { label: '이제 안 해도 돼', variant: 'link' } };
export const Small = { name: '작은 크기', args: { label: '했다', variant: 'secondary', size: 'sm', iconName: 'check' } };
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
