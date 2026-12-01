# 지금 뭐해? (task-dispenser)

목록 대신 **"지금 할 일 하나"를 뽑아주는** 개인용 할 일 안드로이드 앱입니다.

- **할 일**: 일정·마감·우선순위가 있는 일. 점수순으로 하나씩 나옵니다.
- **해야하는데**: "아 운동해야 하는데" 같은 기한 없는 다짐. 오래 안 하면 점점 앞으로 나옵니다.
- **AI 봇 연동**: 피클 같은 봇이 REST API나 MCP로 할 일을 넣고 "다음 할 일"을 꺼낼 수 있습니다.

📄 [기획서](docs/PLANNING.md) · 🤖 [봇 연동 가이드](docs/API.md) · 🎨 [디자인 시스템](design/README.md)

## 구조

```
core/    순수 Kotlin: 데이터 모델, 순서 정하기 알고리즘, 자연어 분류, API DTO (앱·서버 공용)
server/  Ktor 서버: 봇용 REST + MCP(/mcp) + 앱 동기화(/v1/sync)
app/     안드로이드 앱: Jetpack Compose, Room, WorkManager
design/  디자인 시스템: 토큰, 컴포넌트, Storybook (화면 디자인의 기준)
docs/    기획서, API 가이드
```

### 디자인 (Storybook)

```bash
cd design && npm install && npm run storybook   # http://localhost:6006
```

## 빠르게 돌려보기

```bash
# 테스트 (core + server, Android SDK 불필요)
./gradlew :core:test :server:test

# 서버 실행 (브라우저·앱은 비밀번호로 로그인, 봇·자동화는 고정 토큰)
DISPENSER_PASSWORD='12자 이상 비밀번호' DISPENSER_TOKENS="pickle:$(openssl rand -hex 16)" ./gradlew :server:run
# → http://localhost:8080/login 에서 로그인

# 봇처럼 넣어보기
curl -X POST localhost:8080/v1/inbox -H "Authorization: Bearer <pickle 토큰>" \
  -H 'Content-Type: application/json' -d '{"text":"아 운동해야 하는데"}'
curl localhost:8080/v1/next -H "Authorization: Bearer <pickle 토큰>"
```

### 안드로이드 앱

Android Studio로 열거나, Android SDK를 설치한 뒤 (`ANDROID_HOME` 또는 `local.properties`의 `sdk.dir`):

```bash
./gradlew :app:assembleDebug
```

SDK가 없는 환경에서는 `:app` 모듈이 자동으로 빠지므로 서버만 빌드·배포할 수 있습니다.

> ⚠️ 초안 상태: `core`·`server`는 테스트를 통과했지만 `app`은 아직 빌드해 보지 않았습니다. 첫 빌드에서 자잘한 컴파일 오류가 나올 수 있습니다.

## 기술 스택

Kotlin 2.1 · Jetpack Compose (Material 3) · Room · WorkManager · Ktor 3 · kotlinx.serialization · Gradle 8.14
