import { NowScreen, ExpressiveBefore, GlassBefore, BrutalBefore, SoftBefore, mount } from '../components/index.js';

export default {
  title: '시안/뽑기 전',
  parameters: {
    layout: 'centered',
    controls: { disable: true },
    docs: {
      description: {
        component:
          '"앱 · 뽑기 전" 화면을 요즘 디자인 언어 넷으로 다시 그려 본 시안. 내용은 같고 겉모습만 다르다. 캡슐 색은 모두 온도색. 마음에 드는 시안이나 섞고 싶은 부분을 골라 주면 그 언어로 나머지 화면과 토큰을 바꾼다. 시안마다 DESIGN.md(디자인 대원칙)에 비춰 본 점을 적어 뒀다.',
      },
    },
  },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);
const note = (text) => ({ docs: { description: { story: text } } });

export const Current = {
  name: '지금 디자인 (기준)',
  parameters: note('흰 바탕 한 면, 가는 선, 잉크색 버튼. 색은 캡슐에만. DESIGN.md 기준: 색 원칙(3)과는 맞지만, 뽑기 버튼과 캡슐 넣기 버튼이 둘 다 색을 채웠고(원칙 2), 탭 막대가 떠 있지 않다(원칙 1).'),
  render: () => frame(NowScreen({ state: 'before' })),
};
export const Expressive = {
  name: 'A · 익스프레시브 (Material 3 Expressive)',
  parameters: note('구글이 2025년에 낸 안드로이드 디자인 언어. 물결치는 큰 도형, 크고 굵은 글씨, 눌렀을 때 모양이 바뀌는 버튼, 떠 있는 탭 막대. 안드로이드 기본 부품(Compose)과 가장 잘 맞는다. 배경이 따뜻한 톤이라 "색은 캡슐에만" 원칙을 조금 넘는다. DESIGN.md 기준: 떠 있는 탭 막대(원칙 1)와 크고 엄지 가까운 주 버튼(원칙 2)이 가장 잘 맞는다. 다만 넣기 버튼도 색을 채워 강조가 둘이고, 탭·넣기 버튼이 아이콘만이라(원칙 7) 고쳐야 한다.'),
  render: () => frame(ExpressiveBefore()),
};
export const Glass = {
  name: 'B · 유리 (Liquid Glass 계열)',
  parameters: note('2025년 애플 Liquid Glass로 다시 뜬 유리 질감. 뒤가 비치는 메뉴·버튼, 유리 구슬 기계, 뒤에 번지는 온도색 빛. 예쁘지만 배경에 따라 글자 대비가 흔들리고, 흐림 효과가 저가폰에서 무겁다. DESIGN.md 기준: 탭 막대의 유리는 맞지만, 기계(콘텐츠)와 뽑기 버튼에까지 유리를 써서 "유리는 내비게이션·오버레이에만"(원칙 1)과 어긋나고, 안내문 가운데 정렬도 원칙 4와 다르다.'),
  render: () => frame(GlassBefore()),
};
export const Brutal = {
  name: 'C · 네오 브루탈',
  parameters: note('굵은 테두리, 각진 그림자, 스티커, 아주 굵은 글씨. 장난감 뽑기와 잘 어울리고 개성이 강하다. 테두리 상자가 많아 "카드를 쓰지 않는다" 원칙과 부딪히고, 버튼에 호박색을 써서 색 원칙도 깬다. DESIGN.md 기준: 색을 채운 버튼·스티커·탭이 여럿이라 원칙 2(강조는 하나)와 원칙 3(같은 색을 두 의미로)에 어긋나고, 탭 막대도 떠 있지 않다.'),
  render: () => frame(BrutalBefore()),
};
export const Soft = {
  name: 'D · 촉감 3D',
  parameters: note('손에 잡히는 장난감처럼 광택과 그림자를 넣은 소프트 3D. 눌리는 버튼, 움푹 들어간 탭. 기계가 가장 실감 나지만, 그림자 위주라 테두리 대비가 약하고 앱에서 그리려면 손이 더 간다. DESIGN.md 기준: 그림자로만 나눈 입력·탭은 대비가 약해 원칙 7에 걸리고, 넣기 버튼이 아이콘만이며, 가운데 정렬도 원칙 4와 다르다.'),
  render: () => frame(SoftBefore()),
};
