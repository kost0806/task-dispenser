// tokens/tokens.json (단일 원천) → 플랫폼별 결과물
//   src/styles/tokens.css            웹(Storybook, 서버 웹 화면)용 CSS 변수
//   dist/compose/DesignTokens.kt     안드로이드 Compose 용 Kotlin 상수
//   app/src/main/res/values(-night)/td_tokens.xml   안드로이드 색·반경 리소스 (홈 화면 위젯 모양, 창 배경)
// 실행: npm run tokens
import { existsSync, readFileSync, writeFileSync, mkdirSync } from 'node:fs';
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
${prioAliases()}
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

${highContrastCss()}

/* 글자 스타일 */
${textClasses}
`;
}

/**
 * 고대비 버전 (DESIGN.md 원칙 3·7): color.highContrast.map 의 "이 토큰 → 저 토큰 값" 을 테마별 실제 값으로 푼다.
 * 다른 변수를 참조하지 않고 값을 바로 쓰므로 바꿈이 연쇄되지 않는다.
 */
function highContrastCss() {
  const hc = tokens.color.highContrast;
  if (!hc) return '';
  const byName = Object.fromEntries(tokens.color.tokens.map((t) => [t.name, t]));
  const vars = (theme, indent = '  ') =>
    Object.entries(hc.map)
      .map(([target, source]) => `${indent}--${P}-${target}: ${themed(byName[source].value, theme)};`)
      .join('\n');
  return `/* 고대비: data-contrast="more" 또는 OS 의 대비 높이기. 흐린 글자·선을 한 단계 진하게 */
:root[data-contrast="more"] {
${vars('light')}
}
:root[data-contrast="more"][data-theme="dark"] {
${vars('dark')}
}
@media (prefers-color-scheme: dark) {
  :root[data-contrast="more"]:not([data-theme="light"]) {
${vars('dark', '    ')}
  }
}
@media (prefers-contrast: more) {
  :root:not([data-contrast="normal"]) {
${vars('light', '    ')}
  }
  :root:not([data-contrast="normal"])[data-theme="dark"] {
${vars('dark', '    ')}
  }
}
@media (prefers-contrast: more) and (prefers-color-scheme: dark) {
  :root:not([data-contrast="normal"]):not([data-theme="light"]) {
${vars('dark', '    ')}
  }
}`;
}

// ------------------------------------------------------------------ Compose (Kotlin)
/** 고대비 팔레트: light/dark 를 copy() 해서 map 대로 바꾼다. */
/** 캡슐(중요도) 색 별칭: --td-prio-N → 고른 팔레트(priority.palette). 화면은 별칭만 쓴다. */
function prioAliases() {
  const pal = tokens.priority.palette ?? 'heat';
  return [1, 2, 3, 4, 5]
    .map((n) => `  --${P}-prio-${n}: var(--${P}-${pal}-${n});\n  --${P}-prio-${n}-ink: var(--${P}-${pal}-${n}-ink);\n  --${P}-on-prio-${n}: var(--${P}-on-${pal}-${n});`)
    .join('\n');
}

function hcKotlin() {
  const hc = tokens.color.highContrast;
  if (!hc) return '';
  const camelName = (n) => n.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());
  const args = (base) => Object.entries(hc.map).map(([target, source]) => `${camelName(target)} = ${base}.${camelName(source)}`).join(', ');
  return `
    /** 고대비 (설정 > 접근성 > 대비 높이기). 흐린 글자·선을 한 단계 진하게. */
    val lightHighContrast = light.copy(${args('light')})
    val darkHighContrast = dark.copy(${args('dark')})`;
}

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
    /** 우선순위 1~5 의 캡슐 색. 지금 팔레트: ${tokens.priority.palette ?? 'heat'} (tokens.json 의 priority.palette). */
    fun prio(level: Int): Color = when (level.coerceIn(1, 5)) {
        ${[1, 2, 3, 4, 5].map((n) => `${n === 5 ? 'else' : n} -> ${tokens.priority.palette ?? 'heat'}${n}`).join('; ')}
    }

    /** 우선순위 1~5 를 글자·별로 쓸 때의 색. */
    fun prioInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        ${[1, 2, 3, 4, 5].map((n) => `${n === 5 ? 'else' : n} -> ${tokens.priority.palette ?? 'heat'}${n}Ink`).join('; ')}
    }

    /** 캡슐 색 채움 위 글자색. */
    fun onPrio(level: Int): Color = when (level.coerceIn(1, 5)) {
        ${[1, 2, 3, 4, 5].map((n) => `${n === 5 ? 'else' : n} -> on${(tokens.priority.palette ?? 'heat').replace(/^./, (c) => c.toUpperCase())}${n}`).join('; ')}
    }
}

object TdColors {
    val light = TdPalette(
${palette('light')}
    )

    val dark = TdPalette(
${palette('dark')}
    )
${hcKotlin()}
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


/** 뽑기 규칙. tokens.json 의 gacha 와 같다. */
object TdGacha {
    const val MIN_BAND = ${tokens.gacha.minBand}.0
    const val BAND_RATIO = ${tokens.gacha.bandRatio}
    const val MAX_POOL = ${tokens.gacha.maxPool}
    /** 다시 뽑기: 하루 몇 번 (서울 자정에 다시 채움) */
    const val REROLLS_PER_DAY = ${tokens.gacha.rerollsPerDay}
}
`;
}

// ------------------------------------------------------------------ 안드로이드 리소스 (홈 화면 위젯·창 배경)
// RemoteViews(위젯)는 Compose 색을 못 쓰는 곳(모양 drawable)이 있어 색·반경을 리소스로도 낸다.
// values/ 는 라이트, values-night/ 는 다크. 고대비는 td_hc_<이름> (highContrast.map 을 테마별 값으로 푼 것).
const snake = (s) => s.replace(/-/g, '_');
function buildAndroidRes(theme) {
  const colors = tokens.color.tokens.map((t) => `    <color name="${P}_${snake(t.name)}">${themed(t.value, theme).toUpperCase()}</color>`);
  const byName = Object.fromEntries(tokens.color.tokens.map((t) => [t.name, t]));
  const hc = Object.entries(tokens.color.highContrast?.map ?? {}).map(
    ([target, source]) => `    <color name="${P}_hc_${snake(target)}">${themed(byName[source].value, theme).toUpperCase()}</color>`,
  );
  const dimens = theme === 'light' ? tokens.radius.tokens.map((t) => `    <dimen name="${P}_${snake(t.name)}">${parseFloat(t.value)}dp</dimen>`) : [];
  return `<?xml version="1.0" encoding="utf-8"?>
<!-- ${HEADER} (${theme === 'light' ? '라이트' : '다크'}) -->
<resources>
${[...colors, ...hc, ...dimens].join('\n')}
</resources>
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
const kotlin = buildKotlin();
writeFileSync(join(root, 'dist/compose/DesignTokens.kt'), kotlin);
// 앱에도 바로 넣는다 (앱 모듈이 있을 때)
const appTheme = join(root, '../app/src/main/kotlin/io/github/kost0806/taskdispenser/app/ui/theme');
const toApp = existsSync(appTheme);
if (toApp) writeFileSync(join(appTheme, 'DesignTokens.kt'), kotlin);
const appRes = join(root, '../app/src/main/res');
const toRes = existsSync(appRes);
if (toRes) {
  for (const [dir, theme] of [['values', 'light'], ['values-night', 'dark']]) {
    mkdirSync(join(appRes, dir), { recursive: true });
    writeFileSync(join(appRes, dir, `${P}_tokens.xml`), buildAndroidRes(theme));
  }
}
console.log(`토큰 ${names.size}개, 대비 검사 ${(tokens.contrast?.pairs ?? []).length * 2}건 통과 → src/styles/tokens.css, dist/compose/DesignTokens.kt${toApp ? ', 앱 ui/theme' : ''}${toRes ? ', 앱 res/values(-night)' : ''}`);
