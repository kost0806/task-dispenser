# 지금 뭐해? 디자인 시스템

화면 디자인의 기준입니다. 토큰(색·글자·간격) → 컴포넌트 → 화면 순서로 정의하고, Storybook으로 확인합니다. 안드로이드 앱(Compose)과 서버 웹 화면(사람·피클용)은 **이걸 확정한 뒤에** 그대로 따라 구현합니다.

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

- **카드를 쓰지 않는다**: 화면은 흰 바탕 한 면. 상자·테두리·그림자로 면을 나누지 않고 여백, 글자 크기, 가는 선으로 묶습니다. 예외는 위에 떠야 하는 것(메뉴, 넣기 버튼)과 입력칸뿐입니다.
- **색 = 중요도**: 채도 있는 색은 캡슐 등급색에만 씁니다. 일반(회색) · 고급(초록) · 희귀(파랑) · 영웅(보라) · 전설(금색). 포커스·완료·확인 필요는 등급색과 헷갈리지 않게 잉크색입니다.
- **확률 공개**: 뽑은 캡슐 아래에 후보, 확률, 점수 내역을 그대로 보여줍니다. 뽑기 규칙 숫자는 `tokens.json` 의 `gacha` 에 있습니다.

## 원칙

1. **한 번에 하나.** 뽑힌 캡슐 하나가 화면의 주인공. 나머지는 기계 안 캡슐로 작게.
2. **카드를 쓰지 않는다.** 위 컨셉 참고.
3. **색만으로 말하지 않는다.** 우선순위는 별 개수 + 라벨을 늘 같이. 글자 대비 4.5:1, 컨트롤 테두리 3:1 이상(`npm run tokens` 가 84쌍을 두 테마에서 검사).
4. **왜 이게 나왔는지 보여준다.** 후보·확률·점수 내역.
5. **사람과 에이전트가 같이 쓴다.** 보이는 라벨과 고정 id, 동작이 드러나는 버튼 문구, 슬라이더의 눈금 버튼 대체 입력, JS 없이도 동작하는 폼.

## 구조

```
design/
  tokens/tokens.json          단일 원천 (색·글자·간격·모서리·그림자·움직임·우선순위)
  scripts/build-tokens.mjs    → src/styles/tokens.css, dist/compose/DesignTokens.kt
  src/styles/                 tokens.css(생성), base.css, components.css, storybook.css(문서 전용)
  src/components/             HTML 마크업 함수 + 동작(enhance). 서버 웹이 같은 마크업·클래스를 쓴다
  src/stories/                Storybook 스토리
  src/docs/Introduction.mdx   원칙·글쓰기 규칙
  dist/compose/               앱으로 복사할 Compose 토큰
```

토큰은 `tokens.json` 하나만 고칩니다. 이름은 CSS에서 `--td-<이름>`, Compose에서 카멜케이스(`heat-4-ink` → `heat4Ink`)입니다. 형식은 Claude 디자인 시스템 페이지가 읽는 목록형(`{"tokens":[{name, value, usage}]}`)이라 나중에 그대로 옮길 수 있습니다.

## 컴포넌트와 플랫폼별 구현 방향

| 컴포넌트 | 웹 (서버, kotlinx.html) | 앱 (Compose) |
|---|---|---|
| 버튼 | `button.td-btn.td-btn--{primary,secondary,ghost,danger,link}` | `Button`/`OutlinedButton`/`TextButton` 을 감싼 `TdButton(variant)` |
| 캡슐·별 | `.td-capsule.td-l{1-5}` (CSS 로 그림), `.td-stars` | `Capsule(level, open)`: `Canvas` 반원 두 개 + 이음선, `Stars(level)` |
| 우선순위 표시 | `.td-pmark` (작은 캡슐 + 별 + 라벨) | `PriorityMark(level)` |
| 우선순위 슬라이더 | `input[type=range]` + 눈금 버튼 5개 + `enhancePrioritySlider` | M3 `Slider(valueRange = 1f..5f, steps = 3)`, 트랙 색 = 캡슐 색, 아래 눈금 `TextButton` 5개 |
| 뽑기 기계 | `.td-machine` (CSS) + 손잡이 버튼 | `Machine`: `Canvas` 돔 + 캡슐 더미, 손잡이 회전 애니메이션 |
| 뽑은 캡슐 | `article.td-draw` (상자 없음) | `DrawResult`: `Column`, 카드 없이. 캡슐 뒤 `Brush.radialGradient` 빛 |
| 후보·확률 | `ul.td-pool` | `PoolList` |
| 미루기 | `<details>` 메뉴, 항목마다 작은 POST 폼 | `DropdownMenu` (또는 `ModalBottomSheet`) |
| 목록 줄 | `ul.td-list > li.td-row` (가는 선) | `LazyColumn` + `HorizontalDivider` |
| 탭 | `nav.td-tabs` (밑줄) | `PrimaryTabRow` |
| 종류 선택 | 라디오 2개 (`.td-segment`) | `SingleChoiceSegmentedButtonRow` |
| 날짜·시간 | `datetime-local` + 지우기 + 빠른 선택 칩 | `DatePickerDialog`→`TimePicker` + 빠른 선택 `AssistChip` |
| 안내 | `.td-notice` (아이콘 + 한 줄, 상자 없음) | 인라인 `Notice` + 짧은 확인은 `Snackbar` |
| 앱 뼈대 | — | `NavigationBar`(뽑기·목록·설정) + `ExtendedFloatingActionButton`(캡슐 넣기) |
| 웹 뼈대 | `header.td-topnav` | — |
| 로그인·기기 | `.td-login`, `.td-device` (상자 없음) | 설정 화면의 로그인(비밀번호 → 토큰) |

서체는 [Pretendard](https://github.com/orioncactus/pretendard)(OFL-1.1). 웹은 서버가 woff2 를 직접 내려주고, 앱은 `res/font` 에 넣습니다.

## 확정 뒤 구현 순서

1. 서버 웹 화면: `server/.../web/` 의 임시 CSS를 `tokens.css` + `components.css` 로 바꾸고, 마크업을 이 컴포넌트의 클래스 구조에 맞춘다.
2. 앱: `dist/compose/DesignTokens.kt` 를 `app/.../ui/theme/` 로 옮기고, Pretendard 를 넣고, 위 표대로 컴포넌트를 만든다.
3. 화면 스토리와 실제 화면을 나란히 놓고 비교한다.

## 디자인에서 정할 것

- **확률·점수 공개 정도**: 뽑은 캡슐 아래 후보·확률·점수를 다 보여줄지, 접어 둘지.
- **캡슐 색**: 등급색과 온도색 중 하나 ("캡슐 색 후보 비교" 스토리). 정해지면 heat 토큰을 지운다.
- **다시 뽑기 횟수**: 지금은 한 번 뽑을 때 2번.
- **넣기 입구**: 떠 있는 "캡슐 넣기" 버튼 + 화면 안 "한 줄로 넣기" 칸 둘 다 있다. 하나만 남길지.
- **앱 아이콘**: 지금은 임시 아이콘. 뽑기 기계 모양으로 다시 그린다.
