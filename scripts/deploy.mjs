#!/usr/bin/env node
// Firebase 에 올리기: 보안 규칙 + 색인 + 봇 웹(Hosting). docs/FIREBASE_SETUP.md 6단계.
//
//   node scripts/deploy.mjs           확인 → 빌드 → 배포
//   node scripts/deploy.mjs --check   넣은 설정 파일만 확인 (아무것도 바꾸지 않음)
//   node scripts/deploy.mjs --build   확인 → 빌드까지만 (배포 안 함)
//
// 하는 일
//  1. web/firebase-config.json 을 읽는다. 콘솔에서 복사한 `const firebaseConfig = {...};` 를 그대로 붙여 넣어도
//     된다(깨끗한 JSON 으로 바꿔 저장한다).
//  2. app/google-services.json 이 같은 프로젝트인지, 패키지 이름·Google 로그인·SHA-1 이 들어 있는지 본다.
//  3. .firebaserc 에 프로젝트 ID 를 적는다.
//  4. 필요한 npm 패키지를 깔고, 봇 웹을 빌드한다(core JS 빌드에 JDK 17 이 필요).
//  5. firebase deploy --only firestore:rules,firestore:indexes,hosting (로그인이 안 돼 있으면 로그인부터).
//     GOOGLE_APPLICATION_CREDENTIALS 가 있으면 로그인 대신 그 서비스 계정 키로 올린다(GitHub Actions).
import { spawnSync } from 'node:child_process';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const PACKAGE = 'io.github.kost0806.taskdispenser';
const WEB_CONFIG = join(ROOT, 'web/firebase-config.json');
const ANDROID_CONFIG = join(ROOT, 'app/google-services.json');
const WIN = process.platform === 'win32';

const args = new Set(process.argv.slice(2));
const mode = args.has('--check') ? 'check' : args.has('--build') ? 'build' : 'deploy';

const ok = (m) => console.log(`  ✓ ${m}`);
const warn = (m) => console.log(`  ! ${m}`);
const problems = [];
const fail = (m) => {
  problems.push(m);
  console.log(`  ✗ ${m}`);
};
const step = (m) => console.log(`\n${m}`);

function run(cmd, cmdArgs, { cwd = ROOT, capture = false } = {}) {
  const r = spawnSync(cmd, cmdArgs, {
    cwd,
    stdio: capture ? ['inherit', 'pipe', 'pipe'] : 'inherit',
    encoding: 'utf8',
    shell: WIN,
  });
  return { status: r.status ?? 1, out: `${r.stdout ?? ''}${r.stderr ?? ''}` };
}

function stop(message) {
  console.error(`\n멈췄어요: ${message}`);
  process.exit(1);
}

// ------------------------------------------------------------------ 1. 웹 설정
/** JSON 이거나, 콘솔이 보여 주는 JS 객체(`const firebaseConfig = { apiKey: "…", … };`)를 받는다. */
function parseLenient(text) {
  try {
    return JSON.parse(text);
  } catch {
    /* JS 객체 모양으로 다시 시도 */
  }
  const start = text.indexOf('{');
  const end = text.lastIndexOf('}');
  if (start < 0 || end < start) return null;
  const body = text
    .slice(start, end + 1)
    .replace(/(^|[\s,{])\/\/[^\n]*$/gm, '$1') // 줄 주석 (https:// 는 건드리지 않게 앞이 공백·쉼표·{ 일 때만)
    .replace(/\/\*[\s\S]*?\*\//g, '') // 블록 주석
    .replace(/'([^'\\]*)'/g, '"$1"') // 작은따옴표 → 큰따옴표
    .replace(/([{,]\s*)([A-Za-z_$][\w$]*)\s*:/g, '$1"$2":') // 따옴표 없는 키
    .replace(/,\s*}/g, '}'); // 끝 쉼표
  try {
    return JSON.parse(body);
  } catch {
    return null;
  }
}

step('1. 봇 웹 설정 (web/firebase-config.json)');
let projectId = null;
if (!existsSync(WEB_CONFIG)) {
  fail('web/firebase-config.json 이 없어요. 안내 4단계에서 복사한 설정을 이 이름으로 저장해 주세요.');
} else {
  const raw = readFileSync(WEB_CONFIG, 'utf8');
  const cfg = parseLenient(raw);
  if (!cfg || typeof cfg !== 'object') {
    fail('web/firebase-config.json 을 읽지 못했어요. 콘솔의 firebaseConfig 중괄호 { … } 부분을 그대로 붙여 넣어 주세요.');
  } else {
    const missing = ['apiKey', 'authDomain', 'projectId', 'appId'].filter((k) => !cfg[k]);
    if (missing.length) fail(`web/firebase-config.json 에 ${missing.join(', ')} 가 없어요.`);
    else if (/내-프로젝트|콘솔|000000000000/.test(JSON.stringify(cfg))) fail('web/firebase-config.json 이 아직 예시 그대로예요.');
    else {
      projectId = cfg.projectId;
      const clean = `${JSON.stringify(cfg, null, 2)}\n`;
      if (clean !== raw) {
        if (mode === 'check') warn('JSON 모양이 아니에요. 확인만 하는 중이라 고치지 않았어요(배포할 때 고쳐 저장).');
        else {
          writeFileSync(WEB_CONFIG, clean);
          ok('콘솔에서 복사한 모양을 JSON 으로 바꿔 저장했어요.');
        }
      }
      ok(`프로젝트: ${projectId}`);
    }
  }
}

// ------------------------------------------------------------------ 2. 앱 설정
step('2. 앱 설정 (app/google-services.json)');
if (!existsSync(ANDROID_CONFIG)) {
  warn('app/google-services.json 이 아직 없어요. 배포에는 필요 없지만, 앱을 빌드하기 전에 넣어야 해요(안내 5단계).');
} else {
  let gs = null;
  try {
    gs = JSON.parse(readFileSync(ANDROID_CONFIG, 'utf8'));
  } catch {
    fail('app/google-services.json 을 읽지 못했어요. 콘솔에서 내려받은 파일을 고치지 말고 그대로 넣어 주세요.');
  }
  if (gs) {
    const gsProject = gs.project_info?.project_id;
    if (projectId && gsProject !== projectId) {
      fail(`두 파일의 프로젝트가 달라요: 웹은 ${projectId}, 앱은 ${gsProject}. 같은 프로젝트에서 받아 주세요.`);
    } else ok(`프로젝트: ${gsProject}`);
    const client = (gs.client ?? []).find((c) => c.client_info?.android_client_info?.package_name === PACKAGE);
    if (!client) {
      fail(`패키지 이름이 ${PACKAGE} 인 Android 앱이 없어요. 콘솔에서 이 이름으로 앱을 등록해 주세요.`);
    } else {
      ok(`패키지: ${PACKAGE}`);
      const oauth = client.oauth_client ?? [];
      const web = oauth.some((o) => o.client_type === 3);
      const sha = oauth.some((o) => o.client_type === 1 && o.android_info?.certificate_hash);
      if (web) ok('Google 로그인: 켜져 있음');
      else fail('Google 로그인 정보가 없어요. Authentication 에서 Google 을 켠 뒤 google-services.json 을 다시 받아 넣어 주세요.');
      if (sha) ok('SHA-1: 등록됨');
      else fail('SHA-1 이 없어요. 프로젝트 설정 → Android 앱 → 디지털 지문 추가 후 google-services.json 을 다시 받아 넣어 주세요.');
    }
  }
}

if (problems.length) stop(`위 ✗ ${problems.length}개를 고친 뒤 다시 돌려 주세요.`);
if (!projectId) stop('프로젝트 ID 를 알 수 없어요.');
if (mode === 'check') {
  console.log('\n설정 파일은 다 괜찮아요. 배포하려면: node scripts/deploy.mjs');
  process.exit(0);
}

// ------------------------------------------------------------------ 3. .firebaserc
step('3. 배포할 프로젝트 적기 (.firebaserc)');
writeFileSync(join(ROOT, '.firebaserc'), `${JSON.stringify({ projects: { default: projectId } }, null, 2)}\n`);
ok(projectId);

// ------------------------------------------------------------------ 4. 빌드
step('4. 패키지 깔기 · 봇 웹 빌드');
const npm = WIN ? 'npm.cmd' : 'npm';
for (const dir of ['firebase', 'web']) {
  if (!existsSync(join(ROOT, dir, 'node_modules'))) {
    console.log(`  ${dir}: npm ci`);
    if (run(npm, ['ci'], { cwd: join(ROOT, dir) }).status !== 0) stop(`${dir} 패키지를 깔지 못했어요. Node.js 20 이상인지 확인해 주세요.`);
  }
}
if (run(npm, ['run', 'build'], { cwd: join(ROOT, 'web') }).status !== 0) {
  stop('봇 웹 빌드에 실패했어요. JDK 17 이상이 깔려 있는지(java -version) 확인해 주세요.');
}
ok('web/dist');
if (mode === 'build') {
  console.log('\n빌드까지 했어요. 배포하려면: node scripts/deploy.mjs');
  process.exit(0);
}

// ------------------------------------------------------------------ 5. 배포
step('5. Firebase 에 올리기');
const firebase = join(ROOT, 'firebase/node_modules/.bin', WIN ? 'firebase.cmd' : 'firebase');
// GitHub Actions 처럼 브라우저가 없는 곳에서는 서비스 계정 키 파일로 배포한다(firebase CLI 가 이 변수를 읽는다).
const serviceAccountKey = process.env.GOOGLE_APPLICATION_CREDENTIALS;

function ensureLoggedIn() {
  const who = run(firebase, ['login:list', '--json'], { capture: true });
  let loggedIn = false;
  try {
    loggedIn = (JSON.parse(who.out.slice(who.out.indexOf('{'))).result ?? []).length > 0;
  } catch {
    loggedIn = false;
  }
  if (loggedIn) return;
  if (process.env.CI) stop('CI 에서는 브라우저로 로그인할 수 없어요. GOOGLE_APPLICATION_CREDENTIALS 에 서비스 계정 키 파일 경로를 넣어 주세요.');
  console.log('  Firebase 에 로그인해요. 브라우저가 열리면 이 프로젝트를 만든 구글 계정으로 들어가 주세요.');
  if (run(firebase, ['login']).status !== 0) stop('로그인하지 못했어요. 다시 돌려 주세요.');
}

if (serviceAccountKey) {
  if (!existsSync(serviceAccountKey)) stop('GOOGLE_APPLICATION_CREDENTIALS 가 가리키는 서비스 계정 키 파일이 없어요.');
  ok('서비스 계정 키로 배포해요 (GOOGLE_APPLICATION_CREDENTIALS)');
} else {
  ensureLoggedIn();
}
const deploy = run(firebase, ['deploy', '--only', 'firestore:rules,firestore:indexes,hosting', '--project', projectId, '--non-interactive']);
if (deploy.status !== 0) {
  stop(
    [
      '배포에 실패했어요. 자주 있는 원인:',
      '  - Firestore 데이터베이스를 아직 안 만들었다 (안내 3단계)',
      serviceAccountKey
        ? '  - 서비스 계정에 배포 역할이 모자란다 → 위 오류에 나온 권한을 README 의 "GitHub Actions" 역할 표와 비교하기'
        : '  - 다른 구글 계정으로 로그인돼 있다 → firebase/node_modules/.bin/firebase login:use 로 바꾸기',
    ].join('\n'),
  );
}

console.log(`
다 됐어요.
  봇 웹:      https://${projectId}.web.app
  피클 연결:  https://${projectId}.web.app/connect  (앱의 설정 → 기기 연결에서 코드를 만들어 넣기)
다음: Android Studio 에서 앱을 실행하고 구글 계정으로 들어가요(처음 들어온 계정이 주인).`);
