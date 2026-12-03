import { CodeInput, ConnectForm, PairingPanel, SignInPanel } from '../components/index.js';

const narrow = (html) => `<div style="max-width: 380px">${html}</div>`;

export default {
  title: '컴포넌트/기기 연결',
  tags: ['autodocs'],
  parameters: {
    docs: {
      description: {
        component:
          '비밀번호 대신 연결 코드(OTP 처럼)로 기기를 붙인다. 구글 계정으로 들어온 휴대폰 앱에서 8자리 코드를 만들고(5분, 한 번만), 피클의 브라우저가 /connect 화면에 넣으면 연결된다. 서버가 없어서(Firebase 무료 구성) 틀린 시도를 횟수로 막을 수 없으니 6자리 대신 8자리로 한다. 코드 칸은 한 칸으로 두어 붙여넣기·자동 채우기·브라우저 에이전트 입력이 쉽다.',
      },
    },
  },
};

export const Code = { name: '코드 칸', render: () => narrow(CodeInput({ hint: '앱에서 만든 8자리 코드' })) };
export const CodeError = { name: '코드 칸 (틀림)', render: () => narrow(CodeInput({ value: '4829 1347', error: '코드가 맞지 않거나 시간이 지났어요. 앱에서 새 코드를 만들어 주세요.' })) };
export const Connect = { name: '봇 웹 · 연결 폼', render: () => narrow(ConnectForm({ device: 'pickle' })) };
export const PanelIdle = { name: '앱 · 코드 만들기 전', render: () => narrow(PairingPanel({ state: 'idle' })) };
export const PanelCode = { name: '앱 · 코드 보임', render: () => narrow(PairingPanel({ state: 'code' })) };
export const PanelCopied = { name: '앱 · 비서에게 보낼 말 복사함', render: () => narrow(PairingPanel({ state: 'code', copied: 'prompt' })) };
export const PanelExpired = { name: '앱 · 시간 지남', render: () => narrow(PairingPanel({ state: 'expired' })) };
export const PanelDone = { name: '앱 · 연결됨', render: () => narrow(PairingPanel({ state: 'done' })) };
export const SignIn = { name: '앱 · 처음 시작 (구글 계정)', render: () => narrow(SignInPanel()) };
