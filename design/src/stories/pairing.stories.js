import { CodeInput, ConnectForm, PairingPanel, FirstConnectForm } from '../components/index.js';

const narrow = (html) => `<div style="max-width: 380px">${html}</div>`;

export default {
  title: '컴포넌트/기기 연결',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '비밀번호 대신 연결 코드(OTP 처럼)로 기기를 붙인다. 이미 연결된 휴대폰 앱에서 6자리 코드를 만들고(5분, 한 번만), 붙일 기기(피클의 브라우저 등)의 /connect 화면에 넣으면 그 브라우저가 연결된다. 코드 칸은 한 칸으로 두어 붙여넣기·자동 채우기·브라우저 에이전트 입력이 쉽다. 첫 기기는 서버가 처음 켜질 때 로그에 찍는 "처음 연결 코드"로 붙인다(제안).',
      },
    },
  },
};

export const Code = { name: '코드 칸', render: () => narrow(CodeInput({ hint: '앱에서 만든 6자리 코드' })) };
export const CodeError = { name: '코드 칸 (틀림)', render: () => narrow(CodeInput({ value: '482 931', error: '코드가 맞지 않거나 시간이 지났어요. 앱에서 새 코드를 만들어 주세요.' })) };
export const Connect = { name: '봇 웹 · 연결 폼', render: () => narrow(ConnectForm({ device: 'pickle' })) };
export const PanelIdle = { name: '앱 · 코드 만들기 전', render: () => narrow(PairingPanel({ state: 'idle' })) };
export const PanelCode = { name: '앱 · 코드 보임', render: () => narrow(PairingPanel({ state: 'code' })) };
export const PanelExpired = { name: '앱 · 시간 지남', render: () => narrow(PairingPanel({ state: 'expired' })) };
export const PanelDone = { name: '앱 · 연결됨', render: () => narrow(PairingPanel({ state: 'done' })) };
export const First = { name: '앱 · 서버 처음 연결 (제안)', render: () => narrow(FirstConnectForm({ server: 'https://내-pc.tailnet.ts.net' })) };
