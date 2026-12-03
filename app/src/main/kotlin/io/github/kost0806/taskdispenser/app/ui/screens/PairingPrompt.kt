package io.github.kost0806.taskdispenser.app.ui.screens

/**
 * AI 비서에게 그대로 보낼 연결 부탁. 설정 → 기기 연결의 "AI 비서에게 보낼 말 복사"가 클립보드에 넣는다.
 * 주소·코드·이름 칸·다음에 읽을 규칙까지 한 번에 담아서, 사용자가 비서 대화창에 붙여 넣기만 하면 된다.
 * 코드는 띄어쓰기 없이 넣는다(비서가 그대로 입력하게).
 */
object PairingPrompt {
    fun build(botWebUrl: String, code: String): String {
        val base = botWebUrl.trimEnd('/')
        return """
            할 일 관리 웹 '지금 뭐해?'에 네 브라우저를 연결해 줘.
            1. $base/connect 를 열어.
            2. "연결 코드" 칸에 $code 를 넣고, "이 기기 이름" 칸에는 네 이름(예: pickle)을 넣은 뒤 "연결"을 눌러. 코드는 만든 지 5분 안에 한 번만 쓸 수 있어.
            3. 연결되면 $base/help 를 읽고, 앞으로 내 할 일은 그 규칙대로 넣어 줘. 할 일을 넣을 때는 $base/add 의 "JSON으로 한 번에 넣기"를 써. 너는 넣고 읽기만 하고, 뽑기·완료·미루기는 내가 앱에서 해.
        """.trimIndent()
    }
}
