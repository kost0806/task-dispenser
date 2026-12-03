// 봇 웹: AI 비서(피클 같은 브라우저 에이전트) 전용. 사람은 앱을 쓴다.
// 화면 마크업은 디자인 시스템(design/src/components/bot.js)을 그대로 쓰고, 폼은 data-action 으로 받는다.
import '../../design/src/styles/tokens.css';
import '../../design/src/styles/base.css';
import '../../design/src/styles/components.css';
import { BotAddForm, BotCaptureForm, BotDevices, BotHelp, BotNow, BotPage, BotTable } from '../../design/src/components/bot.js';
import { ConnectForm } from '../../design/src/components/pairing.js';
import { esc } from '../../design/src/components/core.js';
import { core, J } from './core.js';
import * as data from './data.js';

const app = document.getElementById('app');
let pending = null; // 다음 화면에 한 번 보여 줄 안내 {tone, text}
let jsonDraft = ''; // JSON 넣기가 틀렸을 때 칸에 다시 채워 둘 원문(비서가 처음부터 다시 쓰지 않게)
const say = (tone, text) => (pending = { tone, text });
const take = () => {
  const n = pending;
  pending = null;
  return n;
};

const TITLES = { '/': '지금 할 일', '/add': '넣기', '/items': '목록', '/settings': '연결된 기기', '/help': '사용법', '/connect': '기기 연결' };

// ------------------------------------------------------------------ 이동
function go(path, { replace = false } = {}) {
  history[replace ? 'replaceState' : 'pushState']({}, '', path);
  return render();
}
window.addEventListener('popstate', () => render());
document.addEventListener('click', (e) => {
  const a = e.target.closest('a[href^="/"]');
  if (!a || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey) return;
  e.preventDefault();
  go(a.getAttribute('href'));
});
document.addEventListener('submit', async (e) => {
  const form = e.target.closest('form[data-action]');
  if (!form) return;
  e.preventDefault();
  const buttons = [...form.querySelectorAll('button')];
  buttons.forEach((b) => (b.disabled = true));
  try {
    await act(form.dataset.action, new FormData(form));
  } catch (err) {
    fail(err);
    await render();
  } finally {
    buttons.forEach((b) => (b.disabled = false));
  }
});

function fail(err) {
  if (data.isDisconnected(err)) {
    say('danger', '연결이 끊겼어요. 휴대폰 앱의 설정 → 기기 연결에서 새 연결 코드를 만들어 넣어 주세요.');
    history.replaceState({}, '', '/connect');
    return;
  }
  // core 의 검증 오류와 UserError 는 한국어 문구라 그대로 보여 준다.
  const text = err instanceof data.UserError || /[가-힣]/.test(err?.message ?? '') ? err.message : `문제가 생겼어요. 잠시 뒤 다시 해 주세요. (${err?.code ?? err?.message ?? err})`;
  say('danger', text);
}

// ------------------------------------------------------------------ 화면
async function render() {
  const path = location.pathname.replace(/\/+$/, '') || '/';
  const title = TITLES[path] ?? '찾을 수 없음';
  document.title = `${title} · 지금 뭐해? (AI 비서용)`;
  if (!data.configured) {
    app.innerHTML = BotPage({ title: '설정이 필요해요', nav: false, body: '<p>web/firebase-config.json 이 없어요. docs/FIREBASE_SETUP.md 의 순서대로 Firebase 웹 앱 설정을 넣고 다시 배포해 주세요.</p>' });
    return;
  }
  if (path !== '/connect' && path !== '/help' && !data.session()) {
    history.replaceState({}, '', `/connect${location.search}`);
    return render();
  }
  try {
    app.innerHTML = await (PAGES[path] ?? notFound)();
  } catch (err) {
    fail(err);
    if (location.pathname !== path) return render();
    app.innerHTML = BotPage({ title, active: activeOf(path), notice: take(), body: '<p><a href="/">처음으로</a></p>' });
  }
  app.querySelector('h1')?.setAttribute('tabindex', '-1');
}
const activeOf = (path) => ({ '/': 'now', '/add': 'add', '/items': 'list', '/settings': 'devices', '/help': 'help' })[path];

const PAGES = {
  async '/'() {
    const { items, state } = await data.load();
    const now = Date.now();
    const cur = JSON.parse(core.current(J(items), state ? J(state) : null, now));
    let notice = take();
    if (!notice && cur.status === 'stale' && cur.reason === 'pushed_out') {
      notice = { tone: 'info', text: '더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요. 뽑기를 눌러 다시 뽑아 주세요.' };
    }
    const empty = !cur.view && core.draw(J(items), null, now, 0, 'check') == null;
    return BotPage({
      title: '지금 할 일',
      active: 'now',
      notice,
      body: BotNow({ draw: cur.view, snoozeOptions: JSON.parse(core.snoozeOptions(now)), empty }) + BotCaptureForm(),
    });
  },
  async '/add'() {
    const json = jsonDraft;
    jsonDraft = '';
    return BotPage({ title: '넣기', active: 'add', notice: take(), body: BotAddForm({ json, example: core.bulkExample(), max: core.bulkMax() }) });
  },
  async '/items'() {
    const { items } = await data.load();
    return BotPage({ title: '목록', active: 'list', notice: take(), body: `<div class="td-bot__scroll">${BotTable(JSON.parse(core.rows(J(items), Date.now())))}</div>` });
  },
  async '/settings'() {
    const list = await data.devices();
    const now = Date.now();
    const rows = list.map((d) => ({
      name: d.name,
      kind: 'web',
      current: d.current,
      lastUsed: core.dateTime(d.last_used_at ?? d.created_at ?? now, now),
    }));
    return BotPage({
      title: '연결된 기기',
      active: 'devices',
      notice: take(),
      body: `<p>이 브라우저의 저장소를 지우거나 앱에서 끊을 때까지 연결돼 있어요. 다른 기기를 끊거나 새 기기를 붙이는 건 휴대폰 앱의 설정 → 기기 연결에서 해요.</p><div class="td-bot__scroll">${BotDevices(rows)}</div>`,
    });
  },
  async '/help'() {
    return BotPage({ title: '사용법 (AI 비서용)', active: 'help', nav: Boolean(data.session()), notice: take(), body: BotHelp() });
  },
  async '/connect'() {
    if (data.session()) {
      history.replaceState({}, '', '/');
      return PAGES['/']();
    }
    const device = new URLSearchParams(location.search).get('device') ?? '';
    return BotPage({ title: '기기 연결', nav: false, notice: take(), body: `<div style="max-width: 420px">${ConnectForm({ device })}</div>` });
  },
};
const notFound = async () => BotPage({ title: '찾을 수 없음', notice: take(), body: '<p>없는 주소예요. <a href="/">지금 할 일</a>로 가세요.</p>' });

// ------------------------------------------------------------------ 동작 (form data-action)
async function act(action, fd) {
  const field = (k) => (fd.get(k) ?? '').toString();
  if (action === 'connect') {
    const { name } = await data.connect(field('code'), field('device'));
    say('success', `${name} 기기로 연결됐어요. 처음이면 사용법을 읽어 주세요.`);
    return go('/', { replace: true });
  }
  if (action === 'draw' || action === 'reroll') {
    const view = await data.draw(action);
    if (!view) say('info', action === 'reroll' ? '오늘 다시 뽑기를 다 썼거나 남은 후보가 없어요.' : '뽑을 할 일이 없어요.');
    return go('/', { replace: true });
  }
  if (action === 'capture') {
    const text = field('text').trim();
    if (!text) throw new data.UserError('넣을 말을 써 주세요.');
    const item = await data.putItem((id, now, by) => core.capture(text, id, now, by));
    say('success', `넣었어요 (확인 필요): ${item.title} · ${item.kind === 'should_do' ? '해야하는데' : '할 일'} · 우선순위 ${item.priority} ${core.priorityLabel(item.priority)}`);
    return go('/', { replace: true });
  }
  if (action === 'add') {
    const input = {
      kind: field('kind') || 'task',
      title: field('title'),
      priority: Number(field('priority') || 3),
      scheduled_at: field('scheduled_at') || null,
      due_at: field('due_at') || null,
      estimated_minutes: field('estimated_minutes') || null,
      note: field('note') || null,
    };
    const item = await data.putItem((id, now, by) => core.newItem(J(input), id, now, by));
    say('success', `넣었어요: ${item.title} · 우선순위 ${item.priority} ${core.priorityLabel(item.priority)}${item.due_at ? ` · 마감 ${core.dateTime(item.due_at, Date.now())}` : ''}`);
    return go('/add', { replace: true });
  }
  if (action === 'add-json') {
    const text = field('json');
    let items;
    try {
      items = await data.putItems((now, by) => core.newItems(text, now, by));
    } catch (err) {
      jsonDraft = text;
      throw err;
    }
    const kinds = (it) => (it.kind === 'should_do' ? '해야하는데' : '할 일');
    say('success', `${items.length}개 넣었어요: ${items.map((it) => `${it.title}(${kinds(it)} · 우선순위 ${it.priority})`).join(', ')}`);
    return go('/add', { replace: true });
  }
  if (action === 'devices/self/remove') {
    await data.disconnectSelf();
    say('info', '이 기기 연결을 끊었어요. 다시 붙이려면 앱에서 새 연결 코드를 만들어 주세요.');
    return go('/connect', { replace: true });
  }
  const m = action.match(/^items\/([^/]+)\/(complete|snooze)$/);
  if (m) {
    const id = decodeURIComponent(m[1]);
    if (m[2] === 'complete') {
      const item = await data.changeItem(id, (json, now) => core.complete(json, now));
      say('success', `완료했어요: ${item.title}`);
    } else {
      const preset = field('preset');
      const item = await data.changeItem(id, (json, now) => core.snooze(json, preset, now));
      say('success', `미뤘어요: ${item.title} → ${core.dateTime(item.snoozed_until, Date.now())}까지`);
    }
    return go(location.pathname === '/items' ? '/items' : '/', { replace: true });
  }
  throw new data.UserError(`모르는 동작이에요: ${esc(action)}`);
}

render();
