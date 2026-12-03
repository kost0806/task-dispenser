// 보안 규칙 테스트: firebase emulators:exec 로 Firestore 에뮬레이터 위에서 돈다 (npm test).
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc, deleteDoc, writeBatch, collection, getDocs, query, where } from 'firebase/firestore';

const OWNER = 'owner-uid';
const OTHER = 'other-uid';
const BOT = 'bot-uid'; // 피클 브라우저의 익명 계정
const CODE = '48291374';
let env;

const google = (uid) => env.authenticatedContext(uid, { firebase: { sign_in_provider: 'google.com' } }).firestore();
const anon = (uid) => env.authenticatedContext(uid, { firebase: { sign_in_provider: 'anonymous' } }).firestore();
const item = (id, extra = {}) => ({
  id, kind: 'task', title: '보고서', priority: 3, status: 'open', source: 'app', created_at: 1, updated_at: 1, ...extra,
});

async function seedOwner() {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'config/owner'), { uid: OWNER, created_at: 1 });
  });
}

/** 피클이 코드로 붙는 batch: 코드 차지 + 기기 문서 */
function claim(db, code = CODE, owner = OWNER, uid = BOT) {
  const b = writeBatch(db);
  b.update(doc(db, `pairCodes/${code}`), { claimed_by: uid });
  b.set(doc(db, `users/${owner}/devices/${uid}`), { name: 'pickle', code, created_at: Date.now() });
  return b.commit();
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-td',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(async () => env?.cleanup());
beforeEach(async () => env.clearFirestore());

describe('주인 정하기', () => {
  test('처음 로그인한 구글 계정이 주인이 된다, 두 번째는 못 바꾼다', async () => {
    await assertSucceeds(setDoc(doc(google(OWNER), 'config/owner'), { uid: OWNER, created_at: 1 }));
    await assertFails(setDoc(doc(google(OTHER), 'config/owner'), { uid: OTHER, created_at: 2 }));
    await assertFails(deleteDoc(doc(google(OWNER), 'config/owner')));
  });
  test('익명 계정은 주인이 될 수 없다', async () => {
    await assertFails(setDoc(doc(anon(BOT), 'config/owner'), { uid: BOT, created_at: 1 }));
  });
  test('남의 uid 로 주인을 적을 수 없다', async () => {
    await assertFails(setDoc(doc(google(OTHER), 'config/owner'), { uid: OWNER, created_at: 1 }));
  });
});

describe('할 일', () => {
  beforeEach(seedOwner);
  test('주인은 읽고 쓰고 지운다', async () => {
    const db = google(OWNER);
    await assertSucceeds(setDoc(doc(db, `users/${OWNER}/items/a`), item('a')));
    await assertSucceeds(getDoc(doc(db, `users/${OWNER}/items/a`)));
    await assertSucceeds(deleteDoc(doc(db, `users/${OWNER}/items/a`)));
  });
  test('주인이 아닌 구글 계정은 못 본다', async () => {
    await assertFails(getDoc(doc(google(OTHER), `users/${OWNER}/items/a`)));
    await assertFails(setDoc(doc(google(OTHER), `users/${OTHER}/items/a`), item('a'))); // 주인이 아니면 자기 공간도 못 만든다
  });
  test('잘못된 값은 막는다', async () => {
    const db = google(OWNER);
    await assertFails(setDoc(doc(db, `users/${OWNER}/items/a`), item('a', { priority: 6 })));
    await assertFails(setDoc(doc(db, `users/${OWNER}/items/a`), item('a', { title: '' })));
    await assertFails(setDoc(doc(db, `users/${OWNER}/items/a`), item('b')));
  });
  test('연결 안 된 익명 계정은 못 본다', async () => {
    await assertFails(getDoc(doc(anon(BOT), `users/${OWNER}/items/a`)));
  });
});

describe('연결 코드로 기기 붙이기', () => {
  beforeEach(seedOwner);
  const fresh = () => ({ owner: OWNER, device: 'pickle', expires_at: Date.now() + 4 * 60 * 1000 });

  test('주인만 코드를 만들고, 5분을 넘기거나 8자리가 아니면 안 된다', async () => {
    await assertSucceeds(setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh()));
    await assertFails(setDoc(doc(google(OTHER), 'pairCodes/11112222'), { ...fresh(), owner: OTHER }));
    await assertFails(setDoc(doc(google(OWNER), 'pairCodes/33334444'), { ...fresh(), expires_at: Date.now() + 10 * 60 * 1000 }));
    await assertFails(setDoc(doc(google(OWNER), 'pairCodes/123456'), fresh()));
    await assertFails(setDoc(doc(anon(BOT), 'pairCodes/55556666'), { ...fresh(), owner: BOT }));
  });

  test('코드를 아는 익명 계정이 차지하고 기기가 되면, 주인의 할 일을 읽고 넣는다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    await setDoc(doc(google(OWNER), `users/${OWNER}/items/a`), item('a'));
    const bot = anon(BOT);
    const snap = await assertSucceeds(getDoc(doc(bot, `pairCodes/${CODE}`)));
    if (snap.data().owner !== OWNER) throw new Error('owner 를 못 읽음');
    await assertSucceeds(claim(bot));
    await assertSucceeds(getDoc(doc(bot, `users/${OWNER}/items/a`)));
    await assertSucceeds(setDoc(doc(bot, `users/${OWNER}/items/b`), item('b', { source: 'pickle' })));
    await assertFails(deleteDoc(doc(bot, `users/${OWNER}/items/a`))); // 지우기는 주인만
  });

  test('기기(AI 비서)는 뽑기·다시 뽑기·완료·미루기를 못 한다, 주인은 한다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    await setDoc(doc(google(OWNER), `users/${OWNER}/items/a`), item('a'));
    await setDoc(doc(google(OWNER), `users/${OWNER}/state/draw`), { item_id: 'a', pool: [], drawn_at: 1, reroll_date: '2026-12-01' });
    const bot = anon(BOT);
    await claim(bot);
    const draw = { item_id: 'a', pool: [], drawn_at: 2, reroll_date: '2026-12-01', drawn_by: 'pickle' };
    await assertSucceeds(getDoc(doc(bot, `users/${OWNER}/state/draw`))); // 지금 뽑힌 일은 읽는다
    await assertFails(setDoc(doc(bot, `users/${OWNER}/state/draw`), draw)); // 뽑기·다시 뽑기
    await assertFails(deleteDoc(doc(bot, `users/${OWNER}/state/draw`)));
    await assertFails(setDoc(doc(bot, `users/${OWNER}/items/a`), item('a', { status: 'done', done_count: 1 }))); // 완료
    await assertFails(updateDoc(doc(bot, `users/${OWNER}/items/a`), { snoozed_until: 5 })); // 미루기
    await assertSucceeds(setDoc(doc(google(OWNER), `users/${OWNER}/state/draw`), draw));
    await assertSucceeds(setDoc(doc(google(OWNER), `users/${OWNER}/items/a`), item('a', { status: 'done', done_count: 1 })));
  });

  test('연결된 기기는 JSON 넣기처럼 batch 하나로 50개를 넣는다, 하나라도 틀리면 전부 막힌다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    const bot = anon(BOT);
    await claim(bot);
    const put = (n, bad) => {
      const b = writeBatch(bot);
      for (let i = 0; i < n; i++) {
        const ref = doc(collection(bot, `users/${OWNER}/items`));
        b.set(ref, item(ref.id, { source: 'pickle', ...(bad && i === n - 1 ? { priority: 9 } : {}) }));
      }
      return b.commit();
    };
    await assertSucceeds(put(50));
    await assertFails(put(3, true));
    await env.withSecurityRulesDisabled(async (ctx) => {
      const all = await getDocs(collection(ctx.firestore(), `users/${OWNER}/items`));
      if (all.size !== 50) throw new Error(`50개여야 하는데 ${all.size}개`);
    });
  });

  test('코드는 한 번만 쓴다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    await assertSucceeds(claim(anon(BOT)));
    await assertFails(claim(anon('bot-2'), CODE, OWNER, 'bot-2'));
    await assertFails(getDoc(doc(anon('bot-2'), `pairCodes/${CODE}`)));
  });

  test('시간이 지난 코드는 못 쓴다', async () => {
    await env.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), `pairCodes/${CODE}`), { ...fresh(), expires_at: Date.now() - 1000 }));
    await assertFails(getDoc(doc(anon(BOT), `pairCodes/${CODE}`)));
    await assertFails(claim(anon(BOT)));
  });

  test('코드 없이 기기 문서를 만들 수 없다', async () => {
    await assertFails(setDoc(doc(anon(BOT), `users/${OWNER}/devices/${BOT}`), { name: 'pickle', code: CODE, created_at: 1 }));
  });

  test('코드 목록은 남이 못 본다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    await assertFails(getDocs(collection(anon(BOT), 'pairCodes')));
    await assertSucceeds(getDocs(query(collection(google(OWNER), 'pairCodes'), where('owner', '==', OWNER))));
  });

  test('주인이 기기를 지우면 바로 끊긴다, 기기는 자기 연결만 끊는다', async () => {
    await setDoc(doc(google(OWNER), `pairCodes/${CODE}`), fresh());
    await setDoc(doc(google(OWNER), `users/${OWNER}/items/a`), item('a'));
    await claim(anon(BOT));
    await assertSucceeds(deleteDoc(doc(google(OWNER), `users/${OWNER}/devices/${BOT}`)));
    await assertFails(getDoc(doc(anon(BOT), `users/${OWNER}/items/a`)));

    await setDoc(doc(google(OWNER), 'pairCodes/11223344'), fresh());
    await claim(anon(BOT), '11223344');
    await env.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), `users/${OWNER}/devices/other-bot`), { name: 'x', code: 'y', created_at: 1 }));
    await assertFails(deleteDoc(doc(anon(BOT), `users/${OWNER}/devices/other-bot`)));
    await assertSucceeds(updateDoc(doc(anon(BOT), `users/${OWNER}/devices/${BOT}`), { last_used_at: Date.now() }));
    await assertSucceeds(deleteDoc(doc(anon(BOT), `users/${OWNER}/devices/${BOT}`)));
  });
});
