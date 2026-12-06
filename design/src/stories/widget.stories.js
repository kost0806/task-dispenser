import { WidgetWall, WidgetTrio, HomeScreen, WIDGET_STATES as W, mount } from '../components/index.js';

export default {
  title: '시안/홈 화면 위젯',
  parameters: {
    layout: 'fullscreen',
    controls: { disable: true },
    docs: {
      description: {
        component:
          '앱을 열지 않고 홈 화면에서 바로 뽑는 위젯(안드로이드). 디자인 언어는 E 그대로다: 흰 바탕 한 장, 잉크색 주 버튼 하나, 채도 있는 색은 캡슐(등급)에만. 크기는 셋: 2×2(작게), 4×2(기본), 4×1(한 줄). 위젯에서 하는 일은 돌려서 뽑기·완료·다시 뽑기·되돌리기뿐이고, 버튼이 아닌 곳(바탕·캡슐·제목)을 누르면 앱의 뽑기 탭이 열린다(미루기, "왜 이렇게 나왔나요?", 수정은 앱에서). 다시 뽑기를 못 쓸 때(확정, 오늘 다 씀)는 그 자리에 미루기가 온다. 위젯은 분마다 새로 그리지 않으므로 "3시간 28분 남음" 대신 "마감 오늘 18:00"처럼 시각을 쓴다. 움직임은 뽑는 중에 기계 안 캡슐이 튀는 것 하나다(앱 기계와 같은 움직임을 8단으로. 손잡이가 도는 것은 앱에만). 툴바의 테마·대비로 다크와 고대비를 볼 수 있다.',
      },
    },
  },
};

const note = (text) => ({ docs: { description: { story: text } } });
const pad = (html) => mount(`<div style="padding: 24px">${html}</div>`);
const center = (html) => mount(`<div style="padding: 32px 24px; display: flex; flex-wrap: wrap; gap: 40px; justify-content: center">${html}</div>`);

export const Home = {
  name: '홈 화면 · 4×2 뽑은 뒤',
  parameters: note('기본 크기(4×2)를 홈 화면 위쪽에 놓은 모습. 캡슐·등급·제목·마감 시각이 한눈에 보이고, 엄지가 닿는 아래 줄에 완료(주 버튼)와 다시 뽑기가 있다. 배경화면 위에 뜬 도구라 바탕은 불투명한 한 장이고, 안쪽은 상자 없이 여백으로만 나눴다.'),
  render: () => center(HomeScreen({ widgets: [{ size: 'm', data: W.drawn }], apps: 8, label: '홈 화면: 4×2 위젯' })),
};

export const HomeSmall = {
  name: '홈 화면 · 2×2 와 4×1 뽑기 전',
  parameters: note('작은 크기 둘. 크기 비교용으로 한 화면에 같이 놓았다(실제로는 하나만 둔다). 2×2 는 기계 그림과 "돌려서 뽑기"만, 4×1 은 후보 캡슐 셋과 한 줄 안내, 오른쪽 끝에 주 버튼.'),
  render: () =>
    center(
      HomeScreen({
        widgets: [
          { size: 's', data: W.before },
          { size: 's', data: W.drawn },
          { size: 'row', data: W.before },
        ],
        apps: 4,
        label: '홈 화면: 2×2·4×1 위젯',
      }),
    ),
};

export const Before = {
  name: '뽑기 전',
  parameters: note('주 버튼은 "돌려서 뽑기" 하나. 기본 크기는 기계 그림 옆에 앱과 같은 안내를 두고, 한 줄 크기는 기계 대신 이번 후보 캡슐 셋을 모아 보여준다(기계를 48 높이로 줄이면 알아볼 수 없어서).'),
  render: () => pad(WidgetTrio(W.before)),
};

export const Drawing = {
  name: '뽑는 중',
  parameters: note('누른 순간 버튼이 "뽑는 중"으로 바뀌고 잠긴다(두 번 눌러 두 번 뽑히지 않게). 그동안 기계 안 캡슐이 튀고, 한 줄 위젯은 후보 캡슐 셋이 낮게 튄다. 위젯은 미리 그린 그림 8장을 70ms 마다 넘기므로 8단으로 끊어 움직인다(한 바퀴 0.56초). 뽑기가 빨리 끝나도 1.2초는 튄 뒤 뽑힌 캡슐로 넘어간다. 휴대폰에서 애니메이션을 끄면 튀지 않고 글자로만 알린다.'),
  render: () => pad(WidgetTrio(W.drawing)),
};

export const Drawn = {
  name: '뽑은 뒤',
  parameters: note('열린 캡슐 + 별 + 라벨(색만으로 말하지 않는다) + 제목. 기본 크기에만 마감 시각과 다시 뽑기(오늘 남은 횟수)가 들어간다. 작은 크기는 완료만 두고, 나머지는 캡슐이나 제목을 눌러 앱에서 한다.'),
  render: () => pad(WidgetTrio(W.drawn)),
};

export const Fixed = {
  name: '확정 (일정 시각)',
  parameters: note('후보가 하나라 확정이면 다시 뽑기를 쓸 수 없다. 기본 크기에서는 그 자리에 미루기가 오고, 누르면 앱이 열리며 미루기 메뉴가 펼쳐진다. "지금 일정"은 글자 알약.'),
  render: () => pad(WidgetTrio(W.fixed)),
};

export const ShouldDo = {
  name: '해야하는데가 나옴',
  parameters: note('해야하는데 캡슐은 윗반에 사선 무늬가 있고, 등급 옆에 "해야하는데"를 글자로 쓴다. 완료하면 "마지막으로 한 날"이 오늘로 바뀐다(앱과 같다).'),
  render: () => pad(WidgetTrio(W.should)),
};

export const RerollsUsed = {
  name: '다시 뽑기를 다 썼을 때 (피클이 넣음)',
  parameters: note('오늘 다시 뽑기 2번을 다 쓰면 기본 크기의 보조 버튼이 미루기로 바뀐다(꺼진 버튼을 두지 않는다). 피클이 넣어 확인이 필요한 캡슐은 "확인 필요" 알약이 붙는다.'),
  render: () => pad(WidgetTrio(W.rerollsUsed)),
};

export const Done = {
  name: '완료 직후 (되돌리기)',
  parameters: note('홈 화면에서는 잘못 누르기 쉬워서 완료하면 확인 창 대신 "끝냈어요" + 되돌리기를 보여준다. 다음 캡슐을 바로 뽑을 수 있게 주 버튼은 다시 "돌려서 뽑기". 다음에 뽑거나 30초가 지나면 뽑기 전으로 돌아간다.'),
  render: () => pad(WidgetTrio(W.done)),
};

export const Stale = {
  name: '밀려남',
  parameters: note('뽑은 뒤 더 급한 일(지금 일정, 마감 지남 등)이 생기면 앱처럼 뽑힌 캡슐을 내리고 다시 뽑게 한다. 문구는 무슨 일이 있었는지 + 다음에 할 일.'),
  render: () => pad(WidgetTrio(W.stale)),
};

export const Offline = {
  name: '못 뽑음 (인터넷 없음)',
  parameters: note('뽑기는 서버에 기록해야 해서(다시 뽑기 횟수를 기기끼리 맞춘다) 인터넷이 없으면 못 뽑는다. 사과하지 않고 무슨 일인지와 할 일만. 오류색은 글자에만.'),
  render: () => pad(WidgetTrio(W.offline)),
};

export const Empty = {
  name: '빈 기계',
  parameters: note('뽑을 캡슐이 없으면 다음 일정을 알려 주고, 캡슐 넣기(테두리 버튼, 앱의 넣기 화면이 열림)만 둔다. 색 채운 버튼이 없는 유일한 상태.'),
  render: () => pad(WidgetTrio(W.empty)),
};

export const SignedOut = {
  name: '로그인 전',
  parameters: note('앱에 아직 구글 계정으로 들어오지 않았거나 로그아웃했을 때. "앱 열기"를 누르면 앱의 처음 시작 화면이 열린다.'),
  render: () => pad(WidgetTrio(W.signedOut)),
};

export const LargeText = {
  name: '글자 크게 (130% · 200%)',
  parameters: note('휴대폰 글자 크기를 키운 모습(DESIGN.md 원칙 4). 위젯 칸 크기는 그대로라 배치를 줄인다. 130%: 제목 한 줄, 기본 크기의 뽑기 전 안내는 짧은 문구. 200%(안드로이드 14 비선형 크기): 기본 크기에서 메타와 버튼 아이콘까지 뺀다. 글자가 잘릴 때는 말줄임표.'),
  render: () =>
    pad(
      [
        WidgetWall(['s', 'm', 'row'].map((size) => ({ size, data: W.drawn, textScale: 1.3 })), { title: '글자 130% · 뽑은 뒤' }),
        WidgetWall(['s', 'm', 'row'].map((size) => ({ size, data: W.drawn, textScale: 2 })), { title: '글자 200% · 뽑은 뒤' }),
        WidgetWall(['s', 'm', 'row'].map((size) => ({ size, data: W.before, textScale: 2 })), { title: '글자 200% · 뽑기 전' }),
      ].join(''),
    ),
};

export const Single = {
  name: '기본 크기 하나 (위젯 고르기 미리보기)',
  parameters: note('위젯 고르기 화면에 나오는 미리보기. 처음 놓았을 때 모습이 바로 보이게 4×2 뽑기 전을 쓴다. 앱은 이 모습을 그대로 찍은 그림(res/drawable-nodpi/td_widget_preview.png)을 쓴다.'),
  render: () => pad(WidgetWall([{ size: 'm', data: W.before }])),
};

// ------------------------------------------------------------------ 설계 메모 (크기·동작·새로 그리는 때·구현·점검)
const li = (items) => `<ul>${items.map((t) => `<li>${t}</li>`).join('')}</ul>`;
const check = (items) => `<ul class="td-wnotes__check">${items.map(([ok, head, body]) => `<li><span class="td-wnotes__mark" aria-label="${ok ? '맞음' : '일부'}">${ok ? '✓' : '△'}</span><span><strong>${head}</strong> ${body}</span></li>`).join('')}</ul>`;

const NOTES = `<article class="td-wnotes">
  <section>
    <h3>크기</h3>
    <div class="td-wnotes__scroll"><table>
      <thead><tr><th>크기</th><th>고르는 기준 (실제 크기)</th><th>보여 주는 것</th><th>위젯에서 바로 하는 일</th></tr></thead>
      <tbody>
        <tr><td>4×2 기본</td><td>폭 250dp·높이 140dp 이상</td><td>캡슐·별·라벨·제목·마감 시각 / 기계·안내</td><td>돌려서 뽑기, 완료, 다시 뽑기(못 쓰면 미루기), 되돌리기</td></tr>
        <tr><td>2×2 작게</td><td>폭 250dp 미만</td><td>캡슐·별·라벨·제목 / 기계</td><td>돌려서 뽑기, 완료, 되돌리기</td></tr>
        <tr><td>4×1 한 줄</td><td>높이 140dp 미만 (폭까지 모자라면 그림을 뺀다)</td><td>캡슐·제목·별·라벨 / 후보 캡슐 셋</td><td>돌려서 뽑기, 완료, 되돌리기</td></tr>
      </tbody>
    </table></div>
    <p>처음 놓으면 4×2(targetCellWidth 4, targetCellHeight 2). 위젯 고르기 미리보기는 4×2 뽑기 전.</p>
  </section>
  <section>
    <h3>누르면 일어나는 일</h3>
    ${li([
      '돌려서 뽑기·다시 뽑기·완료·되돌리기: 앱을 열지 않고 바로 한다. 앱과 같은 core 뽑기 규칙(Gacha)으로 Firestore 에 쓰므로 다시 뽑기 횟수도 앱·피클과 같이 센다.',
      '버튼이 아닌 곳(바탕·기계·캡슐·제목): 앱의 뽑기 탭이 열린다. 미루기, "왜 이렇게 나왔나요?", 수정은 앱에서 한다. 누를 수 없는 "뽑는 중" 버튼은 눌러도 아무 일이 없다(앱이 열리지 않는다).',
      '미루기(다시 뽑기를 못 쓸 때 그 자리): 앱을 열고 미루기 메뉴를 펼친다.',
      '캡슐 넣기: 앱의 캡슐 넣기 화면. 앱 열기: 처음 시작 화면.',
    ])}
  </section>
  <section>
    <h3>새로 그리는 때</h3>
    ${li([
      '위젯에서 누른 직후, 그리고 앱에서 뽑기·할 일을 바꿨을 때.',
      '서울 자정: "오늘/내일" 글자를 고치고 다시 뽑기를 2번으로 채운다.',
      '30분마다: 뽑힌 캡슐이 밀려났는지, 피클이 바꾼 게 있는지 본다. 서버가 없어서(무료 구성) 피클이 바꾼 것을 바로 알려 줄 길이 없다. 그래서 위젯에는 남은 시간 대신 시각을 쓴다.',
      '끝낸 직후 상태는 다음에 뽑거나 30초가 지나면 뽑기 전으로 돌아간다.',
    ])}
  </section>
  <section>
    <h3>앱 구현 (Jetpack Glance, app/…/widget)</h3>
    ${li([
      'androidx.glance:glance-appwidget 1.1.1. 크기는 SizeMode.Exact 로 실제 크기를 받아 세 배치 중 하나를 고르고, 캡슐·기계 크기도 높이에 맞춘다.',
      'Glance 에는 Canvas 가 없어서 캡슐과 기계는 앱 화면과 같은 그리기 함수(Capsule.kt 의 drawCapsule, Machine.kt 의 drawMachine)로 비트맵을 만든다. 라이트·다크 두 장을 넣어 안드로이드 12+ 는 시스템이 밤 모드에 맞는 쪽을 고른다.',
      '색: DesignTokens 의 라이트·다크(고대비면 고대비) 값을 ColorProvider(day, night)로 쓴다. GlanceTheme 기본값(배경화면에서 뽑은 동적 색)은 쓰지 않는다. 채도 있는 색은 캡슐 등급에만 쓰기로 했기 때문이다.',
      '바탕·버튼 모양은 tokens.json 에서 생성한 res/values(-night)/td_tokens.xml, 아이콘은 생성한 res/drawable/td_ic_*.xml 을 쓴다(npm run tokens).',
      '모서리: 안드로이드 12 이상은 android:id/background 와 시스템 위젯 반경, 그 아래는 토큰 radius-widget(28dp).',
      '글꼴: RemoteViews 는 앱 글꼴(Pretendard)을 쓸 수 없어 시스템 글꼴이다. 크기·굵기는 토큰대로.',
      '글자 크기: fontScale 1.3 이상·1.8 이상에서 스토리 "글자 크게"의 규칙대로 줄인다(200% 규칙을 1.8 부터 적용해 잘림을 막는다).',
      '뽑는 중: 캡슐이 튀는 그림 8장(안드로이드 12+ 는 낮·밤 두 벌)을 미리 그려 ViewFlipper 로 70ms 마다 넘긴다(ui/components/Bounce.kt 의 frame, res/layout/td_widget_flipper.xml). 비트맵 합이 시스템 한도의 3분의 1 안에 들게 배율을 낮춘다. 뽑기가 빨리 끝나도 "뽑는 중"을 1.2초는 둔다.',
      '인터넷이 없으면 뽑기 트랜잭션이 실패하므로 "뽑지 못했어요"를 보여 준다. 읽기는 Firestore 오프라인 캐시로 한다. 완료·되돌리기는 오프라인이어도 캐시에 바로 쓰이고 연결되면 올라간다.',
    ])}
  </section>
  <section>
    <h3>DESIGN.md 화면 점검</h3>
    ${check([
      [true, '색 채운 주 버튼 하나.', '상태마다 하나(돌려서 뽑기·완료·앱 열기). 빈 기계는 테두리 버튼뿐이다.'],
      [true, '주 버튼은 엄지 닿는 곳에.', '아래 줄에서 가장 넓게, 한 줄 위젯은 오른쪽 끝.'],
      [true, '유리·블러 없음.', '배경화면 위에 뜬 도구 층이라 불투명한 바탕 한 장만 깔았다.'],
      [true, '토큰, 라이트·다크·고대비.', '앱 토큰 그대로. 고대비에서는 배경화면과의 경계에 2px 선.'],
      [true, '색 없이도 구분.', '별 개수 + 라벨, 해야하는데는 사선 무늬 + 글자, 상태는 글자 알약.'],
      [true, '굵기로 강조, 글자를 키워도 버틴다.', '130%·200% 에서 제목 한 줄로 줄이고, 200% 에서는 메타·버튼 아이콘을 뺀다.'],
      [false, '반경.', '바깥은 시스템 위젯 반경, 버튼은 가장자리 컨트롤이라 캡슐 모양. 안쪽에 상자가 없어 동심원을 맞출 면은 없다.'],
      [true, '움직임은 상태를 설명할 때만, 동작 줄이기에 대응.', '움직임은 뽑는 중에 캡슐이 튀는 것 하나로, 뽑고 있다는 상태를 보여 준다. 애니메이션을 끄면 멈추고 "뽑는 중" 글자로만 알린다. 그 밖의 상태 변화는 내용이 바로 바뀐다.'],
      [true, '누르는 영역 48 이상.', '버튼 48, 되돌리기 글자 버튼도 누르는 영역 48.'],
      [true, '폴더블·분할 화면.', '크기가 바뀌면 세 배치 중 맞는 것으로 바뀌고 상태는 그대로다.'],
    ])}
  </section>
</article>`;

export const Notes = {
  name: '설계 메모 (크기·동작·구현·점검)',
  parameters: { layout: 'padded' },
  render: () => NOTES,
};
