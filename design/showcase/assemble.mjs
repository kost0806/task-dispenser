// showcase-dist/build 의 app.js·app.css 와 Pretendard 서체(KS X 1001 부분 글꼴 5종)를 HTML 한 장으로 합친다.
// 결과: showcase-dist/storybook.html  (아티팩트로 그대로 올릴 수 있는 형태: doctype/html/head/body 없이 내용만)
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const js = readFileSync(here('../showcase-dist/build/app.js'), 'utf8');
const css = readFileSync(here('../showcase-dist/build/app.css'), 'utf8');

const WEIGHTS = { Regular: 400, Medium: 500, SemiBold: 600, Bold: 700, ExtraBold: 800 };
const fontFaces = Object.entries(WEIGHTS)
  .map(([name, weight]) => {
    const file = here(`../node_modules/pretendard/dist/web/static/woff2-subset/Pretendard-${name}.subset.woff2`);
    const b64 = readFileSync(file).toString('base64');
    return `@font-face{font-family:Pretendard;font-style:normal;font-weight:${weight};font-display:swap;src:url(data:font/woff2;base64,${b64}) format("woff2")}`;
  })
  .join('\n');

const html = `<title>지금 뭐해? 스토리북</title>
<meta name="claude:viewport-fit-sides" content="cover">
<!-- design/showcase 에서 생성됨 (npm run showcase). 직접 고치지 말고 스토리·컴포넌트를 고친 뒤 다시 만드세요. -->
<style>
${css}
</style>
<div id="app"><p style="padding: 24px 16px">스토리북을 불러오는 중이에요.</p></div>
<script>
${js.replace(/<\/script/gi, '<\\/script')}
</script>
<style>
/* 서체: Pretendard (OFL-1.1), KS X 1001 부분 글꼴 */
${fontFaces}
</style>
`;

writeFileSync(here('../showcase-dist/storybook.html'), html);
console.log(`storybook.html ${(Buffer.byteLength(html) / 1024 / 1024).toFixed(2)} MB`);
