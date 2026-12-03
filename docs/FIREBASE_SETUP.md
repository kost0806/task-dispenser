# Firebase 설정 (처음 한 번)

Firebase 콘솔에서 몇 번 누르고, **파일 두 개를 넣고, 명령 하나를 돌리면** 끝납니다. 결제 계정은 만들지 않습니다(무료 Spark 요금제).

| 넣을 파일 | 어디서 | 무엇에 쓰나 |
|---|---|---|
| `web/firebase-config.json` | 4단계 (웹 앱 등록) | 봇 웹(피클이 여는 페이지) |
| `app/google-services.json` | 5단계 (Android 앱 등록) | 휴대폰 앱 |

두 파일은 `.gitignore`에 있어서 저장소에 올라가지 않습니다. 잃어버리면 콘솔에서 언제든 다시 받을 수 있습니다.

**미리 깔아 둘 것**: Node.js 20 이상, JDK 17 이상(`java -version`), Android Studio.

---

## 콘솔에서 할 일

**0. 저장소 받기**: 저장소를 내 PC에 받아 둡니다. 아래 파일 위치는 모두 저장소 폴더를 기준으로 합니다.

**1. 프로젝트 만들기**
- [ ] [Firebase 콘솔](https://console.firebase.google.com) → **프로젝트 추가**. 이름은 아무거나(예: `jigeum-mwohae`). 이 이름에서 프로젝트 ID가 정해지고, 봇 웹 주소는 `https://<프로젝트 ID>.web.app`이 됩니다.
- [ ] Google 애널리틱스는 **사용 안 함**으로 둬도 됩니다.
- [ ] 요금제는 처음 그대로 **Spark(무료)** 로 둡니다. 업그레이드하지 마세요.

**2. 로그인 방법 켜기** (빌드 → Authentication → 시작하기 → 로그인 방법)
- [ ] **Google** 사용 설정. "프로젝트 지원 이메일"에 내 구글 계정을 고르고 저장합니다. 휴대폰 앱에서 주인이 들어올 때 씁니다.
- [ ] **익명** 사용 설정. 봇 웹(피클 같은 기기)이 연결 코드로 붙을 때 씁니다.

**3. Firestore 데이터베이스 만들기** (빌드 → Firestore Database → 데이터베이스 만들기)
- [ ] 버전을 고르라고 하면 **Standard**를 고릅니다.
- [ ] 위치는 **asia-northeast3 (서울)**. 나중에 바꿀 수 없습니다.
- [ ] 보안 규칙은 **프로덕션 모드**로 시작합니다. 진짜 규칙은 6단계에서 올립니다.

**4. 웹 앱 등록 → `web/firebase-config.json`** (프로젝트 설정 ⚙ → 일반 → 내 앱 → 웹 `</>`)
- [ ] 앱 닉네임: `bot web`
- [ ] **"이 앱의 Firebase 호스팅도 설정합니다"에 체크**합니다. 봇 웹을 올릴 자리가 이때 만들어집니다.
- [ ] 화면에 나오는 `const firebaseConfig = { … };` 부분을 복사해서 `web/firebase-config.json` 파일로 저장합니다. JSON으로 바꿀 필요 없이 그대로 붙여 넣으면 됩니다. 배포 스크립트가 고쳐서 저장합니다.
- [ ] 나머지 단계(SDK 설치, CLI 설치)는 **건너뜁니다**. 저장소에 이미 들어 있습니다.

**5. Android 앱 등록 → `app/google-services.json`** (프로젝트 설정 → 일반 → 내 앱 → 앱 추가 → Android)

> 2단계에서 Google 로그인을 켠 **뒤에** 받아야 합니다. 그 전에 받은 파일에는 로그인 정보가 없습니다.

- [ ] Android 패키지 이름: `io.github.kost0806.taskdispenser` (정확히 이대로)
- [ ] 디버그 서명 인증서 **SHA-1**: 아래 명령으로 나온 `SHA1:` 값을 넣습니다. 이 값이 없으면 구글 로그인이 안 됩니다.
  ```bash
  # macOS · Linux
  keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
  # Windows (PowerShell)
  keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
  ```
  `debug.keystore`가 없으면 Android Studio에서 아무 프로젝트나 한 번 실행하면 생깁니다. Android Studio에서는 Gradle 창 → `app` → Tasks → android → `signingReport`로도 볼 수 있습니다.
- [ ] **google-services.json 다운로드** → `app/google-services.json`에 넣습니다(`app/build.gradle.kts` 옆).
- [ ] 나머지 단계(Gradle 고치기)는 **건너뜁니다**. 이미 되어 있습니다.

---

## 내 PC에서 할 일

**6. 확인하고 올리기**

```bash
node scripts/deploy.mjs --check   # 넣은 두 파일만 확인 (아무것도 바꾸지 않음)
node scripts/deploy.mjs           # 확인 → 빌드 → 보안 규칙·색인·봇 웹 배포
```

- 처음에는 Firebase 로그인 창이 브라우저에 뜹니다. 1단계에서 프로젝트를 만든 구글 계정으로 들어갑니다.
- 끝나면 봇 웹 주소가 나옵니다: `https://<프로젝트 ID>.web.app`

**7. 휴대폰 앱 실행**
- [ ] Android Studio로 저장소 폴더를 열고(Gradle 동기화가 끝날 때까지 기다림) ▶ 실행합니다.
- [ ] **Google 계정으로 계속하기**를 누릅니다. **처음 들어온 구글 계정이 주인**이 됩니다(Firestore의 `config/owner`).

**8. 피클 연결**
- [ ] 앱의 **설정 → 기기 연결 → 연결 코드 만들기**. 8자리 코드가 5분 동안 나옵니다.
- [ ] 피클에게 `https://<프로젝트 ID>.web.app/connect`를 열어 달라고 하고, 코드를 넣게 합니다. 사용법은 [봇 연동 가이드](API.md)에 있습니다.

---

## 나중에 바꿀 때

| 할 일 | 방법 |
|---|---|
| 봇 웹·보안 규칙을 고친 뒤 다시 올리기 | main 에 들어가면 GitHub Actions(`deploy-firebase.yml`)가 올립니다. 손으로는 `node scripts/deploy.mjs` |
| 주인 계정 바꾸기 | 콘솔 → Firestore → `config` → `owner` 문서를 지우고, 앱에서 새 계정으로 들어가기 |
| 다른 PC·노트북에서 앱 빌드 | 그 PC의 SHA-1도 5단계처럼 추가하고 `google-services.json`을 다시 받기 |
| 연결된 기기 끊기 | 앱의 설정 → 연결된 기기 → 연결 끊기 |

## 안 될 때

| 증상 | 원인과 해결 |
|---|---|
| 앱이 "Firebase 설정이 필요해요"만 보여 줌 | `app/google-services.json` 없이 빌드됐습니다. 파일을 넣고 Android Studio에서 Gradle 동기화 → 다시 실행 |
| 앱: "Google 로그인을 켜고 google-services.json을 다시 받아…" | 2단계 전에 받은 파일입니다. 5단계에서 다시 받아 넣기 |
| 로그인 창은 뜨는데 실패함 (개발자 오류, 코드 10) | SHA-1이 안 맞습니다. 이 PC의 `debug.keystore` SHA-1을 추가하고 파일을 다시 받기 |
| 앱: "이 계정은 주인이 아니에요" | 다른 구글 계정이 먼저 주인이 됐습니다. 위 "주인 계정 바꾸기" |
| 봇 웹이 "Firebase 설정이 필요해요"를 보여 줌 | `web/firebase-config.json` 없이 올라갔습니다. 4단계 파일을 넣고 6단계 다시 |
| 배포: `database (default) does not exist` 같은 오류 | 3단계(Firestore 만들기)를 안 했습니다 |
| 배포: Hosting 사이트를 찾을 수 없다는 오류 | 콘솔 → Hosting → 시작하기를 한 번 누르고(설명 단계는 건너뛰기) 다시 배포 |
| 배포: 권한 오류 | 다른 구글 계정으로 Firebase CLI에 로그인돼 있습니다. `firebase/node_modules/.bin/firebase login:use 내계정` |
| 봇 웹: "코드가 맞지 않거나 시간이 지났어요" | 코드는 5분, 한 번만 씁니다. 앱에서 새 코드를 만들기 |

## 무료 한도

Spark 요금제는 결제 계정이 없어서 한도를 넘으면 그날만 멈추고 요금은 나오지 않습니다. 혼자 쓰는 할 일 앱으로는 넘을 일이 거의 없습니다.

| | 하루 한도 | 이 앱에서 |
|---|---|---|
| Firestore 읽기 | 5만 회 | 앱은 열 때 한 번 다 읽고 그 뒤로는 바뀐 것만 받아 옵니다. 봇 웹은 화면을 열 때마다 할 일 수만큼 읽습니다 |
| Firestore 쓰기 | 2만 회 | 넣기·완료·뽑기마다 1~2회. 봇의 "마지막 사용"은 30분에 한 번만 씁니다 |
| Hosting 전송 | 360MB | 봇 웹 한 번 여는 데 약 0.3MB |
