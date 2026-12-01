// 기기 연결: 비밀번호 대신 앱에서 만든 연결 코드(OTP 처럼)로 다른 기기를 붙인다.
//
// 흐름
// 1. 앱(이미 연결된 기기) → 설정 → 기기 연결 → "연결 코드 만들기" → 6자리 코드 (5분, 한 번만)
// 2. 붙일 기기(피클의 브라우저 등)에서 /connect?device=pickle 을 열고 코드를 넣는다
// 3. 서버가 그 브라우저에 로그인 쿠키를 굽는다. 이후는 비밀번호 로그인과 같다(90일, 쓸 때마다 연장)
import { esc, cx, icon } from './core.js';
import { Button, TextField } from './controls.js';
import { Notice } from './shell.js';

/** "482913" → "482 913" */
const spaced = (code) => String(code).replace(/^(\d{3})(\d{3})$/, '$1 $2');

/**
 * 연결 코드 입력칸. 칸을 여섯 개로 쪼개지 않고 한 칸으로 둔다:
 * 붙여넣기·자동 채우기(autocomplete=one-time-code)·브라우저 에이전트 입력이 모두 쉽다.
 */
export function CodeInput({ id = 'code', label = '연결 코드', value = '', error, hint } = {}) {
  const desc = error
    ? `<p class="td-field__error" id="${esc(id)}-desc">${esc(error)}</p>`
    : hint ? `<p class="td-field__hint" id="${esc(id)}-desc">${esc(hint)}</p>` : '';
  return `<div class="${cx('td-field', error && 'td-field--error')}">
  <label class="td-field__label" for="${esc(id)}">${esc(label)}</label>
  <input class="td-input td-code-input" id="${esc(id)}" name="${esc(id)}" value="${esc(value)}" inputmode="numeric" autocomplete="one-time-code" pattern="[0-9 ]*" maxlength="7" placeholder="000 000" ${desc ? `aria-describedby="${esc(id)}-desc"` : ''} ${error ? 'aria-invalid="true"' : ''} required>
  ${desc}
</div>`;
}

/** 웹 · 기기 연결 폼. device 는 /connect?device=pickle 로 열면 미리 채워진다. */
export function ConnectForm({ device = '', code = '', error } = {}) {
  // 봇 웹 화면이라 그림·장식 없이 평범한 폼. 제목은 페이지(BotPage)가 단다.
  return `<form class="td-bot__form" method="post" action="/connect">
  <p>비밀번호 대신, 휴대폰 앱에서 만든 코드로 이 브라우저를 연결해요.</p>
  <ol class="td-steps">
    <li>휴대폰 앱에서 <strong>설정 → 기기 연결</strong>을 열고 <strong>연결 코드 만들기</strong>를 눌러요.</li>
    <li>앱에 나온 6자리 코드를 아래에 넣어요. 코드는 5분 동안 한 번만 쓸 수 있어요.</li>
  </ol>
  ${CodeInput({ value: code, error })}
  ${TextField({ id: 'device', label: '이 기기 이름', value: device, placeholder: '예: pickle, 회사 노트북', hint: '이 기기에서 넣은 할 일에 이 이름이 붙어요. 90일 동안 안 쓰면 연결이 끊겨요.', optional: true })}
  ${Button({ label: '연결', variant: 'primary', type: 'submit', attrs: 'id="connect-submit"' })}
</form>`;
}

/** 앱 · 연결 코드 보여주기. state: idle(만들기 전) | code(코드 보임) | done(연결됨) | expired(시간 지남) */
export function PairingPanel({ state = 'code', code = '482913', remaining = '4:52', connectUrl = 'https://내-서버/connect', device = 'pickle' } = {}) {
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
  <p class="td-draw__label">연결 코드</p>
  <p class="${cx('td-code', expired && 'is-expired')}" aria-label="연결 코드 ${esc(code.split('').join(' '))}">${esc(spaced(code))}</p>
  <p class="${cx('td-pairing__timer', expired && 'is-expired')}">${expired ? '시간이 지나서 이 코드는 못 써요.' : `${esc(remaining)} 남음 · 한 번만 쓸 수 있어요`}</p>
  <ol class="td-steps">
    <li>연결할 기기에서 <strong>${esc(connectUrl)}</strong> 을 열어요. 피클에게는 "이 주소 열어 줘"라고 하면 돼요.</li>
    <li>위 코드를 넣고 <strong>연결</strong>을 눌러요.</li>
  </ol>
  <div class="td-draw__actions">${expired ? Button({ label: '새 코드 만들기', variant: 'primary', iconName: 'reroll' }) : `${Button({ label: '코드 복사', variant: 'secondary' })}${Button({ label: '새 코드', variant: 'ghost', iconName: 'reroll' })}`}</div>
</section>`;
}

/**
 * 앱 · 서버에 처음 연결 (첫 기기). 아직 연결된 기기가 없으니 앱에서 코드를 만들 수 없다.
 * 대신 서버가 처음 켜질 때 로그에 "처음 연결 코드"를 한 번 찍어 준다(제안).
 */
export function FirstConnectForm({ server = '', error } = {}) {
  return `<form class="td-login" onsubmit="return false">
  <div class="td-login__brand"><span class="td-login__mark">${icon('gacha')}</span><div><h1 class="td-login__title">서버 연결</h1><p class="td-login__sub">이 앱을 집에 띄운 서버에 처음 연결해요</p></div></div>
  ${TextField({ id: 'server', label: '서버 주소', value: server, placeholder: 'https://내-pc.tailnet.ts.net' })}
  ${CodeInput({ id: 'setup-code', label: '처음 연결 코드', error, hint: '서버를 처음 켰을 때 화면(로그)에 나오는 6자리 코드예요. 한 번 쓰면 사라지고, 그다음 기기부터는 이 앱에서 코드를 만들어요.' })}
  ${Button({ label: '연결', variant: 'primary', type: 'submit', block: true })}
</form>`;
}
