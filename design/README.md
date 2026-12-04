# 지금 뭐해? 디자인 시스템

화면 디자인의 기준입니다. 토큰(색·글자·간격) → 컴포넌트 → 화면 순서로 정의하고, Storybook으로 확인합니다. 안드로이드 앱(Compose)과 봇 웹 화면(AI 비서 전용, Firebase Hosting)은 **이걸 확정한 뒤에** 그대로 따라 구현합니다.

## 실행

```bash
cd design
npm install
npm run storybook        # http://localhost:6006
npm run build-storybook  # 정적 사이트: design/storybook-static/
npm run tokens           # tokens.json → CSS·Kotlin 다시 만들기
npm run showcase         # 한 페이지 스토리북: showcase-dist/storybook.html
```

`npm run showcase` 는 같은 스토리 파일을 한 페이지에 모두 그린 HTML 한 장을 만듭니다(서체 포함, 외부 파일 없음). Storybook 을 띄울 수 없는 곳(Claude 아티팩트 등)에서 리뷰하고 댓글을 받을 때 씁니다.

Node 20.19 이상이 필요합니다(Storybook 10).

## 컨셉: 뽑기 기계

손잡이를 돌리면 점수가 비슷한 할 일 중 하나가 **캡슐**로 나옵니다. 캡슐(알)의 색과 별 개수가 중요도입니다. (처음 시안인 번호표 발행기는 2026-12-01 에 접었고 git 기록에 남아 있습니다.)

- **카드를 쓰지 않는다**: 화면은 흰 바탕 한 면. 상자·테두리·그림자로 면을 나누지 않고 여백, 글자 크기, 가는 선으로 묶습니다. 예외는 위에 떠야 하는 것(탭 막대, 캡슐 넣기, 메뉴, 다이얼로그)과 입력칸뿐입니다.
- **도구는 콘텐츠 위에 뜬다 (디자인 언어 E로 확정)**: 떠 있는 탭 막대(탭마다 글자, 늘 폭을 다 씀) + 그 바로 위 오른쪽의 캡슐 넣기(테두리 버튼). 캡슐 넣기가 없는 화면에서도 탭 자리는 그대로. 색을 채운 주 버튼은 화면에 하나, 그 위에 크게(56). 아이콘만 있는 버튼 없음, 누르는 영역 48 이상, 라이트·다크·고대비.
- **색 = 등급**: 채도 있는 색은 캡슐 색(중요도)에만 씁니다. 회색(언젠가·일반) → 초록(낮음·고급) → 파랑(보통·희귀) → 보라(높음·영웅) → 골드(최우선·전설). 최우선이 골드라 오류 빨강과 겹치지 않습니다. 포커스·완료·확인 필요는 잉크색입니다. 화면은 `--td-prio-1~5`(Compose `prio(level)`)만 쓰고, 이 별칭이 등급색(`grade-1~5`)을 가리킵니다. 등급색으로 확정(2026-12-01).
- **확률은 물으면 보여준다**: 화면에는 뽑힌 캡슐만 간단히. "왜 이렇게 나왔나요?"를 누르면 후보·확률·점수를 다이얼로그로 보여줍니다. 뽑기 규칙 숫자(다시 뽑기 하루 2번 포함)는 `tokens.json` 의 `gacha` 에 있습니다.

## 원칙

**대원칙은 [`DESIGN.md`](../DESIGN.md)(모바일 앱 디자인 7대 원칙)입니다.** 아래는 이 앱에만 쓰는 규칙이고, 부딪히면 `DESIGN.md`를 따릅니다. 화면을 만들거나 고칠 때 `DESIGN.md`의 화면 점검 체크리스트로 확인합니다.

1. **한 번에 하나.** 뽑힌 캡슐 하나가 화면의 주인공. 나머지는 기계 안 캡슐로 작게.
2. **카드를 쓰지 않는다.** 위 컨셉 참고.
3. **색만으로 말하지 않는다.** 우선순위는 별 개수 + 라벨을 늘 같이. 글자 대비 4.5:1, 컨트롤 테두리 3:1 이상(`npm run tokens` 가 84쌍을 두 테마에서 검사).
4. **왜 이게 나왔는지 물으면 답한다.** "왜 이렇게 나왔나요?" 다이얼로그에 후보·확률·점수 내역.
5. **웹은 AI 비서 전용.** 사람은 앱을 쓴다. 웹(`.td-bot`)은 애니메이션·그림·슬라이더 없이 평범한 폼과 정의 목록·표만. 보이는 라벨과 고정 id, 동작이 드러나는 버튼 문구. 서버가 없어서 정적 페이지의 스크립트가 폼(`data-action`)을 받아 Firestore 에 쓴다.

## 구조

```
design/
  tokens/tokens.json          단일 원천 (색·글자·간격·모서리·그림자·움직임·우선순위)
  scripts/build-tokens.mjs    → src/styles/tokens.css, dist/compose/DesignTokens.kt
  src/styles/                 tokens.css(생성), base.css, components.css, storybook.css(문서 전용)
  src/components/             HTML 마크업 함수 + 동작(enhance). 봇 웹이 같은 마크업·클래스를 쓴다
  src/stories/                Storybook 스토리
  src/docs/Introduction.mdx   원칙·글쓰기 규칙
  dist/compose/               앱으로 복사할 Compose 토큰
```

토큰은 `tokens.json` 하나만 고칩니다. 이름은 CSS에서 `--td-<이름>`, Compose에서 카멜케이스(`grade-4-ink` → `grade4Ink`)입니다. 형식은 Claude 디자인 시스템 페이지가 읽는 목록형(`{"tokens":[{name, value, usage}]}`)이라 나중에 그대로 옮길 수 있습니다.

## 컴포넌트와 플랫폼별 구현 방향

웹 열은 AI 비서 전용 화면(`.td-bot`)입니다. 사람이 쓰는 뽑기 기계·캡슐·슬라이더는 앱에만 있습니다.

| 컴포넌트 | 봇 웹 (Firebase Hosting 정적 페이지) | 앱 (Compose) |
|---|---|---|
| 버튼 | `button.td-btn.td-btn--{primary,secondary,ghost,danger,link}`, 크기 `--lg`(주 버튼 56)·기본 48·`--sm`(보이는 40, 누르는 영역 48) | `Button`/`OutlinedButton`/`TextButton` 을 감싼 `TdButton(variant, size)`. 아이콘만 있는 버튼 없음 |
| 캡슐·별 | 없음. 우선순위는 "4 높음"처럼 글자로 | `Capsule(level, open)`: `Canvas` 반원 두 개 + 이음선, `Stars(level)` |
| 우선순위 표시 | 글자 "4 높음" | `PriorityMark(level)` |
| 우선순위 고르기 | 라디오 5개 `PriorityRadios` (`name=priority`, 1~5) | M3 `Slider(valueRange = 1f..5f, steps = 3)`, 트랙 색 = 캡슐 색, 아래 눈금 `TextButton` 5개 |
| 뽑기 기계 | 없음. "뽑기" 버튼 하나 (`data-action=draw`) | `Machine`: 가챠 머신 그림(뚜껑 · 유리 통과 캡슐 더미 · 이음 고리 · 몸통의 돌림 손잡이·동전 넣는 곳·꺼내는 문 · 받침). 글자 없음, 누르는 곳 아님. 뽑을 때 손잡이 회전·통 흔들림·캡슐 떨어짐 |
| 뽑은 캡슐 | `section#now` + 정의 목록 `dl.td-bot__dl` (종류·우선순위·마감·뽑힌 이유·다시 뽑기 남은 횟수) | `DrawResult`: `Column`, 카드 없이. 캡슐 뒤 `Brush.radialGradient` 빛 |
| 후보·확률 | 정의 목록 "뽑힌 이유" 한 줄 (봇은 다이얼로그 없이 바로 읽는다) | "왜 이렇게 나왔나요?" `TextButton` → `AlertDialog` 안 `PoolList`·점수 내역 |
| 미루기 | `<select name=preset>` + "미루기" 버튼 | `DropdownMenu` (또는 `ModalBottomSheet`) |
| 목록 | 표 `table.td-bot__table`, 행마다 "완료" 버튼 | `LazyColumn` + `HorizontalDivider` |
| 탭 | 없음 (표 하나에 종류 열) | `PrimaryTabRow` |
| 종류 선택 | 라디오 2개 (`name=kind`) | `SingleChoiceSegmentedButtonRow` |
| 날짜·시간 | `datetime-local` 칸만 | `DatePickerDialog`→`TimePicker` + 빠른 선택 `AssistChip` |
| 안내 | `.td-notice` (아이콘 + 한 줄, 상자 없음) | 인라인 `Notice` + 짧은 확인은 `Snackbar` |
| 앱 뼈대 | — | 떠 있는 탭 막대: `Surface(shape = CircleShape, shadowElevation)` 안에 탭 3개(아이콘 + 글자), 그 바로 위 오른쪽에 테두리 버튼(캡슐 넣기). 스크롤하면 줄어든다. 주 버튼은 그 위 |
| 웹 뼈대 | `.td-bot` 글자 메뉴(지금 할 일·넣기·목록·연결된 기기·사용법). 움직임 전부 끔. DESIGN.md 중 주 버튼 하나·글자 붙은 버튼·48·토큰·고대비는 따르고, 떠 있는 탭 막대·움직임은 봇에게 필요 없어 뺀다 | — |
| 기기 연결 | `/connect`: `.td-code-input`(한 칸, `autocomplete=one-time-code`) + 기기 이름 + "연결". 연결된 기기는 표 | 설정 → 기기 연결: 8자리 코드 만들기(5분·한 번), 연결된 기기 목록 |
| 처음 시작 | — | `SignInPanel`: "Google 계정으로 계속하기" → Credential Manager 구글 계정 선택 창 |
| 홈 화면 위젯 | — | Glance `TdWidget`(`app/.../widget`). 실제 크기를 보고 4×2·2×2·4×1 배치를 고른다. 캡슐·기계는 앱과 같은 `drawCapsule`·`drawMachine` 을 라이트·다크 비트맵 두 장으로(12+ 는 시스템이 밤 모드에 맞춰 고름). 글자색은 토큰 `ColorProvider(day, night)`, 바탕·버튼 모양은 생성된 `res/values(-night)/td_tokens.xml`, 아이콘은 생성된 `res/drawable/td_ic_*.xml`. 글꼴은 시스템 글꼴(RemoteViews 한계) |

서체는 [Pretendard](https://github.com/orioncactus/pretendard)(OFL-1.1). 봇 웹은 Hosting 에 woff2 를 같이 올리고, 앱은 `res/font` 에 넣습니다.

## 확정 뒤 구현 순서

1. 봇 웹: `web/` 정적 페이지(Firebase Hosting)를 만들고 `tokens.css` + `components.css` 와 `bot.js` 마크업을 그대로 쓴다. 폼은 `data-action` 으로 받아 Firestore 에 쓴다.
2. 앱: `dist/compose/DesignTokens.kt` 를 `app/.../ui/theme/` 로 옮기고, Pretendard 를 넣고, 위 표대로 컴포넌트를 만든다.
3. 화면 스토리와 실제 화면을 나란히 놓고 비교한다.

## 디자인에서 정할 것

- **앱 아이콘**: 지금은 임시 아이콘. 뽑기 기계 모양으로 다시 그린다.
