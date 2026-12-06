package com.cyberdiviner.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class LlmServiceUrlTest {

    private val service = LlmService()

    @Test
    fun resolveOpenAiChatCompletionsUrl_handlesStandardAndMistralUrls() {
        assertEquals(
            "https://api.deepseek.com/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("https://api.deepseek.com")
        )
        assertEquals(
            "https://api.mistral.ai/v1/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("https://api.mistral.ai/v1")
        )
        assertEquals(
            "https://api.mistral.ai/v1/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("https://api.mistral.ai/v1/")
        )
        assertEquals(
            "https://api.mistral.ai/v1/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("https://api.mistral.ai")
        )
        assertEquals(
            "https://api.mistral.ai/v1/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("https://api.mistral.ai/v1/chat/completions")
        )
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            service.resolveOpenAiChatCompletionsUrl("")
        )
    }
}
