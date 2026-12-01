# 모바일 앱 디자인 7대 원칙 (2026)

> 2026년 12월 기준. Apple Liquid Glass(iOS 27)와 Google Material 3 Expressive(Android 17)의 공식 가이드에서 공통점을 뽑아 정리했다.

---

## 한눈에 보기

**콘텐츠는 앞에, 도구는 그 위에 두고, 강조는 하나만 하며, 의미는 토큰으로 관리하고, 명료함을 표현보다 우선한다.**

1. 콘텐츠가 주인공이고, UI는 그 위에 떠 있는 도구 층이다
2. 강조는 한 화면에 하나만 한다 (버튼 색)
3. 색은 장식이 아니라 의미를 전달한다 (컬러 팔레트)
4. 글자는 더 굵게 쓰고, 강조는 굵기로 한다 (타이포그래피)
5. 모양과 묶음으로 관계를 보여준다 (레이아웃과 형태)
6. 움직임은 상태가 바뀔 때만 쓴다 (모션)
7. 표현보다 명료함과 접근성이 먼저다

---

## 원칙 1. 콘텐츠가 주인공이고, UI는 그 위에 떠 있는 도구 층이다

**근거**
- Apple은 새 디자인의 첫 목표를 사용자가 아끼는 콘텐츠를 돋보이게 하는 것으로 잡았다. Liquid Glass는 콘텐츠 위에 떠 있는 내비게이션 층에만 쓰라고 권한다. 목록 같은 콘텐츠까지 유리로 만들면 위계가 흐려진다.
- Android 17도 시스템 UI의 단색 배경을 뒤쪽 내용이 비치는 블러로 바꿨다.

**적용 (레이아웃)**
- 콘텐츠는 화면 끝까지 채우고, 내비게이션은 떠 있는 바로 만든다.
- 스크롤하면 탭 바가 줄어들고, 위로 올리면 다시 펼쳐지게 한다.
- 유리 위에 유리를 겹치지 않는다. 겹치면 화면이 금방 어수선해진다.

## 원칙 2. 강조는 한 화면에 하나만 한다 (버튼 색)

**근거**
- Apple: 색은 주요 요소와 액션에만 쓴다. 모든 요소에 색을 넣으면 아무것도 눈에 띄지 않는다. 눈에 띄는 버튼은 한 화면에 한두 개로 제한한다. 강조할 때는 아이콘이나 글자보다 버튼 배경에 색을 넣고, 여러 컨트롤에 배경색을 칠하지 않는다.
- Google: 주요 액션을 더 크게 만들고, 사용자가 작업하는 곳 가까이 두고, 보조 색으로 구분한다. 이렇게 하자 사용자가 핵심 UI 요소를 최대 4배 빨리 찾았다.

**적용 (버튼)**
- 주 버튼 하나만 브랜드 색이나 액센트 색으로 면을 채우고, 크게 만들어 엄지가 닿는 곳에 둔다.
- 나머지 버튼은 무채색 계열(유리, 톤 다운, 외곽선, 텍스트 버튼)로 처리한다.
- 위계는 색만이 아니라 크기와 위치로도 만든다.

## 원칙 3. 색은 장식이 아니라 의미를 전달한다 (컬러 팔레트)

**근거**
- Apple: Liquid Glass 자체에는 색이 없고 뒤에 있는 콘텐츠의 색을 받는다. 시스템 색은 겉모습이 아니라 용도로 정의된다. 색은 유리 컨트롤보다 콘텐츠 층에서 쓴다. 색만으로 정보를 구분하지 않는다.
- Google: 더 깊은 톤 팔레트와 더 넓은 토큰 체계를 쓴다. 블러도 Dynamic Color 테마에서 색을 가져온다.

**적용 (팔레트)**
- 구조를 단순하게 잡는다: 중립색 바탕 + 액센트 1개 + 상태색(성공·경고·오류).
- 색은 값으로 하드코딩하지 않고 `primary`, `surface`, `error` 같은 용도 토큰으로 관리한다.
- 라이트, 다크, 고대비 세 가지 버전을 모두 준비한다.
- 같은 색을 두 가지 의미로 쓰지 않는다.
- 사진처럼 콘텐츠가 화려한 앱은 바를 무채색으로 두고, 콘텐츠가 단조로운 앱은 브랜드 색을 액센트로 쓴다.

## 원칙 4. 글자는 더 굵게 쓰고, 강조는 굵기로 한다 (타이포그래피)

**근거**
- Apple: 알림이나 온보딩처럼 중요한 순간의 타이포그래피를 더 굵게, 왼쪽 정렬로 바꿔 가독성을 높였다.
- Google: 강조(emphasized) 스타일로 내용을 분명하게 나누고 시선을 끈다. 가변 폰트 축으로 표현력을 넓혔다.

**적용 (타이포)**
- display, title, body, label 단계의 스케일 토큰을 고정한다.
- 강조는 색이 아니라 굵기로 한다.
- 짧은 안내나 경고문도 왼쪽 정렬로 쓴다.
- 사용자 글자 크기 설정(Dynamic Type 등)에서도 레이아웃이 깨지지 않는지 확인한다.

## 원칙 5. 모양과 묶음으로 관계를 보여준다 (레이아웃과 형태)

**근거**
- Apple은 동심원(concentric) 규칙을 쓴다. 바깥 컨테이너를 기준으로 안쪽 모서리 반경이 정해지고, iPhone에서는 화면 가장자리 근처 컨트롤에 캡슐 모양을 쓴다. 관련된 버튼은 한 장의 유리 위에 묶는다.
- Google도 모서리 모양으로 컨테이너 사이의 구분과 관계를 나타낸다. 묶인 컨테이너는 남은 공간에 맞춰 유연하게 바뀐다.

**적용**
- 모서리 반경 토큰은 몇 개만 둔다.
- 안쪽 반경은 바깥 반경에서 여백을 뺀 값으로 맞춘다.
- 관련 액션은 하나의 그룹이나 컨테이너로 묶는다.
- 여백 단위를 일정하게 유지해 리듬을 만든다.

## 원칙 6. 움직임은 상태가 바뀔 때만 쓴다 (모션)

**근거**
- Apple: 슬라이더와 토글의 손잡이가 조작 중에 유리로 바뀌고, 버튼은 메뉴나 팝오버로 부드럽게 변한다.
- Google: 토큰 기반 모션 물리 시스템을 쓴다. 버튼 그룹 안의 버튼들이 서로 밀어내며 모양이 바뀐다.

**적용**
- 누름, 선택, 화면 전환 같은 상태 변화를 형태 변화와 스프링 모션으로 알려 준다.
- 장식용 애니메이션은 뺀다.
- '동작 줄이기' 설정이 켜지면 효과를 약하게 하고 탄성 효과를 끈다.

## 원칙 7. 표현보다 명료함과 접근성이 먼저다

**근거**
- Apple: 가독성 불만이 1년 동안 이어지자 iOS 27에서 투명도 슬라이더를 넣었다. 투명도 줄이기, 대비 높이기, 동작 줄이기 설정에 자동으로 대응한다.
- Google: 터치 영역 크기와 색 대비를 기존 기준보다 높게 잡았다. 다만 표현적인 디자인이 모든 상황에 맞지는 않다고 봤다. 뱅킹 앱과 미디어 앱은 접근이 달라야 하고, 실험에서 이메일 액션 버튼의 텍스트 라벨을 빼자 사용성이 떨어졌다.

**적용**
- 터치 영역은 iOS 44pt, Android 48dp 이상으로 잡는다.
- 고대비 모드와 투명도 줄이기 상태에서도 모든 화면을 확인한다.
- 아이콘만으로 버튼을 만들지 않는다.
- 금융이나 업무용 앱은 표현 강도를 낮춘다.

---

## 요소별 요약표

| 요소 | 이렇게 쓴다 | 피한다 |
|---|---|---|
| 타이포그래피 | 스케일 토큰, 굵기로 강조, 왼쪽 정렬, 글자 크기 설정 대응 | 색만으로 강조, 긴 문장 가운데 정렬 |
| 레이아웃 | 콘텐츠를 화면 끝까지, 떠 있는 내비게이션, 주요 액션은 아래쪽, 관련 요소 묶기, 화면 크기를 범위로 설계 | 고정된 화면 폭 가정, 유리 위에 유리 |
| 컬러 팔레트 | 중립색 + 액센트 1개 + 상태색, 용도 토큰, 라이트·다크·고대비 | 색 값 하드코딩, 한 색에 두 가지 의미 |
| 버튼 | 주 버튼 하나만 색 채움 + 크게, 나머지는 무채색, 라벨 유지 | 모든 버튼에 색, 아이콘만 있는 핵심 버튼 |
| 형태 | 반경 토큰 몇 개, 동심원 규칙, 가장자리는 캡슐 | 컴포넌트마다 다른 반경 |
| 모션 | 상태 변화 피드백, 스프링, 동작 줄이기 대응 | 장식용 애니메이션 |
| 유리·블러 | 내비게이션과 잠깐 뜨는 오버레이에만 | 본문 콘텐츠나 입력 폼에 사용 |

---

## 화면 점검 체크리스트

- [ ] 한 화면에 색을 채운 주 버튼이 하나뿐인가?
- [ ] 주 버튼이 엄지가 닿는 위치에 있는가?
- [ ] 유리·블러를 내비게이션이나 오버레이에만 썼는가?
- [ ] 색을 토큰으로 관리하고, 라이트·다크·고대비 버전이 모두 있는가?
- [ ] 색 없이도 상태와 정보를 구분할 수 있는가? (라벨, 아이콘 모양 등)
- [ ] 강조를 굵기로 했고, 글자 크기를 키워도 레이아웃이 버티는가?
- [ ] 모서리 반경이 토큰과 동심원 규칙을 따르는가?
- [ ] 애니메이션이 모두 상태 변화를 설명하는가? 동작 줄이기 설정에 대응하는가?
- [ ] 터치 영역이 44pt / 48dp 이상인가?
- [ ] 폴더블·분할 화면에서도 레이아웃과 작업 상태가 유지되는가?

---

## 출처

**Apple**
- [Apple HIG – Color](https://developer.apple.com/design/human-interface-guidelines/color)
- [Apple HIG – Buttons](https://developer.apple.com/design/human-interface-guidelines/buttons)
- [WWDC25 – Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/)
- [WWDC25 – Get to know the new design system](https://developer.apple.com/videos/play/wwdc2025/356/)
- [Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass)
- [Apple Newsroom – New software design (2025.06)](https://www.apple.com/newsroom/2025/06/apple-introduces-a-delightful-and-elegant-new-software-design/)
- [TweakTown – Liquid Glass slider in iOS 27](https://www.tweaktown.com/news/112090/apple-is-adding-a-liquid-glass-slider-in-ios-27-after-a-year-of-user-complaints-about-readability/index.html)

**Google / Android**
- [Google Design – Expressive Material Design research](https://design.google/library/expressive-material-design-google-research)
- [9to5Google – Android 17 blur](https://9to5google.com/2026/01/25/android-17-blur/)
- [Compose Material 3 – Typography reference](https://developer.android.com/reference/kotlin/androidx/compose/material3/Typography)
- [Material 3 Expressive design language (Wear OS)](https://developer.android.com/design/ui/wear/guides/get-started/design-language)
- [Material 3 Expressive – Design with emotion](https://codelabs.developers.google.com/codelabs/mdc-102-objc)
