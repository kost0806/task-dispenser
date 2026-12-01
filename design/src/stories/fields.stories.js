import { TextField, DateTimeField, KindSwitch, mount } from '../components/index.js';

export default {
  title: '컴포넌트/입력',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '모든 입력칸에는 보이는 라벨과 고정 id가 있다(브라우저 에이전트가 이름으로 찾을 수 있게). 오류 문구는 무엇이 틀렸고 어떻게 고치는지 쓴다. 입력칸 높이와 누르는 영역은 48 이상(빠른 선택 칩, 우선순위 눈금 포함). 시각 지우기는 글자 버튼 "지우기".',
      },
    },
  },
};

export const Text = {
  name: '글자 입력',
  args: { id: 'title', label: '제목', value: '', placeholder: '예: 분기 보고서 제출 / 운동해야 하는데', hint: '', error: '' },
  render: (args) => `<div style="max-width: 420px">${TextField(args)}</div>`,
};

export const WithError = {
  name: '오류',
  render: () => `<div style="max-width: 420px">${TextField({ id: 'estimated_minutes', label: '예상 소요 시간(분)', value: '한 시간', error: '숫자(분)로 적어 주세요. 예: 60' })}</div>`,
};

export const Note = {
  name: '메모',
  render: () => `<div style="max-width: 420px">${TextField({ id: 'note', label: '메모', multiline: true, optional: true, placeholder: '필요한 자료, 링크 등' })}</div>`,
};

export const Kind = {
  name: '종류 선택',
  args: { value: 'task' },
  argTypes: { value: { control: 'inline-radio', options: ['task', 'should_do'] } },
  render: (args) => `<div style="max-width: 420px">${KindSwitch(args)}</div>`,
};

export const DateTime = {
  name: '날짜·시간',
  render: () =>
    mount(`<div style="display:grid; gap:24px; max-width: 420px">
      ${DateTimeField({
        id: 'scheduled_at',
        label: '일정 (이 시각에 시작)',
        hint: '이 시각 10분 전부터 지금 할 일로 나와요.',
        quickPicks: [
          { label: '오늘 저녁 7시', value: '2026-12-01T19:00' },
          { label: '내일 오전 9시', value: '2026-12-02T09:00' },
          { label: '토요일 10시', value: '2026-12-05T10:00' },
        ],
      })}
      ${DateTimeField({
        id: 'due_at',
        label: '마감',
        value: '2026-12-01T18:00',
        quickPicks: [
          { label: '오늘 18:00', value: '2026-12-01T18:00' },
          { label: '내일 18:00', value: '2026-12-02T18:00' },
          { label: '금요일 18:00', value: '2026-12-04T18:00' },
        ],
      })}
    </div>`),
};
