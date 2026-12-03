package io.github.kost0806.taskdispenser.app.ui.screens

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PairingPromptTest {
    private val prompt = PairingPrompt.build("https://td-demo.web.app/", "48291374")

    @Test
    fun `prompt carries the connect address and the unspaced code`() {
        assertTrue("https://td-demo.web.app/connect 를 열어" in prompt)
        assertTrue("48291374" in prompt)
        assertFalse("4829 1374" in prompt)
        assertFalse(".app//" in prompt)
    }

    @Test
    fun `prompt points the assistant to the rules and the json form`() {
        assertTrue("https://td-demo.web.app/help" in prompt)
        assertTrue("https://td-demo.web.app/add" in prompt)
        assertTrue("JSON으로 한 번에 넣기" in prompt)
        assertTrue("5분" in prompt)
        assertTrue("뽑기·완료·미루기는 내가 앱에서 해" in prompt)
    }

    @Test
    fun `prompt has no leading indentation`() {
        assertTrue(prompt.lines().none { it.startsWith(" ") })
    }
}
