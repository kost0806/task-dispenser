// 웹 = AI 비서(피클 등) 전용. 사람은 앱을 쓴다.
// 규칙: 애니메이션 없음, 그림 없음, 슬라이더 없음. 평범한 폼(라디오·글자 칸·날짜 칸)과 정의 목록·표만.
// 모든 칸에 보이는 라벨과 고정 id/name, 버튼 문구는 동작 그대로.
// DESIGN.md 도 따른다: 색 채운 버튼은 페이지에 하나, 아이콘만 있는 버튼 없음, 누르는 영역 48, 토큰·고대비, 왼쪽 정렬.
// 떠 있는 탭 막대와 움직임(원칙 1·6)은 봇에게 필요 없어 글자 메뉴와 정지 화면으로 둔다.
// 서버가 없다(Firebase 무료 구성): 정적 페이지의 스크립트가 폼(data-action)을 받아 Firestore 에 쓴다. 피클은 진짜 브라우저라 스크립트가 돈다.
import { esc, LEVELS, levelLabel } from './core.js';
import { Button, TextField } from './controls.js';
import { Notice } from './shell.js';

const LINKS = [
  { key: 'now', label: '지금 할 일', href: '/' },
  { key: 'add', label: '넣기', href: '/add' },
  { key: 'list', label: '목록', href: '/items' },
  { key: 'devices', label: '연결된 기기', href: '/settings' },
  { key: 'help', label: '사용법', href: '/help' },
];

/** 봇 웹 한 페이지: 글자 메뉴 + 제목 + 내용. */
export function BotPage({ title, active, notice, body, nav = true }) {
  return `<div class="td-bot">
  ${nav ? `<nav class="td-bot__nav" aria-label="메뉴">${LINKS.map((l) => `<a href="${l.href}" ${l.key === active ? 'aria-current="page"' : ''}>${l.label}</a>`).join('')}</nav>` : ''}
  <main class="td-bot__main">
    <h1 class="td-bot__title">${esc(title)}</h1>
    ${notice ? Notice(notice) : ''}
    ${body}
  </main>
</div>`;
}

/** 우선순위: 라디오 5개 (슬라이더 대신). 값은 1~5, 클수록 중요. */
export function PriorityRadios({ level = 3, name = 'priority' } = {}) {
  return `<fieldset class="td-bot__fieldset"><legend class="td-field__label">우선순위 (클수록 중요)</legend>
  <div class="td-bot__radios">${LEVELS.map(
    (l) => `<label><input type="radio" name="${esc(name)}" id="${esc(name)}-${l.level}" value="${l.level}" ${l.level === level ? 'checked' : ''}> ${l.level} ${esc(l.label)}</label>`,
  ).join('')}</div></fieldset>`;
}

function KindRadios({ value = 'task' } = {}) {
  return `<fieldset class="td-bot__fieldset"><legend class="td-field__label">종류</legend>
  <div class="td-bot__radios">
    <label><input type="radio" name="kind" id="kind-task" value="task" ${value === 'task' ? 'checked' : ''}> 할 일 (일정·마감이 있는 일)</label>
    <label><input type="radio" name="kind" id="kind-should_do" value="should_do" ${value === 'should_do' ? 'checked' : ''}> 해야하는데 (기한 없는 다짐)</label>
  </div></fieldset>`;
}

/** 버튼 하나짜리 폼. 봇이 누르기만 하면 된다. */
const actionForm = (action, label, variant = 'secondary', fields = '') =>
  `<form class="td-bot__inline" data-action="${esc(action)}">${fields}${Button({ label, variant, type: 'submit' })}</form>`;

/**
 * 지금 할 일 (뽑힌 캡슐을 글로). 정의 목록이라 봇이 읽기 쉽다.
 * draw 는 core 의 DrawView(facts·why·odds 포함) 또는 스토리용 예시(meta). 없으면 "뽑기" 버튼만.
 * empty: 뽑을 할 일이 하나도 없을 때.
 */
export function BotNow({ draw, snoozeOptions = [], empty = false } = {}) {
  if (!draw) {
    return `<section id="now" aria-labelledby="now-title">
  <h2 id="now-title" class="td-bot__h2">${empty ? '뽑을 할 일이 없어요' : '아직 뽑지 않았어요'}</h2>
  <p>${empty ? '들어온 할 일을 다 끝냈거나 미뤄 뒀어요. 아래 한 줄로 넣기나 넣기에서 새로 넣을 수 있어요.' : '점수가 비슷한 할 일 중 하나를 무작위로 뽑아요.'}</p>
  ${empty ? '' : actionForm('draw', '뽑기', 'primary')}
</section>`;
  }
  const odds = draw.odds ?? draw.pool.find((p) => p.title === draw.title)?.odds ?? '-';
  const why = draw.pool.length <= 1
    ? (draw.why ?? '후보가 하나라 확정')
    : `비슷한 점수의 후보 ${draw.pool.length}개 중 무작위 (뽑힐 확률 ${odds}%)`;
  const facts = draw.facts ?? (draw.meta ?? []).map((m) => {
    const [label, ...rest] = m.text.split(' ');
    return { label, value: rest.join(' ') };
  });
  const id = encodeURIComponent(draw.itemId ?? draw.id ?? 'current');
  return `<section id="now" aria-labelledby="now-title">
  <h2 id="now-title" class="td-bot__h2">지금 할 일: ${esc(draw.title)}</h2>
  <dl class="td-bot__dl">
    <dt>종류</dt><dd>${draw.kind === 'should_do' ? '해야하는데' : '할 일'}</dd>
    <dt>우선순위</dt><dd>${draw.level} ${esc(levelLabel(draw.level))}</dd>
    ${facts.map((f) => `<dt>${esc(f.label)}</dt><dd>${esc(f.value)}</dd>`).join('')}
    ${draw.note ? `<dt>메모</dt><dd>${esc(draw.note)}</dd>` : ''}
    ${draw.source ? `<dt>넣은 곳</dt><dd>${esc(draw.source)}${draw.needsReview ? ' (확인 필요)' : ''}</dd>` : ''}
    <dt>뽑힌 이유</dt><dd>${esc(why)}. 점수 ${esc(draw.score)} = ${draw.reasons.map((r) => `${esc(r.label)} +${esc(r.points)}`).join(', ')}</dd>
    <dt>다시 뽑기</dt><dd>오늘 ${esc(draw.rerollsLeft)}번 남음 (하루 2번)</dd>
  </dl>
  <div class="td-bot__actions">
    ${actionForm(`items/${id}/complete`, '완료', 'primary')}
    <form class="td-bot__inline" data-action="items/${id}/snooze">
      <label class="td-visually-hidden" for="snooze-preset">미룰 시간</label>
      <select class="td-input td-bot__select" id="snooze-preset" name="preset">${snoozeOptions.map((o) => `<option value="${esc(o.key)}">${esc(o.label)} (${esc(o.hint)})</option>`).join('')}</select>
      ${Button({ label: '미루기', variant: 'secondary', type: 'submit' })}
    </form>
    ${draw.rerollsLeft > 0 && draw.pool.length > 1 ? actionForm('reroll', '다시 뽑기') : ''}
  </div>
</section>`;
}

/** 한 줄로 넣기 (들은 말 그대로). */
export function BotCaptureForm() {
  return `<form class="td-bot__form" data-action="capture" aria-labelledby="capture-title">
  <h2 id="capture-title" class="td-bot__h2">한 줄로 넣기</h2>
  ${TextField({ id: 'text', label: '들은 말 그대로', placeholder: '예: 아 운동해야 하는데', hint: '"~해야 하는데"는 해야하는데로, "급"은 최우선으로 들어가요.' })}
  ${Button({ label: '넣기', variant: 'secondary', type: 'submit' })}
</form>`;
}

/** JSON 칸 안내의 기본 예시. 봇 웹은 core(bulkExample) 값을 넘긴다. */
const JSON_EXAMPLE = '[{"title":"치과 예약","kind":"task","priority":5,"due_at":"2026-12-05T18:00","estimated_minutes":30},{"title":"운동","kind":"should_do"}]';

const JSON_FIELDS = [
  ['title', '제목 (꼭 있어야 함)', '200자까지'],
  ['kind', '종류', '"task" 할 일(일정·마감이 있는 일, 기본) / "should_do" 해야하는데(기한 없는 다짐)'],
  ['priority', '우선순위', '1~5, 클수록 중요. 기본 3'],
  ['scheduled_at', '일정: 이 시각에 시작', '서울 시간 "2026-12-05T15:00" 또는 날짜만 "2026-12-05"(오전 9시)'],
  ['due_at', '마감', '서울 시간 "2026-12-05T18:00" 또는 날짜만 "2026-12-05"(23:59)'],
  ['estimated_minutes', '예상 소요 시간(분)', '1~1440'],
  ['note', '메모', '글자'],
];

/**
 * JSON 으로 한 번에 넣기: AI 비서용 지름길. 칸을 하나씩 채우면 화면을 여러 번 읽고 눌러야 해서 느리고 사용량이 많이 든다.
 * value: 틀려서 돌아왔을 때 다시 채워 둘 원문.
 */
export function BotJsonForm({ value = '', example = JSON_EXAMPLE, max = 50 } = {}) {
  return `<form class="td-bot__form" data-action="add-json" aria-labelledby="json-title">
  <h2 id="json-title" class="td-bot__h2">JSON으로 한 번에 넣기</h2>
  <p>할 일 여러 개를 JSON 배열 하나로 넣어요(${esc(max)}개까지). 하나라도 틀리면 아무것도 넣지 않고 몇 번째 항목이 왜 틀렸는지 알려 줘요.</p>
  ${TextField({ id: 'json', label: 'JSON', multiline: true, value, placeholder: example, hint: `예: ${example}`, attrs: 'rows="6" spellcheck="false" autocomplete="off"' })}
  ${Button({ label: 'JSON으로 넣기', variant: 'primary', type: 'submit', attrs: 'id="json-submit"' })}
  <div class="td-bot__scroll"><table class="td-bot__table" aria-label="JSON 칸">
  <thead><tr><th scope="col">칸</th><th scope="col">뜻</th><th scope="col">값</th></tr></thead>
  <tbody>${JSON_FIELDS.map(([k, label, v]) => `<tr><td><code>${esc(k)}</code></td><td>${esc(label)}</td><td>${esc(v)}</td></tr>`).join('')}</tbody>
  </table></div>
</form>`;
}

/**
 * 넣기 화면: JSON 으로 한 번에(주 버튼) + 칸마다 넣기. 날짜·시간은 YYYY-MM-DDTHH:MM (서울 시간).
 * json·example·max 는 JSON 칸으로 넘긴다.
 */
export function BotAddForm({ kind = 'task', level = 3, json = '', example, max } = {}) {
  return `${BotJsonForm({ value: json, example, max })}
<form class="td-bot__form" data-action="add" aria-labelledby="fields-title">
  <h2 id="fields-title" class="td-bot__h2">칸마다 넣기</h2>
  ${KindRadios({ value: kind })}
  ${TextField({ id: 'title', label: '제목', placeholder: '예: 분기 보고서 제출' })}
  ${PriorityRadios({ level })}
  ${TextField({ id: 'scheduled_at', label: '일정: 이 시각에 시작 (비워도 됨)', type: 'datetime-local', optional: true })}
  ${TextField({ id: 'due_at', label: '마감 (비워도 됨)', type: 'datetime-local', optional: true })}
  ${TextField({ id: 'estimated_minutes', label: '예상 소요 시간(분)', type: 'number', optional: true })}
  ${TextField({ id: 'note', label: '메모', multiline: true, optional: true })}
  ${Button({ label: '넣기', variant: 'secondary', type: 'submit', attrs: 'id="add-submit"' })}
</form>`;
}

/** 목록: 표. 열린 항목마다 완료 버튼. rows 는 core 의 RowView(id·status 포함) 또는 스토리용 예시. */
export function BotTable(rows = []) {
  if (!rows.length) return '<p>아직 넣은 할 일이 없어요. <a href="/add">넣기</a>에서 넣을 수 있어요.</p>';
  return `<table class="td-bot__table">
  <thead><tr><th scope="col">제목</th><th scope="col">종류</th><th scope="col">우선순위</th><th scope="col">일정·마감</th><th scope="col"><span class="td-visually-hidden">동작</span></th></tr></thead>
  <tbody>${rows
    .map(
      (r, i) => `<tr><td>${esc(r.title)}${r.needsReview ? ' <span class="td-pill">확인 필요</span>' : ''}</td><td>${r.kind === 'should_do' ? '해야하는데' : '할 일'}</td><td>${r.level} ${esc(levelLabel(r.level))}</td><td>${esc(r.meta)}</td><td>${(r.status ?? 'open') === 'open' ? actionForm(`items/${encodeURIComponent(r.id ?? `item-${i + 1}`)}/complete`, '완료') : (r.status === 'done' ? '끝냄' : '그만둠')}</td></tr>`,
    )
    .join('')}</tbody>
</table>`;
}

/** 사용법: 봇이 처음 읽는 글. 규칙만 짧게. */
export function BotHelp() {
  return `<section aria-labelledby="help-rules"><h2 id="help-rules" class="td-bot__h2">규칙</h2>
<ol class="td-bot__ol">
  <li>"뭐 해야 돼?"라고 물으면 <a href="/">지금 할 일</a>의 제목과 마감을 읽어 준다. "아직 뽑지 않았어요"면 <strong>뽑기</strong>를 누른다.</li>
  <li>할 일을 넣을 때는 <a href="/add">넣기</a>의 <strong>JSON으로 한 번에 넣기</strong>를 먼저 쓴다. 여러 개도 배열 하나로 한 번에 넣는다. 칸마다 넣기는 JSON을 쓸 수 없을 때만 쓴다.</li>
  <li>마감이나 시각이 있는 일은 kind <strong>"task"</strong>(할 일)로 넣고 scheduled_at·due_at 을 채운다. 시각은 서울 시간 "2026-12-05T18:00".</li>
  <li>"~해야 하는데"처럼 기한 없는 다짐은 kind <strong>"should_do"</strong>(해야하는데)로 넣는다.</li>
  <li>애매하면 <a href="/">지금 할 일</a> 아래 <strong>한 줄로 넣기</strong>에 들은 말을 그대로 넣는다.</li>
  <li>우선순위(priority)는 1~5. 클수록 중요. 사용자가 "급해"라고 하면 5 최우선, 말이 없으면 3 보통.</li>
  <li>했다고 하면 <strong>완료</strong>(해야하는데도 같다. 완료해도 목록에 남는다), 나중에 한다고 하면 <strong>미루기</strong>.</li>
  <li>사용자가 "다른 거"라고 하면 <strong>다시 뽑기</strong>. 다시 뽑기는 하루 2번이라 오늘 남은 횟수가 0이면 그렇다고 말한다.</li>
</ol></section>
<section aria-labelledby="help-conn"><h2 id="help-conn" class="td-bot__h2">연결이 끊기면</h2>
<p>이 브라우저의 저장소(쿠키·사이트 데이터)를 지우거나 사용자가 앱에서 연결을 끊으면 <a href="/connect">기기 연결</a> 화면이 나온다. 사용자에게 앱에서 새 연결 코드를 만들어 달라고 한다.</p></section>`;
}

/** 연결된 기기: 표. 봇은 자기 연결만 끊을 수 있다(다른 기기는 앱에서). */
export function BotDevices(devices = []) {
  return `<table class="td-bot__table">
  <thead><tr><th scope="col">기기</th><th scope="col">종류</th><th scope="col">마지막 사용</th><th scope="col"><span class="td-visually-hidden">동작</span></th></tr></thead>
  <tbody>${devices
    .map((d) => `<tr><td>${esc(d.name)}${d.current ? ' (지금 이 기기)' : ''}</td><td>${d.kind === 'api' ? '앱' : '웹'}</td><td>${esc(d.lastUsed)}</td><td>${d.current ? actionForm('devices/self/remove', '이 기기 연결 끊기') : ''}</td></tr>`)
    .join('')}</tbody>
</table>`;
}
