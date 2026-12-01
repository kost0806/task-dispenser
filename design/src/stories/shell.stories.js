import { AppBar, BottomNav, Fab, Notice, DeviceRow, Button } from '../components/index.js';
import * as F from '../components/fixtures.js';

export default {
  title: '컴포넌트/뼈대와 안내',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '앱은 하단 탭 3개(뽑기·목록·설정)와 캡슐 넣기 버튼. (웹은 AI 비서 전용이라 "봇 웹" 화면의 글자 메뉴만 쓴다.) 안내는 상자 없이 아이콘과 한 줄 글로, 무슨 일이 있었는지와 다음에 할 일을 쓰고 사과하지 않는다. 기기 목록도 카드 없이 바탕 위에 둔다.',
      },
    },
  },
};

export const AppBars = {
  name: '앱 바',
  render: () => `<div style="max-width: 420px; background: var(--td-bg)">${AppBar({ title: '지금 뭐해?', sub: F.NOW_LABEL })}${AppBar({ title: '캡슐 넣기', action: Button({ variant: 'ghost', iconName: 'x', attrs: 'aria-label="닫기"' }) })}</div>`,
};
export const BottomTabs = { name: '하단 탭 (앱)', render: () => `<div style="max-width: 420px">${BottomNav({ active: 'now' })}</div>` };
export const AddButton = { name: '넣기 버튼', render: () => Fab() };
export const Notices = {
  name: '안내',
  render: () => `<div style="display:grid; gap: 12px; max-width: 480px">
    ${Notice({ tone: 'info', text: '30분 뒤에 다시 보여드릴게요.' })}
    ${Notice({ tone: 'success', text: '연결했어요. 이 브라우저는 계속 연결돼 있어요.' })}
    ${Notice({ tone: 'review', text: '피클이 넣은 캡슐 2개를 확인해 주세요.', linkLabel: '목록에서 보기' })}
    ${Notice({ tone: 'danger', text: '비밀번호를 5번 틀렸어요. 15분 뒤에 다시 해 주세요.' })}
  </div>`,
};
export const Devices = {
  name: '기기 줄',
  render: () => `<ul class="td-list" style="max-width: 520px">${F.DEVICES.map(DeviceRow).join('')}</ul>`,
};
