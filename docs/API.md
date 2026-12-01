# 봇 연동 가이드 (API)

AI 봇이나 자동화 도구가 '지금 뭐해?' 앱에 할 일을 넣고 꺼내는 방법입니다. 전체 명세는 [`openapi.yaml`](../server/src/main/resources/openapi.yaml)에 있고, 서버를 띄우면 `GET /openapi.yaml`로도 받을 수 있습니다.

## 1. 서버 띄우기

```bash
# 고정 토큰 만들기 (로그인 화면을 못 쓰는 봇·자동화용, 선택)
openssl rand -base64 24

# 실행 (JDK 17+)
DISPENSER_PASSWORD='<12자 이상 비밀번호>' \
DISPENSER_TOKENS="tasker:<자동화용토큰>" \
DISPENSER_DATA_FILE=./data/items.json \
DISPENSER_TIMEZONE=Asia/Seoul \
PORT=8080 \
./gradlew :server:run
```

| 환경변수 | 기본값 | 설명 |
|---|---|---|
| `DISPENSER_PASSWORD` | 없음(로그인 꺼짐) | 웹·앱 로그인 비밀번호. 8자 이상, 인터넷에 열면 12자 이상 권장 |
| `DISPENSER_PUBLIC_URL` | 없음 | 외부 주소(`https://…ts.net`). https면 로그인 쿠키에 Secure를 붙인다 |
| `DISPENSER_SESSION_DAYS` | `90` | 마지막 사용 후 로그인을 유지할 일수 |
| `DISPENSER_TOKENS` | 없음 | 고정 API 토큰. `이름:토큰`을 쉼표로 구분. 이름이 항목의 `source`가 된다. 토큰은 16자 이상 |
| `DISPENSER_DATA_FILE` | `./data/items.json` | `:memory:`면 저장하지 않음 |
| `DISPENSER_TIMEZONE` | `Asia/Seoul` | 시간대 없는 시각을 해석할 기준 |
| `DISPENSER_ALLOW_QUERY_TOKEN` | `false` | 헤더를 못 넣는 클라이언트용 `?token=` 허용 |
| `PORT` | `8080` | |

배포용 실행 파일은 `./gradlew :server:installDist` → `server/build/install/server/bin/server`.
봇이 접근하려면 HTTPS로 인터넷에 열려 있어야 합니다(기획서 9.3 참고).

## 2. 공통 규칙

- 인증: `Authorization: Bearer <토큰>` (고정 토큰 또는 `POST /v1/auth/login`으로 받은 토큰), 또는 브라우저 로그인 쿠키
- 필드명은 `snake_case`, 본문은 JSON(UTF-8)
- 시각: **시간대 포함 ISO-8601** (`2026-12-05T18:00:00+09:00`). 날짜만(`2026-12-05`) 보내면 마감은 그날 23:59, 일정은 09:00으로 본다. "내일 오후 3시" 같은 자연어는 받지 않는다(봇이 계산해서 보낼 것).
- 종류: `task`(마감·일정이 있는 일) / `should_do`(기한 없는 다짐)
- 우선순위: `1` 언젠가 · `2` 낮음 · `3` 보통(기본) · `4` 높음 · `5` 최우선. **숫자가 클수록 중요**
- 오류: `400 {"error":"validation_error","message":"due_at: 시각 형식을 이해하지 못했어요 …"}` — `message`는 사람이 읽을 수 있는 한국어
- 중복 방지: 생성할 때 `id`를 같이 보내면 같은 요청을 재시도해도 한 번만 만들어진다(이미 있으면 `200`)

## 3. REST 예시

```bash
BASE=https://dispenser.example.com
AUTH="Authorization: Bearer $PICKLE_TOKEN"

# 할 일 추가 (마감)
curl -X POST $BASE/v1/items -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"title":"분기 보고서 제출","priority":4,"due_at":"2026-12-05T18:00:00+09:00"}'

# 일정 추가 (이 시각에 할 일)
curl -X POST $BASE/v1/items -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"title":"치과","scheduled_at":"2026-12-08T14:00:00+09:00","estimated_minutes":60}'

# 해야하는데 추가
curl -X POST $BASE/v1/items -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"title":"운동하기","kind":"should_do"}'

# 말 그대로 던지기 (자동 분류, needs_review=true)
curl -X POST $BASE/v1/inbox -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"text":"아 운동해야 하는데"}'

# 지금 할 일 (상위 3개)
curl "$BASE/v1/next?count=3" -H "$AUTH"

# 완료 / 해야하는데 "했다!"
curl -X POST $BASE/v1/items/<id>/complete -H "$AUTH"

# 해야하는데를 아예 끝내기
curl -X POST $BASE/v1/items/<id>/complete -H "$AUTH" -H 'Content-Type: application/json' -d '{"final":true}'

# 미루기
curl -X POST $BASE/v1/items/<id>/snooze -H "$AUTH" -H 'Content-Type: application/json' -d '{"minutes":120}'

# 수정 (마감 지우고 우선순위 올리기)
curl -X PATCH $BASE/v1/items/<id> -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"priority":5,"clear":["due_at"]}'
```

`GET /v1/next` 응답:

```json
{
  "items": [
    {
      "item": { "id": "…", "kind": "task", "title": "분기 보고서 제출", "priority": 4, "due_at": "2026-12-05T18:00:00+09:00", "…": "…" },
      "score": 185,
      "reasons": ["우선순위 높음 (+75)", "마감까지 3시간 (+110)"],
      "explanation": "우선순위 높음 (+75) · 마감까지 3시간 (+110)"
    }
  ],
  "upcoming": [],
  "generated_at": "2026-12-05T15:00:00+09:00",
  "message": "지금 할 일: [할 일·높음] 분기 보고서 제출 · 마감 12/5 18:00"
}
```

`message`는 봇이 사용자에게 그대로 말해도 됩니다.

## 4. MCP

MCP를 지원하는 에이전트는 엔드포인트 하나만 등록하면 됩니다.

- URL: `https://<서버>/mcp` (Streamable HTTP, 요청마다 JSON 응답 하나. SSE 스트림 없음)
- 인증: `Authorization: Bearer <토큰>` 헤더. 헤더를 못 넣는 클라이언트는 서버에서 `DISPENSER_ALLOW_QUERY_TOKEN=true`를 켜고 `https://<서버>/mcp?token=<토큰>`
- `initialize` 응답의 `instructions`에 봇이 지켜야 할 규칙(시간 형식, 도구 고르는 법)이 들어 있습니다

| 도구 | 하는 일 | 주요 인자 |
|---|---|---|
| `add_task` | 마감/일정이 있는 할 일 추가 | `title`*, `priority`, `due_at`, `scheduled_at`, `estimated_minutes`, `note`, `id` |
| `add_should_do` | 해야하는데 추가 | `title`*, `priority`, `note`, `id` |
| `capture` | 말 그대로 던지기(자동 분류) | `text`* |
| `get_next` | 지금 할 일 (나올 순서) | `count` |
| `list_items` | 목록 | `kind`, `status`(open/done/dropped/all), `limit` |
| `complete_item` | 완료 / 해야하는데 "했다" | `id`*, `final` |
| `snooze_item` | 미루기 | `id`*, `minutes` 또는 `until` |
| `update_item` | 수정 | `id`*, 바꿀 필드들, `clear` |
| `delete_item` | 삭제 (잘못 넣은 것) | `id`* |

등록 예시 (Claude Code):

```bash
claude mcp add --transport http task-dispenser https://<서버>/mcp \
  --header "Authorization: Bearer <토큰>"
```

직접 호출해 보기:

```bash
curl -X POST $BASE/mcp -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"get_next","arguments":{"count":2}}}'
```

## 5. 피클에 붙이기 (연결 코드)

> 디자인 확정 후 구현 예정. 지금 서버 코드는 비밀번호 로그인(`/login`)으로 동작한다.

피클은 브라우저를 다루는 에이전트라서, 비밀번호 대신 앱에서 만든 연결 코드로 붙인다. 웹 화면은 AI 비서 전용이라 애니메이션·그림 없이 평범한 폼(라디오·날짜 칸)과 표만 있다.

1. 서버를 Tailscale Funnel로 인터넷에 연다(기획서 9.3). 피클은 tailnet 안 주소에는 못 들어온다.
2. 휴대폰 앱에서 **설정 → 기기 연결 → 연결 코드 만들기** (6자리, 5분, 한 번만).
3. 피클에게: "`https://<서버>/connect?device=pickle` 열어줘." 열린 화면에 코드를 넣는다.
4. 피클의 브라우저가 연결된다. 90일 동안 안 쓸 때까지 유지되고, 쓸 때마다 연장된다.
5. 이후 피클에게 줄 지시문 예시:

```text
할 일 관리는 https://<서버> 를 쓴다(이미 연결돼 있음). 처음이면 /help 를 읽어라.
- "뭐 해야 돼?"라고 물으면 첫 화면 "지금 할 일"의 제목과 마감을 읽어 준다. "아직 뽑지 않았어요"면 "뽑기"를 누른다
- 마감이나 시각이 있는 일은 /add 에서 종류 '할 일'로 넣고, 일정·마감 칸을 채운다
- "~해야 하는데"처럼 기한 없는 다짐은 /add 에서 종류 '해야하는데'로 넣는다
- 애매하면 첫 화면의 '한 줄로 넣기'에 내가 한 말을 그대로 넣는다
- 우선순위는 1~5 라디오(클수록 중요). 내가 "급해"라고 하면 5 최우선, 말이 없으면 3 보통
```

피클이 넣은 항목에는 `pickle` 표시가 붙고, "연결된 기기"에서 피클만 연결을 끊을 수 있다.

HTTP 호출을 하는 봇은 같은 코드를 `POST /v1/auth/pair {"code":"482913","device":"bot"}` 로 보내 Bearer 토큰을 받는다(예정). MCP를 지원하는 봇은 4절(MCP)을 쓰면 된다.

## 6. 폰 안에서 넣기 (서버 없이도 동작)

**공유하기**: 아무 앱에서 텍스트를 공유 → "이거 할래!". `~해야 하는데`가 들어 있으면 해야하는데로, `급`/`긴급`/`!!`가 있으면 최우선(5), `언젠가`/`나중에`가 있으면 언젠가(1)로 들어갑니다.

**인텐트 액션** (Tasker, 단축어, 온디바이스 에이전트):

```bash
adb shell am start -a io.github.kost0806.taskdispenser.action.ADD_ITEM \
  --es title "보고서 제출" --es kind task --ei priority 2 \
  --es due_at 2026-12-05T18:00:00+09:00 --es source tasker
```

| extra | 타입 | 설명 |
|---|---|---|
| `title` | String | 없으면 `text`를 자동 분류 |
| `text` | String | 말 그대로 |
| `kind` | String | `task` / `should_do` |
| `priority` | Int | 1~5 (클수록 중요) |
| `due_at`, `scheduled_at` | String | ISO-8601 또는 YYYY-MM-DD |
| `note` | String | |
| `estimated_minutes` | Int | |
| `source` | String | 기본 `intent` |

## 7. 앱 동기화 (참고)

앱 전용입니다. 봇은 쓸 일이 없습니다.

- `GET /v1/sync?since=<cursor>` → `{ "items": [...], "cursor": 42 }` (삭제된 항목 포함)
- `POST /v1/sync {"items":[...]}` → `updated_at`이 더 최신인 것만 반영(Last-Write-Wins)
