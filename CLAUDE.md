# 작업 규칙

- 화면·컴포넌트·토큰을 만들거나 고칠 때는 [`DESIGN.md`](DESIGN.md)(모바일 앱 디자인 7대 원칙)를 대원칙으로 따른다. 앱만의 규칙(`design/src/docs/Introduction.mdx`)과 부딪히면 `DESIGN.md`가 우선이다.
- 디자인을 바꾼 뒤에는 `DESIGN.md`의 "화면 점검 체크리스트"로 확인한다.
- 디자인의 기준은 `design/`의 Storybook이다. 토큰은 `design/tokens/tokens.json` 하나만 고치고 `npm run tokens`를 돌린다.
