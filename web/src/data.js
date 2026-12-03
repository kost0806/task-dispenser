// Firebase(익명 로그인 + Firestore) 읽고 쓰기. 규칙 계산은 core(td-core)가 한다.
// 경로·문서 모양은 core 의 store/Docs.kt, 권한은 firebase/firestore.rules.
import { initializeApp } from 'firebase/app';
import { connectAuthEmulator, getAuth, onAuthStateChanged, signInAnonymously } from 'firebase/auth';
import {
  collection,
  connectFirestoreEmulator,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  initializeFirestore,
  runTransaction,
  setDoc,
  updateDoc,
  writeBatch,
} from 'firebase/firestore';
import { core, J } from './core.js';

/** 사람(또는 봇)에게 그대로 보여 줄 오류. */
export class UserError extends Error {}

const configs = import.meta.glob('../firebase-config.json', { eager: true, import: 'default' });
export const emulator = import.meta.env.VITE_EMULATOR === '1';
const firebaseConfig = emulator
  ? { apiKey: 'demo-key', authDomain: 'localhost', projectId: import.meta.env.VITE_PROJECT_ID || 'demo-td', appId: 'demo' }
  : (Object.values(configs)[0] ?? null);

/** web/firebase-config.json 이 있는지 (없으면 설정 안내 화면). */
export const configured = Boolean(firebaseConfig?.projectId);

let auth;
let db;
if (configured) {
  const app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  db = initializeFirestore(app, {});
  if (emulator) {
    connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
    connectFirestoreEmulator(db, '127.0.0.1', 8080);
  }
}

// ------------------------------------------------------------------ 연결 정보 (이 브라우저에만)
const KEY = 'td.connection';
/** {owner, name} 또는 null. 익명 계정과 함께 이 브라우저에만 남는다. */
export function session() {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? 'null');
  } catch {
    return null;
  }
}
function remember(s) {
  try {
    localStorage.setItem(KEY, JSON.stringify(s));
  } catch {
    /* 저장이 막힌 브라우저: 이번 탭에서만 연결된다 */
  }
}
export function forget() {
  try {
    localStorage.removeItem(KEY);
  } catch {
    /* 무시 */
  }
}

let readyUser;
function authReady() {
  readyUser ??= new Promise((resolve) => {
    const off = onAuthStateChanged(auth, (u) => {
      off();
      resolve(u);
    });
  });
  return readyUser;
}
async function user() {
  const u = auth.currentUser ?? (await authReady());
  return u ?? (await signInAnonymously(auth)).user;
}

const BAD_CODE = '코드가 맞지 않거나 시간이 지났어요. 앱에서 새 코드를 만들어 주세요.';
const isDenied = (e) => e?.code === 'permission-denied';

/** 연결이 끊겼는지(주인이 기기를 지웠거나 저장소를 지움). 끊겼으면 연결 정보를 지운다. */
export function isDisconnected(e) {
  if (!isDenied(e)) return false;
  forget();
  return true;
}

// ------------------------------------------------------------------ 기기 연결
/** 연결 코드(8자리)로 이 브라우저를 주인에게 붙인다. */
export async function connect(rawCode, rawName) {
  const code = String(rawCode ?? '').replace(/\D/g, '');
  if (code.length !== 8) throw new UserError('연결 코드는 숫자 8자리예요. 앱의 설정 → 기기 연결에서 만든 코드를 넣어 주세요.');
  const u = await user();
  let snap;
  try {
    snap = await getDoc(doc(db, 'pairCodes', code));
  } catch (e) {
    if (isDenied(e)) throw new UserError(BAD_CODE);
    throw e;
  }
  if (!snap.exists()) throw new UserError(BAD_CODE);
  const { owner, device } = snap.data();
  const name = String(rawName || device || 'bot').trim().slice(0, 40) || 'bot';
  const b = writeBatch(db);
  b.update(doc(db, 'pairCodes', code), { claimed_by: u.uid });
  b.set(doc(db, 'users', owner, 'devices', u.uid), { name, code, created_at: Date.now() });
  try {
    await b.commit();
  } catch (e) {
    if (isDenied(e)) throw new UserError(BAD_CODE);
    throw e;
  }
  remember({ owner, name });
  return { owner, name };
}

/** 이 기기 연결 끊기 (자기 자신만). */
export async function disconnectSelf() {
  const s = session();
  const u = await user();
  if (s) await deleteDoc(doc(db, 'users', s.owner, 'devices', u.uid)).catch(() => {});
  forget();
}

// ------------------------------------------------------------------ 읽기
const itemsCol = (owner) => collection(db, 'users', owner, 'items');
const drawRef = (owner) => doc(db, 'users', owner, 'state', 'draw');

/** 할 일 전체 + 지금 뽑힌 캡슐 상태. */
export async function load() {
  const s = session();
  const u = await user();
  const [itemsSnap, stateSnap] = await Promise.all([getDocs(itemsCol(s.owner)), getDoc(drawRef(s.owner))]);
  touch(s.owner, u.uid);
  return {
    items: itemsSnap.docs.map((d) => ({ ...d.data(), id: d.id })),
    state: stateSnap.exists() ? stateSnap.data() : null,
    uid: u.uid,
  };
}

/** 연결된 기기 목록. */
export async function devices() {
  const s = session();
  const u = await user();
  const snap = await getDocs(collection(db, 'users', s.owner, 'devices'));
  return snap.docs.map((d) => ({ uid: d.id, ...d.data(), current: d.id === u.uid }));
}

/** 마지막 사용 시각은 30분에 한 번만 적는다(무료 한도 아끼기). */
function touch(owner, uid) {
  const k = 'td.touched';
  let last = 0;
  try {
    last = Number(localStorage.getItem(k) ?? 0);
  } catch {
    /* 무시 */
  }
  if (Date.now() - last < 30 * 60 * 1000) return;
  try {
    localStorage.setItem(k, String(Date.now()));
  } catch {
    /* 무시 */
  }
  updateDoc(doc(db, 'users', owner, 'devices', uid), { last_used_at: Date.now() }).catch(() => {});
}

// ------------------------------------------------------------------ 쓰기
/** 뽑기 / 다시 뽑기. 상태 문서는 트랜잭션으로 써서 앱과 동시에 눌러도 하나만 남는다. 뽑을 게 없으면 null. */
export async function draw(mode = 'draw') {
  const s = session();
  const { items } = await load();
  return runTransaction(db, async (tx) => {
    const cur = await tx.get(drawRef(s.owner));
    const state = cur.exists() ? cur.data() : null;
    const now = Date.now();
    const out =
      mode === 'reroll'
        ? state && core.reroll(J(items), J(state), now, Math.random(), s.name)
        : core.draw(J(items), state ? J(state) : null, now, Math.random(), s.name);
    if (!out) return null;
    const res = JSON.parse(out);
    tx.set(drawRef(s.owner), res.state);
    return res.view;
  });
}

/** 항목 하나를 core 함수로 바꿔서 통째로 다시 쓴다. 바뀐 문서를 돌려준다. */
export async function changeItem(id, change) {
  const s = session();
  const ref = doc(itemsCol(s.owner), id);
  const snap = await getDoc(ref);
  if (!snap.exists()) throw new UserError('그 할 일을 찾을 수 없어요. 목록을 다시 열어 주세요.');
  const next = JSON.parse(change(J({ ...snap.data(), id }), Date.now()));
  await setDoc(ref, next);
  return next;
}

/** 새 항목 문서(core 가 만든 JSON)를 넣는다. */
export async function putItem(makeJson) {
  const s = session();
  const ref = doc(itemsCol(s.owner));
  const item = JSON.parse(makeJson(ref.id, Date.now(), s.name));
  await setDoc(ref, item);
  return item;
}

/**
 * 새 항목 여러 개(core 가 만든 JSON 배열)를 batch 하나로 넣는다. 전부 들어가거나 하나도 안 들어간다.
 * makeJson(now, by) 는 id 가 빈 문서 배열을 돌려주고, 여기서 Firestore 문서 id 를 채운다.
 */
export async function putItems(makeJson) {
  const s = session();
  const docs = JSON.parse(makeJson(Date.now(), s.name));
  const b = writeBatch(db);
  const items = docs.map((d) => {
    const ref = doc(itemsCol(s.owner));
    const item = { ...d, id: ref.id };
    b.set(ref, item);
    return item;
  });
  await b.commit();
  return items;
}
