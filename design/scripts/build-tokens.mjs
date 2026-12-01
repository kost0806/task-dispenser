// tokens/tokens.json (단일 원천) → 플랫폼별 결과물
//   src/styles/tokens.css            웹(Storybook, 서버 웹 화면)용 CSS 변수
//   dist/compose/DesignTokens.kt     안드로이드 Compose 용 Kotlin 상수
// 실행: npm run tokens
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const tokens = JSON.parse(readFileSync(join(root, 'tokens/tokens.json'), 'utf8'));
const P = tokens.meta.prefix; // "td"
const HEADER = '지금 뭐해? 디자인 토큰 — tokens/tokens.json 에서 생성됨. 직접 고치지 말고 npm run tokens 로 다시 만드세요.';

const themed = (v, theme) => (typeof v === 'string' ? v : v[theme] ?? v.light);
const camel = (s) => s.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());

// ------------------------------------------------------------------ CSS
function buildCss() {
  const colorVars = (theme) =>
    tokens.color.tokens.map((t) => `  --${P}-${t.name}: ${themed(t.value, theme)};`).join('\n');
  const shadowVars = (theme) =>
    tokens.shadow.tokens.map((t) => `  --${P}-${t.name}: ${themed(t.value, theme)};`).join('\n');
  const plain = (family) => tokens[family].tokens.map((t) => `  --${P}-${t.name}: ${t.value};`).join('\n');
  const fonts = Object.entries(tokens.type.families).map(([k, v]) => `  --${P}-font-${k}: ${v};`).join('\n');
  const textStyles = tokens.type.groups.flatMap((g) => g.styles);
  const textVars = textStyles
    .map((s) => `  --${P}-text-${s.name}: ${s.fontWeight} ${s.fontSize}/${s.lineHeight} var(--${P}-font-${tokens.type.groups[0].family});\n  --${P}-text-${s.name}-tracking: ${s.letterSpacing};`)
    .join('\n');
  const textClasses = textStyles
    .map((s) => `.${P}-text-${s.name} { font: var(--${P}-text-${s.name}); letter-spacing: var(--${P}-text-${s.name}-tracking);${s.name === 'numeral' ? ' font-variant-numeric: tabular-nums;' : ''} }`)
    .join('\n');

  return `/* ${HEADER} */

/* 라이트(기본) */
:root {
${colorVars('light')}
${shadowVars('light')}
${fonts}
${textVars}
${plain('spacing')}
${plain('radius')}
${plain('size')}
${plain('motion')}
  color-scheme: light;
}

/* 다크: OS 설정을 따르되, 명시적으로 라이트를 고른 경우는 제외 */
@media (prefers-color-scheme: dark) {
  :root:not([data-theme="light"]) {
${colorVars('dark').replace(/^/gm, '  ')}
${shadowVars('dark').replace(/^/gm, '  ')}
    color-scheme: dark;
  }
}

/* 다크를 명시적으로 고른 경우 */
:root[data-theme="dark"] {
${colorVars('dark')}
${shadowVars('dark')}
  color-scheme: dark;
}

/* 글자 스타일 */
${textClasses}
`;
}

// ------------------------------------------------------------------ Compose (Kotlin)
function hexToArgb(hex) {
  const h = hex.replace('#', '');
  const full = h.length === 3 ? h.split('').map((c) => c + c).join('') : h;
  return `0xFF${full.toUpperCase()}`;
}

function buildKotlin() {
  const colors = tokens.color.tokens;
  const props = colors.map((t) => `    val ${camel(t.name)}: Color,`).join('\n');
  const palette = (theme) =>
    colors.map((t) => `        ${camel(t.name)} = Color(${hexToArgb(themed(t.value, theme))}),`).join('\n');
  const dp = (family) =>
    tokens[family].tokens.map((t) => `    val ${camel(t.name.replace(`${family === 'spacing' ? 'space' : family}-`, family === 'spacing' ? 's' : ''))} = ${parseFloat(t.value)}.dp`).join('\n');
  const styles = tokens.type.groups.flatMap((g) => g.styles)
    .map((s) => {
      const tracking = parseFloat(s.letterSpacing) || 0;
      return `    val ${camel(s.name)} = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(${s.fontWeight}),
        fontSize = ${parseFloat(s.fontSize)}.sp,
        lineHeight = ${parseFloat(s.lineHeight)}.sp,
        letterSpacing = ${tracking}.em,${s.name === 'numeral' ? '\n        fontFeatureSettings = "tnum",' : ''}
    )`;
    })
    .join('\n');
  const levels = tokens.priority.levels;

  return `// ${HEADER}
// 앱으로 옮길 때 이 파일을 app/src/main/kotlin/.../app/ui/theme/ 에 복사한다.
package io.github.kost0806.taskdispenser.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 테마별 색. 이름은 CSS 변수 --${P}-<name> 과 1:1 대응. */
data class TdPalette(
${props}
) {
    /** 우선순위 1~5 의 채움색. */
    fun heat(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> heat1; 2 -> heat2; 3 -> heat3; 4 -> heat4; else -> heat5
    }

    /** 우선순위 1~5 를 글자로 쓸 때의 색. */
    fun heatInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> heat1Ink; 2 -> heat2Ink; 3 -> heat3Ink; 4 -> heat4Ink; else -> heat5Ink
    }

    /** heat 채움 위 글자색. */
    fun onHeat(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> onHeat1; 2 -> onHeat2; 3 -> onHeat3; 4 -> onHeat4; else -> onHeat5
    }

    /** 가챠 시안: 우선순위 1~5 캡슐 채움색. */
    fun cap(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> cap1; 2 -> cap2; 3 -> cap3; 4 -> cap4; else -> cap5
    }

    /** 가챠 시안: 캡슐 색을 글자·별로 쓸 때. */
    fun capInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> cap1Ink; 2 -> cap2Ink; 3 -> cap3Ink; 4 -> cap4Ink; else -> cap5Ink
    }
}

object TdColors {
    val light = TdPalette(
${palette('light')}
    )

    val dark = TdPalette(
${palette('dark')}
    )
}

object TdSpacing {
${dp('spacing')}
}

object TdRadius {
${dp('radius')}
}

object TdSize {
${tokens.size.tokens.map((t) => `    val ${camel(t.name)} = ${parseFloat(t.value)}.dp`).join('\n')}
}

/** 글자 스타일. family 는 Pretendard 폰트 리소스를 넣은 뒤 교체한다. */
class TdTypography(family: FontFamily = FontFamily.Default) {
${styles}
}

/** 우선순위 라벨 (슬라이더 눈금 순서대로). */
val TdPriorityLabels = listOf(${levels.map((l) => `"${l.label}"`).join(', ')})

/** 가챠 시안의 등급 이름 (우선순위 1~5). */
val TdRarityLabels = listOf(${levels.map((l) => `"${l.rarity}"`).join(', ')})

/** 가챠 뽑기 규칙. tokens.json 의 gacha 와 같다. */
object TdGacha {
    const val MIN_BAND = ${tokens.gacha.minBand}.0
    const val BAND_RATIO = ${tokens.gacha.bandRatio}
    const val MAX_POOL = ${tokens.gacha.maxPool}
    const val REROLLS = ${tokens.gacha.rerolls}
}
`;
}

// ------------------------------------------------------------------ 검증: 이름 중복, 색 형식
const names = new Set();
for (const fam of ['color', 'spacing', 'radius', 'size', 'shadow', 'motion']) {
  for (const t of tokens[fam].tokens) {
    if (!/^[A-Za-z0-9][A-Za-z0-9_.-]{0,63}$/.test(t.name)) throw new Error(`잘못된 토큰 이름: ${t.name}`);
    if (names.has(t.name)) throw new Error(`토큰 이름 중복: ${t.name}`);
    names.add(t.name);
    if (!t.usage) throw new Error(`usage 없음: ${t.name}`);
  }
}
for (const t of tokens.color.tokens) {
  for (const theme of tokens.color.themes.map((x) => x.id)) {
    if (!/^#[0-9A-Fa-f]{6}$/.test(themed(t.value, theme))) throw new Error(`색 형식 오류: ${t.name} ${theme}`);
  }
}

// ------------------------------------------------------------------ 검증: 글자 대비 (WCAG)
const lum = (hex) => {
  const c = hex.replace('#', '').match(/../g).map((x) => parseInt(x, 16) / 255).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
  return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
};
const ratio = (a, b) => { const [x, y] = [lum(a), lum(b)].sort((m, n) => n - m); return (x + 0.05) / (y + 0.05); };
const byName = Object.fromEntries(tokens.color.tokens.map((t) => [t.name, t.value]));
const failures = [];
for (const [fg, bg, min] of tokens.contrast?.pairs ?? []) {
  for (const theme of tokens.color.themes.map((x) => x.id)) {
    const r = ratio(themed(byName[fg], theme), themed(byName[bg], theme));
    if (r < min) failures.push(`${theme}: ${fg} on ${bg} = ${r.toFixed(2)} (최소 ${min})`);
  }
}
if (failures.length) throw new Error(`대비 부족\n${failures.join('\n')}`);

mkdirSync(join(root, 'src/styles'), { recursive: true });
mkdirSync(join(root, 'dist/compose'), { recursive: true });
writeFileSync(join(root, 'src/styles/tokens.css'), buildCss());
writeFileSync(join(root, 'dist/compose/DesignTokens.kt'), buildKotlin());
console.log(`토큰 ${names.size}개, 대비 검사 ${(tokens.contrast?.pairs ?? []).length * 2}건 통과 → src/styles/tokens.css, dist/compose/DesignTokens.kt`);
