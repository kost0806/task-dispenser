import { NowScreen, CurrentRefinedBefore, ExpressiveBefore, GlassBefore, BrutalBefore, SoftBefore, mount } from '../components/index.js';

export default {
  title: '시안/뽑기 전',
  parameters: {
    layout: 'centered',
    controls: { disable: true },
    docs: {
      description: {
        component:
          'E로 정했다(2026-12-01). E는 "화면" 칸의 실제 화면 전체에 반영했고, A~D는 기록으로 남긴다. "앱 · 뽑기 전" 화면을 요즘 디자인 언어 넷으로 다시 그려 본 시안. 내용은 같고 겉모습만 다르다. 캡슐 색은 모두 온도색. 마음에 드는 시안이나 섞고 싶은 부분을 골라 주면 그 언어로 나머지 화면과 토큰을 바꾼다. E·A~D는 모두 DESIGN.md(디자인 대원칙)에 맞춰 고쳤다(E는 지금 디자인에 대원칙만 적용한 것): 떠 있는 탭 막대, 색 채운 버튼은 "돌려서 뽑기" 하나(엄지 위치), 온도색과 안 겹치는 액센트, 왼쪽 정렬, 반경 두세 개, 글자 붙은 탭·캡슐 넣기, 터치 48 이상, 고대비·동작 줄이기 대응. 툴바의 "대비"로 고대비를 볼 수 있다.',
      },
    },
  },
};

const frame = (html) => mount(`<div style="padding: 24px">${html}</div>`);
const note = (text) => ({ docs: { description: { story: text } } });

export const Current = {
  name: '지금 디자인 (기준)',
  parameters: note('지금 디자인. 흰 바탕 한 면, 가는 선, 잉크색 버튼, 색은 캡슐에만. 아직 DESIGN.md에 맞추기 전이다: 뽑기 버튼과 캡슐 넣기 버튼이 둘 다 색을 채웠고(원칙 2), 탭 막대가 바닥에 붙어 있다(원칙 1).'),
  render: () => frame(NowScreen({ state: 'before' })),
};
export const CurrentRefined = {
  name: 'E · 지금 디자인 + 대원칙 (선택)',
  parameters: note('지금 디자인 언어를 그대로 두고 DESIGN.md만 적용했다. 흰 바탕 한 면, 가는 선, 잉크 버튼, 지금 뽑기 기계 그대로. 탭 막대를 띄우고 탭마다 글자를 붙였고, 색 채운 버튼은 아래쪽 "돌려서 뽑기" 하나만 남겼다. 캡슐 넣기는 테두리 버튼에 글자를 붙였고, 손잡이는 버튼이 아니라 그림이다. 색·글자·반경은 디자인 토큰 그대로라 바꿀 게 가장 적다.'),
  render: () => frame(CurrentRefinedBefore()),
};
export const Expressive = {
  name: 'A · 익스프레시브 (한 가지 색)',
  parameters: note('Material 3 Expressive를 보라 한 가지 색으로만. 바탕·물결 도형·탭 막대·버튼이 모두 보라 톤이고, 캡슐 중요도도 온도색 대신 보라의 밝기(밝음 = 언젠가, 진함 = 최우선)로 보여준다. 화면이 가장 차분하고 통일감이 있다. 대신 "온도색" 결정과 다르고, 밝기만으로는 5단계 구분이 약해서 다른 화면에서는 별·라벨이 꼭 같이 있어야 한다(원칙 3·7). 주 버튼과 최우선 캡슐이 같은 계열이라는 점도 걸린다.'),
  render: () => frame(ExpressiveBefore()),
};
export const Glass = {
  name: 'B · 무채색 (유리 뺌)',
  parameters: note('B에서 유리를 모두 뺐다. 블러·반투명·광택 없이 불투명한 면, 가는 선, 부드러운 그림자만 쓴 무채색. 기계도 광택 없는 둥근 통이고 액센트는 잉크 하나. 가장 조용하고 가볍지만(저가폰에서도 부담 없음), E(지금 디자인 + 대원칙)와 성격이 비슷해졌다.'),
  render: () => frame(GlassBefore()),
};
export const Brutal = {
  name: 'C · 네오 브루탈',
  parameters: note('네오 브루탈. 굵은 테두리, 각진 그림자, 아주 굵은 글씨. 색은 코발트 주 버튼 하나만 두고 스티커·탭은 종이색·잉크로 바꿨다. 개성은 강하지만 테두리 상자가 많아 "카드 없음" 규칙과는 여전히 거리가 있다.'),
  render: () => frame(BrutalBefore()),
};
export const Soft = {
  name: 'D · 촉감 3D',
  parameters: note('촉감 3D. 광택과 그림자로 장난감처럼 만든 기계, 눌리는 키(주 버튼). 그림자만으로 나누지 않게 탭 막대·버튼에 가는 테두리를 넣어 경계 대비를 맞췄다. 앱에서 그리려면 그림 자원이 가장 많이 든다.'),
  render: () => frame(SoftBefore()),
};
