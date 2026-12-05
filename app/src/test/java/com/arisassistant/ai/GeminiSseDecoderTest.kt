package com.arisassistant.ai

import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GeminiSseDecoderTest {
    @Test
    fun emitsTextChunksInOrderAndPreservesWhitespace() {
        val source = """
            event: message
            data: {"candidates":[{"content":{"parts":[{"text":"Hello "},{"text":"Aris"}]}}]}

            data: {"candidates":[{"content":{"parts":[{"text":"!"}]}}]}

            data: [DONE]

        """.trimIndent().replace("\n", "\r\n")

        val chunks = mutableListOf<String>()
        ByteArrayInputStream(source.toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse { chunks += it }

        assertEquals(listOf("Hello Aris", "!"), chunks)
    }

    @Test
    fun joinsMultipleDataLinesAndIgnoresCommentsAndMetadata() {
        val source = listOf(
            ": keep-alive",
            "retry: 1000",
            "event: message",
            "data: {\"candidates\":[",
            "data: {\"content\":{\"parts\":[{\"text\":\"안녕\"}]}}]}",
            ""
        ).joinToString("\n")

        val chunks = mutableListOf<String>()
        ByteArrayInputStream(source.toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse { chunks += it }

        assertEquals(listOf("안녕"), chunks)
    }

    @Test
    fun flushesFinalEventWhenStreamEndsWithoutBlankTerminator() {
        val source = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"끝\"}]}}]}"
        val chunks = mutableListOf<String>()

        ByteArrayInputStream(source.toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse { chunks += it }

        assertEquals(listOf("끝"), chunks)
    }

    @Test
    fun acceptsCrOnlyLineEndingsAndOptionalUtf8Bom() {
        val event = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"CR\"}]}}]}"
        val source = "\uFEFF$event\r\rdata: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"LF\"}]}}]}\r"
        val chunks = mutableListOf<String>()

        ByteArrayInputStream(source.toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse { chunks += it }

        assertEquals(listOf("CR", "LF"), chunks)
    }

    @Test
    fun acceptsLfAndCrLfWithoutCreatingEmptyEvents() {
        val first = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"one\"}]}}]}"
        val second = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"two\"}]}}]}"
        // A blank line terminates the first event. The second event is
        // intentionally flushed at EOF, so both SSE dispatch paths are covered.
        val source = "$first\r\n\r\n$second\n"
        val chunks = mutableListOf<String>()

        ByteArrayInputStream(source.toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse { chunks += it }

        assertEquals(listOf("one", "two"), chunks)
    }

    @Test(expected = IOException::class)
    fun rejectsOversizedSseLine() {
        ByteArrayInputStream("data: 123456789".toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse(maxBytes = 100, maxLineBytes = 5) { }
    }

    @Test(expected = IOException::class)
    fun rejectsOversizedSseResponse() {
        ByteArrayInputStream("x".repeat(20).toByteArray(StandardCharsets.UTF_8))
            .readGeminiSse(maxBytes = 10, maxLineBytes = 100) { }
    }
}
