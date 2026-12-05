package com.arisassistant.ai

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets

internal const val MAX_GEMINI_STREAM_BYTES = 512 * 1024
internal const val MAX_GEMINI_SSE_LINE_BYTES = 64 * 1024

/**
 * Decodes the data fields in Gemini's GenerateContentResponse SSE events.
 * Comments and non-data fields are ignored; multiple data lines are joined
 * according to the Server-Sent Events format.
 */
internal class GeminiSseTextDecoder {
    private val data = StringBuilder()
    private var hasDataLine = false

    fun acceptLine(line: String): String? {
        if (line.isEmpty()) return dispatchEvent()
        if (line.startsWith(":")) return null

        val separator = line.indexOf(':')
        val field = if (separator >= 0) line.substring(0, separator) else line
        if (field != "data") return null

        var value = if (separator >= 0) line.substring(separator + 1) else ""
        if (value.startsWith(" ")) value = value.substring(1)
        if (hasDataLine) data.append('\n')
        data.append(value)
        hasDataLine = true
        return null
    }

    fun finish(): String? = dispatchEvent()

    private fun dispatchEvent(): String? {
        if (!hasDataLine) return null
        val payload = data.toString()
        data.setLength(0)
        hasDataLine = false

        if (payload == "[DONE]" || payload.isBlank()) return null
        val response = JSONObject(payload)
        if (response.optJSONObject("error") != null) {
            throw GeminiProviderException(
                statusCode = null,
                userMessage = "Gemini 응답에 오류가 있어요. 잠시 후 다시 시도해 주세요."
            )
        }

        val candidates = response.optJSONArray("candidates") ?: return null
        val candidate = candidates.optJSONObject(0) ?: return null
        val parts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: return null
        val text = StringBuilder()
        for (index in 0 until parts.length()) {
            val part = parts.optJSONObject(index) ?: continue
            if (part.has("text")) text.append(part.optString("text"))
        }
        return text.toString().takeIf { it.isNotEmpty() }
    }
}

/**
 * Reads an SSE stream with strict total-byte and per-line limits. Supports
 * LF, CRLF, and CR line endings as well as the optional UTF-8 BOM at stream start.
 * The caller should wrap network streams in BufferedInputStream to avoid
 * single-byte socket reads.
 */
internal fun InputStream.readGeminiSse(
    maxBytes: Int = MAX_GEMINI_STREAM_BYTES,
    maxLineBytes: Int = MAX_GEMINI_SSE_LINE_BYTES,
    onText: (String) -> Unit
) {
    require(maxBytes > 0) { "maxBytes must be positive." }
    require(maxLineBytes > 0) { "maxLineBytes must be positive." }

    val decoder = GeminiSseTextDecoder()
    val lineBuffer = ByteArrayOutputStream()
    var totalBytes = 0
    var firstLine = true
    var skipLfAfterCr = false

    fun dispatchLine() {
        val bytes = lineBuffer.toByteArray()
        var line = String(bytes, StandardCharsets.UTF_8)
        lineBuffer.reset()
        if (firstLine) {
            firstLine = false
            if (line.startsWith('\uFEFF')) line = line.substring(1)
        }
        decoder.acceptLine(line)?.let(onText)
    }

    while (true) {
        val next = read()
        if (next < 0) break
        totalBytes += 1
        if (totalBytes > maxBytes) {
            throw IOException("Gemini SSE response exceeded the allowed size.")
        }

        if (skipLfAfterCr) {
            skipLfAfterCr = false
            if (next == 10) continue
        }

        when (next) {
            13 -> {
                dispatchLine()
                skipLfAfterCr = true
            }
            10 -> dispatchLine()
            else -> {
                if (lineBuffer.size() >= maxLineBytes) {
                    throw IOException("Gemini SSE line exceeded the allowed size.")
                }
                lineBuffer.write(next)
            }
        }
    }

    if (lineBuffer.size() > 0) dispatchLine()
    decoder.finish()?.let(onText)
}
