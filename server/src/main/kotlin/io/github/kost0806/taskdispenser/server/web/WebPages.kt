package io.github.kost0806.taskdispenser.server.web

import io.github.kost0806.taskdispenser.core.dispense.ScoredItem
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.server.DispenserService
import io.github.kost0806.taskdispenser.server.auth.DispenserPrincipal
import io.github.kost0806.taskdispenser.server.auth.SessionRecord
import io.ktor.http.encodeURLPathPart
import kotlinx.html.ButtonType
import kotlinx.html.DIV
import kotlinx.html.FORM
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.li
import kotlinx.html.meta
import kotlinx.html.nav
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.textArea
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 화면 공통 정보. */
internal class PageContext(
    val principal: DispenserPrincipal?,
    val zone: ZoneId,
    val now: Instant,
    val notice: String? = null,
    val error: String? = null,
) {
    val csrf: String get() = principal?.session?.csrf.orEmpty()
}

/** 추가/수정 폼의 입력값 (검증 실패 시 그대로 다시 보여주기 위해 문자열로 보관). */
internal data class ItemForm(
    val kind: ItemKind = ItemKind.TASK,
    val title: String = "",
    val priority: Int = Priority.DEFAULT.level,
    val scheduledAt: String = "",
    val dueAt: String = "",
    val estimatedMinutes: String = "",
    val note: String = "",
) {
    companion object {
        private val LOCAL_INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

        fun from(item: Item, zone: ZoneId) = ItemForm(
            kind = item.kind,
            title = item.title,
            priority = item.priority.level,
            scheduledAt = item.scheduledAt?.let { LOCAL_INPUT.format(it.atZone(zone)) }.orEmpty(),
            dueAt = item.dueAt?.let { LOCAL_INPUT.format(it.atZone(zone)) }.orEmpty(),
            estimatedMinutes = item.estimatedMinutes?.toString().orEmpty(),
            note = item.note.orEmpty(),
        )
    }
}

private data class NavLink(val href: String, val label: String, val key: String)

private val NAV = listOf(
    NavLink("/", "지금 할 일", "home"),
    NavLink("/add", "넣기", "add"),
    NavLink("/items", "목록", "items"),
    NavLink("/settings", "기기·설정", "settings"),
    NavLink("/help", "도움말", "help"),
)

internal fun itemPath(id: String) = "/items/${id.encodeURLPathPart()}"

internal fun HTML.layout(title: String, active: String?, ctx: PageContext, content: DIV.() -> Unit) {
    attributes["lang"] = "ko"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "robots", content = "noindex, nofollow")
        title { +"$title · 지금 뭐해?" }
        style { unsafe { raw(WebAssets.CSS) } }
    }
    body {
        if (ctx.principal != null) {
            header(classes = "top") {
                nav {
                    attributes["aria-label"] = "메뉴"
                    NAV.forEach { link ->
                        a(href = link.href, classes = if (link.key == active) "on" else null) { +link.label }
                    }
                }
            }
        }
        div(classes = "wrap") {
            ctx.notice?.let { div(classes = "notice") { attributes["role"] = "status"; +it } }
            ctx.error?.let { div(classes = "error") { attributes["role"] = "alert"; +it } }
            content()
        }
    }
}

private fun FORM.csrf(ctx: PageContext) {
    input(type = InputType.hidden, name = "_csrf") { value = ctx.csrf }
}

private fun FORM.back(path: String) {
    input(type = InputType.hidden, name = "back") { value = path }
}

/** 버튼 하나짜리 POST 폼. */
private fun FlowContent.postButton(
    ctx: PageContext,
    action: String,
    label: String,
    back: String,
    classes: String? = null,
    fields: Map<String, String> = emptyMap(),
) {
    form(action = action, method = FormMethod.post, classes = "inline") {
        csrf(ctx)
        back(back)
        fields.forEach { (k, v) -> input(type = InputType.hidden, name = k) { value = v } }
        button(type = ButtonType.submit, classes = classes) { +label }
    }
}

private fun FlowContent.priorityTag(p: Priority) {
    span(classes = "tag lv${p.level}") { +"${p.label}(${p.level})" }
}

// ---------------------------------------------------------------- 로그인

internal fun HTML.loginPage(ctx: PageContext, device: String, next: String, enabled: Boolean, keepDays: Long) =
    layout("로그인", null, ctx) {
        div(classes = "login card") {
            h1 { +"지금 뭐해? 로그인" }
            if (!enabled) {
                p(classes = "error") { +"서버에 비밀번호(DISPENSER_PASSWORD)가 설정되지 않아 로그인할 수 없어요." }
            }
            form(action = "/login", method = FormMethod.post) {
                input(type = InputType.hidden, name = "next") { value = next }
                div(classes = "field") {
                    label { htmlFor = "password"; +"비밀번호" }
                    input(type = InputType.password, name = "password") {
                        id = "password"
                        required = true
                        attributes["autocomplete"] = "current-password"
                        attributes["autofocus"] = "autofocus"
                    }
                }
                div(classes = "field") {
                    label { htmlFor = "device"; +"이 기기 이름" }
                    input(type = InputType.text, name = "device") {
                        id = "device"
                        value = device
                        attributes["maxlength"] = "30"
                        placeholder = "예: pickle, 내 노트북"
                    }
                    div(classes = "hint") { +"이 기기에서 넣은 할 일에 이 이름이 표시돼요. 로그인은 ${keepDays}일 동안 안 쓸 때까지 유지돼요." }
                }
                button(type = ButtonType.submit, classes = "primary") {
                    id = "login-submit"
                    +"로그인"
                }
            }
        }
    }

// ---------------------------------------------------------------- 지금 할 일

internal fun HTML.homePage(ctx: PageContext, snap: DispenserService.Snapshot) = layout("지금 할 일", "home", ctx) {
    h1 { +"지금 할 일" }
    if (snap.reviewCount > 0) {
        div(classes = "notice") {
            +"🤖 봇이나 공유로 들어와서 확인이 필요한 항목이 ${snap.reviewCount}개 있어요. "
            a(href = "/items") { +"목록에서 보기" }
        }
    }

    val current = snap.ranked.firstOrNull()
    if (current == null) {
        div(classes = "card") {
            attributes["id"] = "now"
            p { +"지금 할 일이 없어요 🎉" }
            snap.upcoming.firstOrNull()?.let { p(classes = "meta") { +"다음 일정: ${it.title} (${HumanFormat.dateTime(it.scheduledAt!!, ctx.zone, ctx.now)})" } }
        }
    } else {
        nowCard(ctx, current)
    }

    form(action = "/capture", method = FormMethod.post, classes = "capture") {
        csrf(ctx)
        label {
            htmlFor = "capture-text"
            attributes["style"] = "position:absolute;left:-9999px"
            +"한 줄로 넣기"
        }
        input(type = InputType.text, name = "text") {
            id = "capture-text"
            placeholder = "한 줄로 넣기: 예) 아 운동해야 하는데"
            required = true
        }
        button(type = ButtonType.submit) { +"넣기" }
    }

    if (snap.ranked.size > 1) {
        h2 { +"그 다음" }
        ol(classes = "items") {
            snap.ranked.drop(1).forEach { s ->
                li {
                    div(classes = "body") {
                        a(href = "${itemPath(s.item.id)}/edit", classes = "name") { +s.item.title }
                        div(classes = "meta") { priorityTag(s.item.priority); +" · ${HumanFormat.meta(s.item, ctx.zone, ctx.now)}" }
                    }
                    span(classes = "score") { +"${s.scoreInt}점" }
                }
            }
        }
    }
    if (snap.upcoming.isNotEmpty()) {
        h2 { +"다가오는 일정" }
        ul(classes = "items") {
            snap.upcoming.forEach { item ->
                li {
                    div(classes = "body") {
                        a(href = "${itemPath(item.id)}/edit", classes = "name") { +item.title }
                        div(classes = "meta") { +HumanFormat.meta(item, ctx.zone, ctx.now) }
                    }
                }
            }
        }
    }
}

private fun DIV.nowCard(ctx: PageContext, scored: ScoredItem) {
    val item = scored.item
    val isShouldDo = item.kind == ItemKind.SHOULD_DO
    div(classes = "card now") {
        attributes["id"] = "now"
        div {
            span(classes = "tag") { +HumanFormat.kind(item.kind) }
            +" · "
            priorityTag(item.priority)
        }
        div(classes = "title") {
            attributes["id"] = "now-title"
            +item.title
        }
        val meta = HumanFormat.meta(item, ctx.zone, ctx.now)
        if (meta.isNotEmpty()) div(classes = "meta") { +meta }
        item.note?.let { div(classes = "meta") { +it } }
        div(classes = "why") { +"왜 지금? ${scored.explain()}" }

        div(classes = "actions") {
            postButton(ctx, "${itemPath(item.id)}/complete", if (isShouldDo) "✓ 했다!" else "✓ 완료", "/", "primary")
            SnoozePreset.entries.forEach { preset ->
                postButton(ctx, "${itemPath(item.id)}/snooze", "⏰ ${preset.label}", "/", fields = mapOf("preset" to preset.key))
            }
        }
        div(classes = "actions") {
            a(href = "${itemPath(item.id)}/edit", classes = "btn") { +"수정" }
            if (isShouldDo) postButton(ctx, "${itemPath(item.id)}/drop", "이제 안 해도 돼(그만두기)", "/", "link")
        }
    }
}

// ---------------------------------------------------------------- 추가/수정

internal fun HTML.itemFormPage(ctx: PageContext, form: ItemForm, editingId: String?, needsReview: Boolean) =
    layout(if (editingId == null) "넣기" else "수정", if (editingId == null) "add" else null, ctx) {
        h1 { +(if (editingId == null) "새로 넣기" else "수정하기") }
        if (needsReview) div(classes = "notice") { +"🆕 봇/공유로 들어온 항목이에요. 확인하고 저장하면 표시가 사라져요." }

        form(action = if (editingId == null) "/add" else "${itemPath(editingId)}/edit", method = FormMethod.post) {
            attributes["id"] = "item-form"
            csrf(ctx)

            div(classes = "field") {
                div(classes = "label") { +"종류" }
                div(classes = "choice") {
                    label {
                        input(type = InputType.radio, name = "kind") {
                            id = "kind-task"
                            value = "task"
                            checked = form.kind == ItemKind.TASK
                        }
                        +"할 일 (일정·마감 있음)"
                    }
                    label {
                        input(type = InputType.radio, name = "kind") {
                            id = "kind-should-do"
                            value = "should_do"
                            checked = form.kind == ItemKind.SHOULD_DO
                        }
                        +"해야하는데 (기한 없는 다짐)"
                    }
                }
            }

            div(classes = "field") {
                label { htmlFor = "title"; +"제목" }
                input(type = InputType.text, name = "title") {
                    id = "title"
                    value = form.title
                    required = true
                    attributes["maxlength"] = Item.MAX_TITLE_LENGTH.toString()
                    placeholder = "예: 분기 보고서 제출 / 운동해야 하는데"
                }
            }

            prioritySlider(form.priority)

            div(classes = "row") {
                div(classes = "field") {
                    label { htmlFor = "scheduled_at"; +"일정 (이 시각에 시작)" }
                    input(type = InputType.dateTimeLocal, name = "scheduled_at") {
                        id = "scheduled_at"
                        value = form.scheduledAt
                    }
                }
                div(classes = "field") {
                    label { htmlFor = "due_at"; +"마감" }
                    input(type = InputType.dateTimeLocal, name = "due_at") {
                        id = "due_at"
                        value = form.dueAt
                    }
                }
            }
            div(classes = "hint") { +"일정·마감은 비워둬도 돼요. 해야하는데는 보통 비워둡니다." }

            div(classes = "field") {
                label { htmlFor = "estimated_minutes"; +"예상 소요 시간(분)" }
                input(type = InputType.number, name = "estimated_minutes") {
                    id = "estimated_minutes"
                    value = form.estimatedMinutes
                    attributes["min"] = "1"
                    attributes["max"] = "1440"
                }
            }

            div(classes = "field") {
                label { htmlFor = "note"; +"메모" }
                textArea {
                    id = "note"
                    name = "note"
                    +form.note
                }
            }

            button(type = ButtonType.submit, classes = "primary") {
                id = "save"
                +"저장"
            }
        }

        if (editingId != null) {
            div(classes = "actions") {
                postButton(ctx, "${itemPath(editingId)}/delete", "삭제", "/items", "danger")
            }
        }
        script { unsafe { raw(WebAssets.PRIORITY_JS) } }
    }

/** 5단계 우선순위 슬라이더. 아래 눈금 버튼을 눌러도 된다(브라우저 에이전트가 쓰기 쉽게). */
private fun FORM.prioritySlider(level: Int) {
    val current = Priority.entries.firstOrNull { it.level == level } ?: Priority.DEFAULT
    div(classes = "field") {
        label {
            htmlFor = "priority"
            +"우선순위"
            span(classes = "prio-value lv${current.level}") {
                attributes["id"] = "priority-label"
                +"${current.label} (${current.level})"
            }
        }
        input(type = InputType.range, name = "priority") {
            id = "priority"
            value = current.level.toString()
            attributes["min"] = Priority.MIN_LEVEL.toString()
            attributes["max"] = Priority.MAX_LEVEL.toString()
            attributes["step"] = "1"
            attributes["oninput"] = "tdPrio(this.value)"
            attributes["aria-valuetext"] = current.label
        }
        div(classes = "ticks") {
            Priority.entries.forEach { p ->
                button(type = ButtonType.button, classes = if (p == current) "on" else null) {
                    attributes["data-level"] = p.level.toString()
                    attributes["onclick"] = "tdPrio(${p.level}, true)"
                    attributes["aria-label"] = "우선순위를 ${p.label}(${p.level})로 설정"
                    +p.label
                }
            }
        }
        div(classes = "hint") { +"오른쪽일수록 중요해요. 1 언젠가 · 2 낮음 · 3 보통 · 4 높음 · 5 최우선" }
    }
}

// ---------------------------------------------------------------- 목록

internal enum class ListTab(val key: String, val label: String) {
    TASKS("task", "할 일"),
    SHOULD_DO("should_do", "해야하는데"),
    FINISHED("done", "끝낸 것"),
    ;

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: TASKS
    }
}

internal fun HTML.listPage(ctx: PageContext, tab: ListTab, items: List<Item>) = layout("목록", "items", ctx) {
    h1 { +"목록" }
    div(classes = "tabs") {
        ListTab.entries.forEach { t -> a(href = "/items?tab=${t.key}", classes = if (t == tab) "on" else null) { +t.label } }
    }
    if (items.isEmpty()) {
        p(classes = "meta") {
            +when (tab) {
                ListTab.TASKS -> "할 일이 없어요."
                ListTab.SHOULD_DO -> "'아 ○○해야 하는데' 싶은 걸 적어두면, 오래 안 할수록 점점 앞으로 나와요."
                ListTab.FINISHED -> "아직 끝낸 게 없어요."
            }
        }
    }
    val back = "/items?tab=${tab.key}"
    ul(classes = "items") {
        items.forEach { item ->
            li(classes = if (item.status != ItemStatus.OPEN) "finished" else null) {
                div(classes = "body") {
                    a(href = "${itemPath(item.id)}/edit", classes = "name") {
                        if (item.needsReview) +"🆕 "
                        +item.title
                    }
                    div(classes = "meta") {
                        priorityTag(item.priority)
                        val meta = HumanFormat.meta(item, ctx.zone, ctx.now)
                        if (meta.isNotEmpty()) +" · $meta"
                        if (item.status == ItemStatus.DROPPED) +" · 그만둠"
                    }
                }
                if (item.status == ItemStatus.OPEN) {
                    postButton(ctx, "${itemPath(item.id)}/complete", if (item.kind == ItemKind.SHOULD_DO) "했다" else "완료", back)
                } else {
                    postButton(ctx, "${itemPath(item.id)}/reopen", "되살리기", back)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 기기·설정

internal fun HTML.settingsPage(ctx: PageContext, sessions: List<SessionRecord>, tokenNames: Collection<String>) =
    layout("기기·설정", "settings", ctx) {
        h1 { +"로그인된 기기" }
        p(classes = "meta") { +"피클처럼 한 번 로그인한 기기는 계속 쓸 수 있어요. 마지막으로 쓴 뒤 오래 지나면 자동으로 로그아웃돼요." }
        ul(classes = "items") {
            sessions.forEach { s ->
                li {
                    div(classes = "body") {
                        span(classes = "name") {
                            +s.label
                            if (s.id == ctx.principal?.session?.id) +" (지금 이 기기)"
                        }
                        div(classes = "meta") {
                            +"${if (s.kind == "api") "앱" else "웹"} · 마지막 사용 ${HumanFormat.dateTime(Instant.ofEpochMilli(s.lastSeenAt), ctx.zone, ctx.now)}"
                            +" · 로그인 ${HumanFormat.dateTime(Instant.ofEpochMilli(s.createdAt), ctx.zone, ctx.now)}"
                        }
                    }
                    postButton(ctx, "/settings/sessions/${s.id.encodeURLPathPart()}/revoke", "로그아웃", "/settings", "danger")
                }
            }
        }
        if (tokenNames.isNotEmpty()) {
            h2 { +"고정 API 토큰" }
            p(classes = "meta") { +"서버 설정(DISPENSER_TOKENS)으로 등록된 토큰: ${tokenNames.joinToString(", ")}" }
        }
        h2 { +"이 기기" }
        postButton(ctx, "/logout", "이 기기에서 로그아웃", "/login")
    }

// ---------------------------------------------------------------- 도움말 (사람 + 브라우저 에이전트용)

internal fun HTML.helpPage(ctx: PageContext, baseUrl: String) = layout("도움말", "help", ctx) {
    h1 { +"사용법 (AI 비서용 안내 포함)" }
    p { +"이 페이지는 사람과 피클 같은 AI 비서가 이 앱(지금 뭐해?)을 쓰는 방법을 설명합니다. 이 브라우저는 이미 로그인되어 있어서 아래 페이지를 바로 쓸 수 있어요." }

    h2 { +"페이지" }
    ul {
        li { a(href = "/") { +"$baseUrl/" }; +" — 지금 할 일. 맨 위 카드(id=now)가 지금 할 일이고, 완료·미루기 버튼이 있어요." }
        li { a(href = "/add") { +"$baseUrl/add" }; +" — 새로 넣기. 종류, 제목, 우선순위 슬라이더(아래 '언젠가/낮음/보통/높음/최우선' 버튼으로도 선택), 일정·마감, 예상 시간, 메모." }
        li { a(href = "/items") { +"$baseUrl/items" }; +" — 목록. ?tab=task / should_do / done" }
        li { +"지금 할 일 화면의 '한 줄로 넣기' 칸 — 들은 말을 그대로 넣으면 자동으로 분류해요(예: '아 운동해야 하는데' → 해야하는데)." }
    }

    h2 { +"규칙" }
    ul {
        li { +"할 일: 일정(이 시각에 시작)이나 마감이 있는 구체적인 일. 해야하는데: '운동해야 하는데' 같은 기한 없는 다짐." }
        li { +"우선순위는 1~5, 숫자가 클수록 중요: 1 언젠가 · 2 낮음 · 3 보통(기본) · 4 높음 · 5 최우선." }
        li { +"'내일 오후 3시' 같은 말은 날짜·시간 칸에 실제 날짜로 바꿔 넣어 주세요. 시간대는 ${ctx.zone.id}." }
        li { +"해야하는데의 '했다!'는 기록만 남기고 목록에 계속 남아요. 아예 그만두려면 '그만두기'." }
    }

    h2 { +"JSON으로 쓰기 (같은 로그인으로 동작)" }
    ul {
        li { code { +"GET /v1/next?count=3" }; +" — 지금 할 일 순서 (message 필드를 그대로 읽어주면 됨)" }
        li { code { +"GET /v1/items" }; +" — 열린 항목 목록" }
        li { code { +"POST /v1/items" }; +" — JSON으로 추가. 형식은 "; a(href = "/openapi.yaml") { +"/openapi.yaml" } }
    }
}

internal fun HTML.messagePage(ctx: PageContext, title: String, message: String) = layout(title, null, ctx) {
    h1 { +title }
    p { +message }
    p { a(href = "/") { +"지금 할 일로 돌아가기" } }
}
