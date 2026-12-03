// 기기 연결: 비밀번호 대신 앱에서 만든 연결 코드(OTP 처럼)로 다른 기기를 붙인다.
// Firebase 무료(Spark) 구성이라 서버 코드가 없다. 확인은 Firestore 보안 규칙이 한다(기획서 8.3).
//
// 흐름
// 1. 앱(구글 계정으로 들어온 주인) → 설정 → 기기 연결 → "연결 코드 만들기" → 8자리 코드 (5분, 한 번만)
// 2. 붙일 기기(피클의 브라우저)에서 /connect?device=pickle 을 열면 익명 계정이 하나 생기고, 코드를 넣는다
// 3. 규칙이 코드를 확인하고 그 익명 계정을 "연결된 기기"로 등록한다. 주인이 기기를 지우면 바로 끊긴다
import { esc, cx, icon } from './core.js';
import { Button, TextField } from './controls.js';
import { Notice } from './shell.js';

/** "48291374" → "4829 1374" */
const spaced = (code) => String(code).replace(/^(\d{4})(\d{4})$/, '$1 $2');

/**
 * 연결 코드 입력칸. 칸을 여덟 개로 쪼개지 않고 한 칸으로 둔다:
 * 붙여넣기·자동 채우기(autocomplete=one-time-code)·브라우저 에이전트 입력이 모두 쉽다.
 */
export function CodeInput({ id = 'code', label = '연결 코드', value = '', error, hint } = {}) {
  const desc = error
    ? `<p class="td-field__error" id="${esc(id)}-desc">${esc(error)}</p>`
    : hint ? `<p class="td-field__hint" id="${esc(id)}-desc">${esc(hint)}</p>` : '';
  return `<div class="${cx('td-field', error && 'td-field--error')}">
  <label class="td-field__label" for="${esc(id)}">${esc(label)}</label>
  <input class="td-input td-code-input" id="${esc(id)}" name="${esc(id)}" value="${esc(value)}" inputmode="numeric" autocomplete="one-time-code" pattern="[0-9 ]*" maxlength="9" placeholder="0000 0000" ${desc ? `aria-describedby="${esc(id)}-desc"` : ''} ${error ? 'aria-invalid="true"' : ''} required>
  ${desc}
</div>`;
}

/** 웹 · 기기 연결 폼. device 는 /connect?device=pickle 로 열면 미리 채워진다. */
export function ConnectForm({ device = '', code = '', error } = {}) {
  // 봇 웹 화면이라 그림·장식 없이 평범한 폼. 제목은 페이지(BotPage)가 단다.
  return `<form class="td-bot__form" data-action="connect">
  <p>비밀번호 대신, 휴대폰 앱에서 만든 코드로 이 브라우저를 연결해요.</p>
  <ol class="td-steps">
    <li>휴대폰 앱에서 <strong>설정 → 기기 연결</strong>을 열고 <strong>연결 코드 만들기</strong>를 눌러요.</li>
    <li>앱에 나온 8자리 코드를 아래에 넣어요. 코드는 5분 동안 한 번만 쓸 수 있어요.</li>
  </ol>
  ${CodeInput({ value: code, error })}
  ${TextField({ id: 'device', label: '이 기기 이름', value: device, placeholder: '예: pickle, 회사 노트북', hint: '이 기기에서 넣은 할 일에 이 이름이 붙어요. 이 브라우저의 저장소를 지우면 연결이 끊겨요.', optional: true })}
  ${Button({ label: '연결', variant: 'primary', type: 'submit', attrs: 'id="connect-submit"' })}
</form>`;
}

/**
 * 앱 · 연결 코드 보여주기. state: idle(만들기 전) | code(코드 보임) | done(연결됨) | expired(시간 지남)
 * 코드가 보이는 동안 "AI 비서에게 보낼 말 복사"(주소·코드·사용법을 한 번에)와 "코드만 복사"를 둔다.
 * copied: 'prompt' | 'code' 면 그 버튼 문구가 잠깐 "복사했어요"로 바뀐 상태.
 */
export function PairingPanel({ state = 'code', code = '48291374', remaining = '4:52', connectUrl = 'https://내-프로젝트.web.app/connect', device = 'pickle', copied } = {}) {
  if (state === 'idle') {
    return `<section class="td-pairing" aria-label="기기 연결">
  <p class="td-stage__desc">피클 같은 다른 기기를 비밀번호 없이 연결해요. 코드를 만들어서 그 기기에 넣으면 끝이에요.</p>
  ${Button({ label: '연결 코드 만들기', variant: 'primary', iconName: 'plus', block: true })}
</section>`;
  }
  if (state === 'done') {
    return `<section class="td-pairing" aria-label="기기 연결">
  ${Notice({ tone: 'success', text: `${device} 기기가 연결됐어요. 아래 기기 목록에서 언제든 연결을 끊을 수 있어요.` })}
  ${Button({ label: '다른 기기 연결하기', variant: 'secondary', iconName: 'plus', block: true })}
</section>`;
  }
  const expired = state === 'expired';
  return `<section class="td-pairing" aria-label="연결 코드">
  <div class="td-pairing__head">
    <p class="td-draw__label">연결 코드</p>
    <p class="${cx('td-code', expired && 'is-expired')}" aria-label="연결 코드 ${esc(code.split('').join(' '))}">${esc(spaced(code))}</p>
    <div class="td-pairing__meta">
      <p class="${cx('td-pairing__timer', expired && 'is-expired')}">${expired ? '시간이 지나서 이 코드는 못 써요.' : `${esc(remaining)} 남음`}</p>
      ${expired ? '' : Button({ label: '새 코드', variant: 'ghost', size: 'sm', iconName: 'reroll', attrs: 'aria-label="새 코드 만들기"' })}
    </div>
  </div>
  ${expired
    ? Button({ label: '새 코드 만들기', variant: 'primary', iconName: 'reroll', block: true })
    : `<div class="td-pairing__copy">
    ${Button({ label: copied === 'prompt' ? '복사했어요. 비서에게 붙여 넣어요' : 'AI 비서에게 보낼 말 복사', variant: 'primary', iconName: 'bot', block: true })}
    ${Button({ label: copied === 'code' ? '코드를 복사했어요' : '코드만 복사', variant: 'secondary', block: true })}
  </div>`}
  <ol class="td-steps">
    <li><strong>AI 비서에게 보낼 말</strong>을 복사해서 비서 대화창에 붙여 넣어요. 연결 주소·코드·사용법이 다 들어 있어요.</li>
    <li>직접 연결하려면 연결할 기기에서 <strong>${esc(connectUrl)}</strong> 을 열고 위 코드를 넣어요.</li>
  </ol>
</section>`;
}

/**
 * 앱 · 처음 시작. 앱 주인은 구글 계정으로 들어온다(Firebase Auth). 서버가 없으니 서버 주소·처음 연결 코드도 없다.
 * 실제 앱에서는 버튼을 누르면 안드로이드 기본 구글 계정 선택 창(Credential Manager)이 뜬다.
 */
export function SignInPanel({ error, screen = false } = {}) {
  // screen: 휴대폰 화면 전체. 이름은 위, 주 버튼은 엄지가 닿는 아래쪽에 크게(DESIGN.md 원칙 2).
  return `<section class="${cx('td-login', screen && 'td-login--screen')}" aria-labelledby="signin-title">
  <div class="td-login__brand"><span class="td-login__mark">${icon('gacha')}</span><div><h1 class="td-login__title" id="signin-title">지금 뭐해?</h1><p class="td-login__sub">할 일을 넣으면 지금 할 일 하나를 뽑아 줘요</p></div></div>
  <div class="td-login__cta">
    ${error ? Notice({ tone: 'danger', text: error }) : ''}
    ${Button({ label: 'Google 계정으로 계속하기', variant: 'primary', size: 'lg', type: 'button', block: true, attrs: 'id="signin-google"' })}
    <p class="td-field__hint">할 일은 이 구글 계정의 Firebase 저장소에 들어가요. 피클 같은 다른 기기는 들어온 뒤 설정 → 기기 연결에서 코드로 붙여요.</p>
  </div>
</section>`;
}
