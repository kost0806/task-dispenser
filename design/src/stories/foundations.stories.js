import tokens from '../../tokens/tokens.json';
import { esc, icon, ICON_NAMES, levelClass } from '../components/index.js';

export default {
  title: '공통/파운데이션',
  parameters: { layout: 'padded', controls: { disable: true } },
};

const GROUP_NAMES = { surface: '바탕·선', ink: '글자(잉크)', state: '상태', heat: '열기(우선순위)' };

export const Colors = {
  name: '색',
  render: () => {
    const groups = {};
    tokens.color.tokens.forEach((t) => (groups[t.group] ??= []).push(t));
    return `<div class="sb-stack">
      <p class="sb-note">${esc(tokens.meta.concept)} 위 툴바의 '테마'로 라이트·다크를 바꿔 보세요.</p>
      ${Object.entries(groups)
        .map(
          ([g, list]) => `<section><h2 class="sb-group-title">${GROUP_NAMES[g] ?? g}</h2><div class="sb-swatches">${list
            .map(
              (t) => `<div class="sb-swatch"><div class="sb-swatch__chip" style="background: var(--td-${t.name})"></div><div class="sb-swatch__body"><span class="sb-swatch__name">--td-${esc(t.name)}</span><span class="sb-swatch__hex">라이트 ${esc(t.value.light)} · 다크 ${esc(t.value.dark)}</span><span class="sb-swatch__usage">${esc(t.usage)}</span></div></div>`,
            )
            .join('')}</div></section>`,
        )
        .join('')}
    </div>`;
  },
};

export const HeatScale = {
  name: '열기 (시안 A 우선순위 색)',
  render: () => `<div class="sb-stack">
    <p class="sb-note">화면에서 채도가 있는 색은 이것뿐이다. 숫자가 클수록 뜨겁고 중요하다. 색만으로 구분하지 않도록 언제나 막대 개수와 라벨을 함께 쓴다. 채움색(heat-N)은 막대·슬라이더에만, 글자에는 heat-N-ink를 쓴다.</p>
    <div class="sb-heat">${tokens.priority.levels
      .map(
        (l) => `<div class="sb-heat__cell ${levelClass(l.level)}"><div class="sb-heat__fill">${l.level}</div><div class="sb-heat__ink">${esc(l.label)}</div><div class="sb-heat__pts">점수 +${l.points}</div></div>`,
      )
      .join('')}</div>
  </div>`,
};

export const Typography = {
  name: '글자',
  render: () => {
    const styles = tokens.type.groups.flatMap((g) => g.styles);
    const sample = {
      display: '분기 보고서 제출',
      title: '지금 할 일',
      heading: '그 다음',
      body: '오래 안 할수록 지금 할 일에 점점 자주 나와요.',
      label: '완료',
      caption: '마감 오늘 18:00 · 60분 예상',
      overline: '발행 14:32 · 대기 4',
      numeral: '184',
    };
    return `<div class="sb-stack">
      <p class="sb-note">서체는 Pretendard 하나(OFL). 한글과 숫자가 고르고, 굵기 축이 있어서 번호표의 굵은 제목부터 작은 인쇄 라벨까지 한 서체로 된다. 점수처럼 세로로 맞는 숫자는 tabular-nums.</p>
      <div class="sb-type">${styles
        .map(
          (s) => `<div class="sb-type__spec">${s.name}<br>${s.fontSize}/${s.lineHeight} · ${s.fontWeight}</div><div class="td-text-${s.name}">${esc(sample[s.name])}</div>`,
        )
        .join('')}</div>
    </div>`;
  },
};

export const SpacingRadius = {
  name: '간격·모서리·높이',
  render: () => `<div class="sb-stack">
    <section><h2 class="sb-group-title">간격 (4px 단위)</h2><div class="sb-scale">${tokens.spacing.tokens
      .map((t) => `<div class="sb-scale__row"><code>--td-${t.name}</code><span>${t.value}</span><div><div class="sb-scale__bar" style="width:${t.value}"></div><span class="sb-note">${esc(t.usage)}</span></div></div>`)
      .join('')}</div></section>
    <section><h2 class="sb-group-title">모서리</h2><div class="sb-row">${tokens.radius.tokens
      .map((t) => `<div style="display:grid; gap:6px; justify-items:center"><div class="sb-radius" style="border-radius:${t.value}"></div><code class="sb-note">${t.name} ${t.value}</code></div>`)
      .join('')}</div></section>
    <section><h2 class="sb-group-title">높이</h2><div class="sb-scale">${tokens.size.tokens
      .map((t) => `<div class="sb-scale__row"><code>--td-${t.name}</code><span>${t.value}</span><span class="sb-note">${esc(t.usage)}</span></div>`)
      .join('')}</div></section>
    <section><h2 class="sb-group-title">움직임</h2><div class="sb-scale">${tokens.motion.tokens
      .map((t) => `<div class="sb-scale__row"><code>--td-${t.name}</code><span>${esc(t.value.split('(')[0])}</span><span class="sb-note">${esc(t.usage)}</span></div>`)
      .join('')}</div></section>
  </div>`,
};

export const Icons = {
  name: '아이콘',
  render: () => `<div class="sb-stack">
    <p class="sb-note">24px 격자, 선 굵기 2, 둥근 끝. 글자 옆에서는 1.25em. 아이콘만 있는 버튼에는 aria-label을 꼭 단다.</p>
    <div class="sb-icons">${ICON_NAMES.map((n) => `<div class="sb-icons__cell">${icon(n)}<span>${n}</span></div>`).join('')}</div>
  </div>`,
};
