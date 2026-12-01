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

## 시안

| 시안 | 한 줄 | 중요도 표시 |
|---|---|---|
| **B · 가챠** (새 방향) | 점수가 비슷한 상위 할 일 중 하나가 캡슐로 나온다. 후보와 확률을 공개한다 | 캡슐 색(일반·고급·희귀·영웅·전설) + 별 1~5개 |
| **A · 번호표** (비교용) | 은행 번호표처럼 1등을 한 장씩 뽑아 준다 | 온도색(회색 → 진홍) + 막대 5칸 |

가챠 시안은 `.td-gacha` 로 감싸면 켜집니다. 그 안에서는 우선순위 색이 캡슐 등급색으로 바뀌고, 등급색과 겹치지 않도록 포커스·완료·확인 필요 표시가 잉크색이 됩니다. 뽑기 규칙 숫자는 `tokens.json` 의 `gacha` 에 있습니다.

### 시안 A: 번호표 발행기

은행 번호표 발행기처럼 지금 할 일을 **한 장씩** 뽑아 줍니다.

- **종이와 잉크**: 바탕과 글자는 무채색. 주 버튼도 잉크색(검정, 다크에서는 흰색)입니다.
- **색 = 열기**: 채도 있는 색은 우선순위 5단계에만 씁니다. 뜨거울수록 급합니다. 회색(언젠가) → 볏짚(낮음) → 호박(보통) → 주홍(높음) → 진홍(최우선).
- **번호표**: 지금 할 일 카드는 절취선과 양옆 노치가 있는 번호표 모양입니다. 윗부분에 무엇을, 아랫부분(밑동)에 왜 지금인지(점수 내역)와 동작 버튼을 둡니다. 실제 번호표처럼 발행 시각과 대기 수를 인쇄합니다.

## 원칙

1. **한 장만 크게.** 번호표는 화면에 하나. 나머지는 "그 다음"으로 작게.
2. **색 = 열기.** 상태색은 완료(초록)·위험(빨강)·확인 필요(보라)·포커스(파랑) 네 가지뿐.
3. **색만으로 말하지 않는다.** 우선순위는 막대 개수 + 라벨을 늘 같이. 글자 대비 4.5:1, 컨트롤 테두리 3:1 이상(토큰에서 검사 완료).
4. **왜 지금인지 보여준다.** 번호표 밑동에 점수 내역.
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
| 열기 미터 | `.td-heat.td-l{1-5}` 막대 5개 + 라벨 | `HeatMeter(level)`: `Canvas` 막대 5개 + `Text` |
| 우선순위 슬라이더 | `input[type=range]` + 눈금 버튼 5개 + `enhanceHeatSlider` | M3 `Slider(valueRange = 1f..5f, steps = 3)`, 트랙 색 = heat, 아래 눈금 `TextButton` 5개 |
| 종류 선택 | 라디오 2개 (`.td-segment`) | `SingleChoiceSegmentedButtonRow` |
| 날짜·시간 | `datetime-local` + 지우기 + 빠른 선택 칩 | `DatePickerDialog`→`TimePicker` + 빠른 선택 `AssistChip` |
| 번호표 | `article.td-ticket` (절취선·노치는 CSS) | `TicketCard`: 노치를 뚫은 `GenericShape` + `PathEffect.dashPathEffect` 절취선 |
| 미루기 | `<details>` 메뉴, 항목마다 작은 POST 폼 | `DropdownMenu` (또는 `ModalBottomSheet`) |
| 대기열·목록 줄 | `ol.td-queue`, `ul.td-list > li.td-row` | `LazyColumn` 항목 |
| 탭 | `nav.td-tabs` 링크 | 알약 모양 `SegmentedButton` 또는 커스텀 `Row` |
| 안내 | `.td-notice--{info,success,review,danger}` | 인라인 `Notice` + 짧은 확인은 `Snackbar` |
| 앱 뼈대 | — | `NavigationBar`(지금·목록·설정) + `ExtendedFloatingActionButton`(넣기) |
| 웹 뼈대 | `header.td-topnav` | — |
| 로그인·기기 | `.td-login`, `.td-device` | 설정 화면의 로그인(비밀번호 → 토큰) |

서체는 [Pretendard](https://github.com/orioncactus/pretendard)(OFL-1.1). 웹은 서버가 woff2 를 직접 내려주고, 앱은 `res/font` 에 넣습니다.

## 확정 뒤 구현 순서

1. 서버 웹 화면: `server/.../web/` 의 임시 CSS를 `tokens.css` + `components.css` 로 바꾸고, 마크업을 이 컴포넌트의 클래스 구조에 맞춘다.
2. 앱: `dist/compose/DesignTokens.kt` 를 `app/.../ui/theme/` 로 옮기고, Pretendard 를 넣고, 위 표대로 컴포넌트를 만든다.
3. 화면 스토리와 실제 화면을 나란히 놓고 비교한다.

## 디자인에서 정할 것

- **점수 숫자를 보여줄지**: 번호표의 "점수 184"가 동기 부여가 될지, 부담이 될지.
- **넣기 버튼 위치**: 지금은 앱에서 오른쪽 아래 떠 있는 버튼 + 화면 안 "한 줄로 넣기" 칸 둘 다 있다. 하나만 남길지.
- **앱 아이콘**: 지금은 임시 아이콘. 번호표 모양으로 다시 그릴지.
