# 지금 뭐해? (task-dispenser)

목록 대신 **"지금 할 일 하나"를 뽑아주는** 개인용 할 일 안드로이드 앱입니다.

- **할 일**: 일정·마감·우선순위가 있는 일. 점수순으로 하나씩 나옵니다.
- **해야하는데**: "아 운동해야 하는데" 같은 기한 없는 다짐. 오래 안 하면 점점 앞으로 나옵니다.
- **AI 비서 연동**: 피클 같은 브라우저 AI 비서가 비서 전용 웹 화면으로 할 일을 넣고 "지금 할 일"을 꺼냅니다. 앱에서 만든 8자리 코드로 연결합니다.
- **백엔드**: Firebase 무료(Spark) 구성만 씁니다. Firestore·Auth·Hosting, 결제 계정 없음, 서버 코드 없음.

📄 [기획서](docs/PLANNING.md) · 🤖 [봇 연동 가이드](docs/API.md) · 🧭 [디자인 대원칙](DESIGN.md) · 🎨 [디자인 시스템](design/README.md)

## 구조

```
core/    순수 Kotlin: 데이터 모델, 점수·뽑기, 자연어 분류 (멀티플랫폼으로 바꿔 앱·봇 웹이 같이 쓸 예정)
app/     안드로이드 앱 초안: Jetpack Compose (Firebase로 바꿀 예정)
server/  예전 Ktor 서버(REST + MCP + 동기화). Firebase 구성에서는 쓰지 않고 구현 단계에서 정리
design/  디자인 시스템: 토큰, 컴포넌트, Storybook (화면 디자인의 기준)
docs/    기획서, API 가이드
```

### 디자인 (Storybook)

```bash
cd design && npm install && npm run storybook   # http://localhost:6006
```

## 빠르게 돌려보기

```bash
# 테스트 (Android SDK 불필요)
./gradlew :core:test :server:test
```

Firebase 프로젝트 만들기·배포 방법은 구현할 때 정리합니다(기획서 9.3).

### 안드로이드 앱

Android Studio로 열거나, Android SDK를 설치한 뒤 (`ANDROID_HOME` 또는 `local.properties`의 `sdk.dir`):

```bash
./gradlew :app:assembleDebug
```

SDK가 없는 환경에서는 `:app` 모듈이 자동으로 빠집니다.

> ⚠️ 초안 상태: `core`·`server`는 테스트를 통과했지만 `app`은 아직 빌드해 보지 않았습니다. 첫 빌드에서 자잘한 컴파일 오류가 나올 수 있습니다.

## 기술 스택

Kotlin 2.1 · Jetpack Compose (Material 3) · Firebase (Auth · Firestore · Hosting, 무료 Spark) · kotlinx.serialization · Gradle 8.14
