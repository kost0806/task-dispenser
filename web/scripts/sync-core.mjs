// core(Kotlin Multiplatform)의 JS 빌드를 만들고 web/src/td-core 로 복사한다.
// 앱과 봇 웹이 같은 규칙(점수·뽑기·한 줄 분류·시각 표시)을 쓰게 하려는 것.
import { spawnSync } from 'node:child_process';
import { cpSync, existsSync, rmSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const web = join(dirname(fileURLToPath(import.meta.url)), '..');
const root = join(web, '..');
// 절대 경로로 부른다: NoDefaultCurrentDirectoryInExePath 가 켜진 Windows 셸은 현재 폴더의 gradlew.bat 을 찾지 않는다.
const gradlew = process.platform === 'win32' ? `"${join(root, 'gradlew.bat')}"` : join(root, 'gradlew');
const r = spawnSync(gradlew, ['-q', ':core:jsBrowserProductionLibraryDistribution'], { cwd: root, stdio: 'inherit', shell: process.platform === 'win32' });
if (r.status !== 0) {
  console.error('core JS 빌드에 실패했어요. 위 Gradle 오류를 확인해 주세요(JDK 17 이상 필요).');
  process.exit(r.status ?? 1);
}
const from = join(root, 'core/build/dist/js/productionLibrary');
const to = join(web, 'src/td-core');
if (!existsSync(join(from, 'td-core.mjs'))) {
  console.error(`core JS 결과가 없어요: ${from}`);
  process.exit(1);
}
rmSync(to, { recursive: true, force: true });
cpSync(from, to, { recursive: true, filter: (p) => !p.endsWith('.map') });
console.log('core JS → web/src/td-core');
