# 지금 뭐해? (task-dispenser)

목록 대신 **"지금 할 일 하나"를 뽑아 주는** 개인용 할 일 안드로이드 앱입니다. 가챠 기계에서 캡슐을 뽑듯 점수가 비슷한 후보 중 하나가 나옵니다.

- **할 일**: 일정·마감·우선순위가 있는 일. 점수가 높을수록 잘 나옵니다.
- **해야하는데**: "아 운동해야 하는데" 같은 기한 없는 다짐. 오래 안 하면 점점 앞으로 나옵니다.
- **AI 비서 연동**: 피클 같은 브라우저 AI 비서가 비서 전용 웹으로 할 일을 넣고 앱에서 뽑힌 "지금 할 일"을 읽어 줍니다. 뽑기·완료·미루기는 앱에서만 합니다. 앱에서 만든 8자리 코드로 연결합니다.
- **백엔드**: Firebase 무료(Spark) 구성만 씁니다. Firestore·Auth·Hosting만 쓰고, 결제 계정과 서버 코드는 없습니다.

📄 [기획서](docs/PLANNING.md) · 🔥 [Firebase 설정](docs/FIREBASE_SETUP.md) · 🤖 [봇 연동 가이드](docs/API.md) · 🧭 [디자인 대원칙](DESIGN.md) · 🎨 [디자인 시스템](design/README.md)

## 시작하기

1. [Firebase 설정](docs/FIREBASE_SETUP.md)대로 콘솔에서 프로젝트를 만들고 파일 두 개(`web/firebase-config.json`, `app/google-services.json`)를 넣습니다.
2. `node scripts/deploy.mjs`: 보안 규칙과 봇 웹을 올립니다.
3. Android Studio에서 앱을 실행하고 구글 계정으로 들어갑니다. 처음 들어온 계정이 주인이 됩니다.

## 구조

```
core/      Kotlin Multiplatform(JVM + JS): 데이터 모델, 점수·뽑기, 한 줄 분류, 시각 표시, Firestore 문서 모양
app/       안드로이드 앱: Jetpack Compose, Google 로그인, Firestore (core-jvm 사용)
web/       봇 웹: Vite + Firebase JS SDK, Firebase Hosting (core-js 사용)
firebase/  Firestore 보안 규칙·색인, 규칙 테스트, 봇 웹 끝까지 테스트
design/    디자인 시스템: 토큰, 컴포넌트, Storybook (화면 디자인의 기준)
scripts/   deploy.mjs: 설정 파일 확인 → 빌드 → 배포
docs/      기획서, Firebase 설정, 봇 연동 가이드
```

앱과 봇 웹은 같은 `core`를 씁니다. 그래서 점수, 뽑기 확률, 다시 뽑기 횟수, 한 줄 분류가 어디서나 똑같습니다. 서버가 없으므로 권한 확인은 `firebase/firestore.rules`가 합니다.

## 테스트

```bash
./gradlew :core:allTests                          # core: JVM + Node (Android SDK 불필요)
cd firebase && npm ci && npm test                 # 보안 규칙 (Firestore 에뮬레이터, JDK 필요)
cd web && npm ci && npm run build:emulator \
  && cd ../firebase && npm run test:web           # 봇 웹 끝까지 (에뮬레이터 + Playwright)
```

### 디자인 (Storybook)

```bash
cd design && npm install && npm run storybook     # http://localhost:6006
npm run tokens                                    # tokens.json → CSS · Compose(DesignTokens.kt, TdIcons.kt)
```

### 안드로이드 앱

Android Studio로 저장소 폴더를 열고 실행합니다. 명령줄에서는 Android SDK(`ANDROID_HOME` 또는 `local.properties`의 `sdk.dir`)가 있을 때:

```bash
./gradlew :app:assembleDebug
```

SDK가 없는 환경에서는 `:app` 모듈이 자동으로 빠집니다. `app/google-services.json` 없이 빌드하면 앱은 "Firebase 설정이 필요해요" 화면만 보여 줍니다.

## 기술 스택

Kotlin 2.1 (Multiplatform) · Jetpack Compose (Material 3) · Credential Manager · Firebase (Auth · Firestore · Hosting, 무료 Spark) · Vite · kotlinx.serialization · kotlinx-datetime · Gradle 8.14
