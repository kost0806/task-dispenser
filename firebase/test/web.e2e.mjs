// 봇 웹 끝까지 테스트: Firebase 에뮬레이터(auth, firestore) + web/dist(에뮬레이터 모드 빌드) + Playwright.
// 실행: (web) npm run build:emulator → (firebase) npm run test:web
// 피클이 하는 그대로: 연결 코드로 붙기 → 뽑기 → 다시 뽑기 → 완료 → 한 줄로 넣기 → 넣기 → 목록 → 연결된 기기 → 끊기.
import { spawn } from 'node:child_process';
import { createRequire } from 'node:module';
import { mkdirSync } from 'node:fs';
import { after, before, test } from 'node:test';
import assert from 'node:assert/strict';
import { initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, getDoc, getDocs, collection, setDoc } from 'firebase/firestore';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const OWNER = 'owner-uid';
const CODE = '48291374';
const BASE = 'http://127.0.0.1:5173';
const SHOTS = process.env.SHOTS_DIR;
let env, server, browser, page;

const now = Date.now();
const H = 3600 * 1000;
const item = (id, extra) => ({ id, kind: 'task', priority: 3, status: 'open', source: 'app', needs_review: false, done_count: 0, created_at: now - H, updated_at: now - H, ...extra });

before(async () => {
  env = await initializeTestEnvironment({ projectId: 'demo-td' });
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'config/owner'), { uid: OWNER, created_at: now });
    await setDoc(doc(db, `users/${OWNER}/items/a`), item('a', { title: '건강보험료 납부', due_at: now - 14 * H }));
    await setDoc(doc(db, `users/${OWNER}/items/b`), item('b', { title: '주말 부산 KTX 예매', priority: 5, due_at: now + 9 * H }));
    await setDoc(doc(db, `users/${OWNER}/items/c`), item('c', { title: '분기 보고서 제출', priority: 4, due_at: now + 3.5 * H, estimated_minutes: 60 }));
    await setDoc(doc(db, `users/${OWNER}/items/d`), item('d', { title: '책장 정리', priority: 1 }));
    await setDoc(doc(db, `pairCodes/${CODE}`), { owner: OWNER, device: 'pickle', expires_at: now + 4 * 60 * 1000 });
  });
  server = spawn('npx', ['vite', 'preview', '--host', '127.0.0.1', '--port', '5173', '--strictPort'], { cwd: new URL('../../web', import.meta.url).pathname, stdio: 'ignore' });
  for (let i = 0; i < 60; i++) {
    try {
      if ((await fetch(BASE)).ok) break;
    } catch {
      /* 아직 */
    }
    await new Promise((r) => setTimeout(r, 250));
  }
  browser = await chromium.launch();
  page = await browser.newPage({ viewport: { width: 800, height: 900 } });
  if (SHOTS) mkdirSync(SHOTS, { recursive: true });
});
after(async () => {
  await browser?.close();
  server?.kill();
  await env?.cleanup();
});

const shot = async (name) => SHOTS && page.screenshot({ path: `${SHOTS}/${name}.png`, fullPage: true });
const h1 = () => page.textContent('h1');
const notice = () => page.textContent('.td-notice').catch(() => '');
const submit = (label) => page.click(`button[type="submit"]:has-text("${label}")`);
const owner = () => env.withSecurityRulesDisabled(async (ctx) => ctx.firestore());

test('연결 안 된 브라우저는 기기 연결로 간다, 틀린 코드는 막힌다', async () => {
  await page.goto(`${BASE}/?x=1`);
  await page.waitForSelector('#connect-submit');
  assert.equal(new URL(page.url()).pathname, '/connect');
  await page.goto(`${BASE}/connect?device=pickle`);
  await page.waitForSelector('#connect-submit');
  assert.equal(await page.inputValue('#device'), 'pickle');
  await page.fill('#code', '1111 2222');
  await page.click('#connect-submit');
  await page.waitForSelector('.td-notice');
  assert.match(await notice(), /코드가 맞지 않거나/);
  await shot('connect-error');
});

test('연결 코드로 붙고 뽑는다', async () => {
  await page.fill('#code', '4829 1374');
  await page.click('#connect-submit');
  await page.waitForFunction(() => location.pathname === '/' && document.querySelector('#now'));
  assert.match(await notice(), /pickle 기기로 연결됐어요/);
  assert.match(await page.textContent('#now-title'), /아직 뽑지 않았어요/);
  await shot('now-before');
  await submit('뽑기');
  await page.waitForFunction(() => document.querySelector('#now-title')?.textContent.startsWith('지금 할 일:'));
  const text = await page.textContent('#now');
  assert.match(text, /뽑힌 이유/);
  assert.match(text, /오늘 2번 남음/);
  await shot('now-drawn');
  let first;
  await env.withSecurityRulesDisabled(async (ctx) => {
    first = (await getDoc(doc(ctx.firestore(), `users/${OWNER}/state/draw`))).data();
  });
  assert.equal(first.drawn_by, 'pickle');
  assert.ok(['a', 'b', 'c'].includes(first.item_id));

  await submit('다시 뽑기');
  await page.waitForFunction(() => document.querySelector('#now')?.textContent.includes('오늘 1번 남음'));
  let second;
  await env.withSecurityRulesDisabled(async (ctx) => {
    second = (await getDoc(doc(ctx.firestore(), `users/${OWNER}/state/draw`))).data();
  });
  assert.notEqual(second.item_id, first.item_id);
  assert.deepEqual(second.excluded, [first.item_id]);
});

test('완료하면 기록되고 다시 뽑기 화면이 된다', async () => {
  let drawn;
  await env.withSecurityRulesDisabled(async (ctx) => {
    drawn = (await getDoc(doc(ctx.firestore(), `users/${OWNER}/state/draw`))).data().item_id;
  });
  await submit('완료');
  await page.waitForFunction(() => document.querySelector('.td-notice')?.textContent.includes('완료했어요'));
  assert.match(await page.textContent('#now-title'), /아직 뽑지 않았어요/);
  await env.withSecurityRulesDisabled(async (ctx) => {
    const it = (await getDoc(doc(ctx.firestore(), `users/${OWNER}/items/${drawn}`))).data();
    assert.equal(it.status, 'done');
    assert.equal(it.done_count, 1);
  });
});

test('한 줄로 넣기와 넣기 폼', async () => {
  await page.fill('#text', '아 운동해야 하는데');
  await submit('넣기');
  await page.waitForFunction(() => document.querySelector('.td-notice')?.textContent.includes('넣었어요'));
  assert.match(await notice(), /운동해야 하는데 · 해야하는데/);

  await page.click('nav a:has-text("넣기")');
  await page.waitForSelector('form[data-action="add"]');
  await page.fill('#title', '');
  await submit('넣기');
  await page.waitForSelector('.td-notice');
  assert.match(await notice(), /제목을 써 주세요/);
  await page.fill('#title', '치과 예약');
  await page.check('#priority-5');
  await page.fill('#due_at', '2026-12-05T18:00');
  await page.fill('#estimated_minutes', '30');
  await shot('add');
  await submit('넣기');
  await page.waitForFunction(() => document.querySelector('.td-notice')?.textContent.includes('치과 예약'));
  assert.match(await notice(), /우선순위 5 최우선/);
  await env.withSecurityRulesDisabled(async (ctx) => {
    const all = (await getDocs(collection(ctx.firestore(), `users/${OWNER}/items`))).docs.map((d) => d.data());
    const dentist = all.find((x) => x.title === '치과 예약');
    assert.equal(dentist.source, 'pickle');
    assert.equal(dentist.estimated_minutes, 30);
    assert.equal(dentist.due_at, Date.parse('2026-12-05T09:00:00Z'));
    const gym = all.find((x) => x.title === '운동해야 하는데');
    assert.equal(gym.kind, 'should_do');
    assert.equal(gym.needs_review, true);
  });
});

test('목록에서 완료, 연결된 기기에서 끊기', async () => {
  await page.click('nav a:has-text("목록")');
  await page.waitForFunction(() => document.querySelector('h1')?.textContent === '목록');
  const table = await page.textContent('table');
  for (const t of ['치과 예약', '운동해야 하는데', '책장 정리']) assert.ok(table.includes(t), t);
  await shot('items');
  await page.click('tr:has-text("책장 정리") button:has-text("완료")');
  await page.waitForFunction(() => document.querySelector('.td-notice')?.textContent.includes('책장 정리'));

  await page.click('nav a:has-text("연결된 기기")');
  await page.waitForFunction(() => document.querySelector('h1')?.textContent === '연결된 기기');
  assert.match(await page.textContent('table'), /pickle \(지금 이 기기\)/);
  await shot('settings');
  await submit('이 기기 연결 끊기');
  await page.waitForFunction(() => location.pathname === '/connect');
  await env.withSecurityRulesDisabled(async (ctx) => {
    assert.equal((await getDocs(collection(ctx.firestore(), `users/${OWNER}/devices`))).size, 0);
  });
});
