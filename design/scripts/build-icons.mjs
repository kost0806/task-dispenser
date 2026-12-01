// 디자인 아이콘(src/components/core.js 의 PATHS) → Compose ImageVector (dist/compose/TdIcons.kt).
// 앱과 디자인이 같은 아이콘을 쓰게 한다. 24×24, 선 굵기 2, 둥근 끝.
import { existsSync, readFileSync, writeFileSync } from 'node:fs';

const src = readFileSync(new URL('../src/components/core.js', import.meta.url), 'utf8');
const body = src.match(/const PATHS = \{([\s\S]*?)\n\};/)[1];
const icons = [...body.matchAll(/^\s+(\w+):\s*'([^']*)',?$/gm)].map(([, name, svg]) => [name, svg]);

const attrs = (el) => Object.fromEntries([...el.matchAll(/([\w-]+)="([^"]*)"/g)].map((m) => [m[1], m[2]]));
function toPath(el) {
  const tag = el.match(/^<(\w+)/)[1];
  const a = attrs(el);
  if (tag === 'path') return a.d;
  if (tag === 'circle') {
    const [cx, cy, r] = [a.cx, a.cy, a.r].map(Number);
    return `M${cx - r} ${cy}a${r} ${r} 0 1 0 ${2 * r} 0a${r} ${r} 0 1 0 ${-2 * r} 0`;
  }
  if (tag === 'rect') {
    const [x, y, w, h] = [a.x, a.y, a.width, a.height].map(Number);
    const rx = Number(a.rx ?? 0);
    if (!rx) return `M${x} ${y}h${w}v${h}h${-w}z`;
    return `M${x + rx} ${y}h${w - 2 * rx}a${rx} ${rx} 0 0 1 ${rx} ${rx}v${h - 2 * rx}a${rx} ${rx} 0 0 1 ${-rx} ${rx}h${-(w - 2 * rx)}a${rx} ${rx} 0 0 1 ${-rx} ${-rx}v${-(h - 2 * rx)}a${rx} ${rx} 0 0 1 ${rx} ${-rx}z`;
  }
  throw new Error(`모르는 SVG 요소: ${tag}`);
}
const camel = (n) => n.charAt(0).toUpperCase() + n.slice(1);

const out = `// 지금 뭐해? 아이콘 — design/src/components/core.js 에서 생성됨 (npm run icons). 직접 고치지 마세요.
package io.github.kost0806.taskdispenser.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** 선 아이콘(24×24, 굵기 2). 색은 Icon(tint = …) 로 입힌다. */
object TdIcons {
${icons.map(([name, svg]) => {
  const paths = [...svg.matchAll(/<\w+[^>]*\/>/g)].map((m) => toPath(m[0]));
  return `    val ${camel(name)}: ImageVector by lazy { icon("${name}", ${paths.map((p) => `"${p}"`).join(', ')}) }`;
}).join('\n')}

    private fun icon(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        for (d in paths) {
            b.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
`;
writeFileSync(new URL('../dist/compose/TdIcons.kt', import.meta.url), out);
// 앱에도 바로 넣는다 (앱 모듈이 있을 때)
const appTheme = new URL('../../app/src/main/kotlin/io/github/kost0806/taskdispenser/app/ui/theme/', import.meta.url);
const toApp = existsSync(appTheme);
if (toApp) writeFileSync(new URL('TdIcons.kt', appTheme), out);
console.log(`아이콘 ${icons.length}개 → dist/compose/TdIcons.kt${toApp ? ', 앱 ui/theme' : ''}`);
