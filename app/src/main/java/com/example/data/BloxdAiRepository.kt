package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class AiGenerationEvent(
    val textSoFar: String,
    val modelLabel: String,
    val isRefining: Boolean = false,
    val autoFixedCount: Int = 0
)

class BloxdAiRepository(
    private val kb: BloxdKnowledgeBase,
    private val validator: BloxdCodeValidator
) {
    private var cachedPromptKey: String? = null
    private var cachedSystemPrompt: String? = null

    fun invalidateSystemPrompt() {
        cachedPromptKey = null
        cachedSystemPrompt = null
    }

    private suspend fun getSystemPrompt(customTrainPrompt: String?): String {
        val key = customTrainPrompt?.trim().orEmpty()
        if (cachedPromptKey == key && cachedSystemPrompt != null) {
            return cachedSystemPrompt!!
        }
        val catalog = kb.getCatalog()
        return kb.buildSystemInstruction(catalog, key.ifEmpty { null }).also {
            cachedPromptKey = key
            cachedSystemPrompt = it
        }
    }

    private fun buildSafetySettings(): List<SafetySetting> = listOf(
        SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.MEDIUM_AND_ABOVE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE)
    )

    private fun createPrimaryModel(systemText: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            safetySettings = buildSafetySettings(),
            systemInstruction = content { text(systemText) }
        )

    private fun createFallbackModel(systemText: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            safetySettings = buildSafetySettings(),
            systemInstruction = content { text(systemText) }
        )

    fun generateStream(
        userPrompt: String,
        target: CodeTarget,
        recentHistory: List<ChatMessageUi>,
        strictVerify: Boolean,
        customTrainPrompt: String? = null
    ): Flow<AiGenerationEvent> = flow {
        val catalog = kb.getCatalog()
        val systemText = getSystemPrompt(customTrainPrompt)
        val ragContext = kb.buildRelevantContext(catalog, userPrompt, target)

        val promptPayload = buildString {
            if (recentHistory.isNotEmpty()) {
                appendLine("Recent conversation context:")
                recentHistory.takeLast(6).forEach { msg ->
                    val roleLabel = if (msg.role == ChatRole.USER) "User" else "Bloxd Coder"
                    appendLine("$roleLabel: ${msg.rawText.take(600)}")
                }
                appendLine()
            }
            appendLine("GROUNDED REFERENCE FOR THIS REQUEST:")
            appendLine(ragContext)
            appendLine()
            appendLine("USER REQUEST (${target.label}):")
            appendLine(userPrompt)
        }

        val (firstDraft, usedModel) = executeWithFallback(
            systemText = systemText,
            prompt = promptPayload,
            onChunk = { partial, label ->
                emit(AiGenerationEvent(textSoFar = partial, modelLabel = label))
            }
        )

        if (!strictVerify) return@flow

        val codeBlocks = CodeMarkdownParser.extractCodeBlocks(firstDraft)
        val errors = codeBlocks.flatMap { block ->
            val r = validator.validate(block.code, target)
            r.issues.filter { it.severity == ValidationSeverity.ERROR }
        }

        if (errors.isEmpty()) return@flow

        emit(
            AiGenerationEvent(
                textSoFar = firstDraft,
                modelLabel = usedModel,
                isRefining = true,
                autoFixedCount = errors.size
            )
        )

        val fixPrompt = buildString {
            appendLine("Your previous Bloxd.io answer triggered ${errors.size} validation error(s) in our official API checker:")
            errors.take(12).forEach { issue ->
                appendLine("- Line ${issue.line}: ${issue.title} (${issue.detail}) ${issue.suggestion.orEmpty()}")
            }
            appendLine()
            appendLine("Rewrite your FULL response cleanly so ALL code blocks pass with ZERO errors.")
            appendLine("Strict rules: NO // comments anywhere inside code blocks, use only exact official Bloxd.io API names, keep beginner explanation short and clear.")
            appendLine()
            appendLine("Previous response:")
            appendLine(firstDraft)
        }

        executeWithFallback(
            systemText = systemText,
            prompt = fixPrompt,
            onChunk = { partial, label ->
                emit(
                    AiGenerationEvent(
                        textSoFar = partial,
                        modelLabel = label,
                        isRefining = false,
                        autoFixedCount = errors.size
                    )
                )
            }
        )
    }

    private suspend fun executeWithFallback(
        systemText: String,
        prompt: String,
        onChunk: suspend (String, String) -> Unit
    ): Pair<String, String> {
        val primary by lazy { createPrimaryModel(systemText) }
        val fallback by lazy { createFallbackModel(systemText) }

        return try {
            val result = streamSingle(primary, prompt, PRIMARY_TIMEOUT_MS, PRIMARY_MODEL, onChunk)
            result to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            val result = streamSingle(fallback, prompt, FALLBACK_TIMEOUT_MS, FALLBACK_MODEL, onChunk)
            result to FALLBACK_MODEL
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            currentCoroutineContext().ensureActive()
            val result = streamSingle(fallback, prompt, FALLBACK_TIMEOUT_MS, FALLBACK_MODEL, onChunk)
            result to FALLBACK_MODEL
        }
    }

    private suspend fun streamSingle(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long,
        modelLabel: String,
        onChunk: suspend (String, String) -> Unit
    ): String {
        val acc = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                val text = chunk.text ?: return@collect
                if (text.isNotEmpty()) {
                    acc.append(text)
                    onChunk(acc.toString(), modelLabel)
                }
            }
        }
        if (acc.isEmpty()) {
            throw IllegalStateException("The AI returned an empty response. Please try rephrasing your request.")
        }
        return acc.toString()
    }

    private fun isTransient(e: Exception): Boolean {
        return when (e) {
            is RequestTimeoutException,
            is QuotaExceededException -> true
            is ServerException -> {
                val msg = e.message.orEmpty()
                msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                    msg.contains("overloaded", ignoreCase = true) ||
                    msg.contains("unavailable", ignoreCase = true) ||
                    msg.contains("deadline", ignoreCase = true)
            }
            else -> false
        }
    }

    companion object {
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }
}

object CodeMarkdownParser {
    private val fenceRegex = Regex("""```([a-zA-Z0-9_-]*)\s*\n([\s\S]*?)```""")

    fun parseSegments(
        markdown: String,
        validator: BloxdCodeValidator?,
        target: CodeTarget
    ): List<MessageSegment> {
        val result = mutableListOf<MessageSegment>()
        var lastIndex = 0
        for (match in fenceRegex.findAll(markdown)) {
            if (match.range.first > lastIndex) {
                val text = markdown.substring(lastIndex, match.range.first).trim()
                if (text.isNotEmpty()) result += MessageSegment.Text(text)
            }
            val lang = match.groupValues[1].ifBlank { "js" }
            val code = match.groupValues[2].trimEnd()
            val report = validator?.validate(code, target)
            result += MessageSegment.CodeBlock(language = lang, code = code, report = report)
            lastIndex = match.range.last + 1
        }
        if (lastIndex < markdown.length) {
            val tail = markdown.substring(lastIndex).trim()
            if (tail.isNotEmpty()) result += MessageSegment.Text(tail)
        }
        return if (result.isEmpty() && markdown.isNotBlank()) {
            listOf(MessageSegment.Text(markdown.trim()))
        } else {
            result
        }
    }

    fun extractCodeBlocks(markdown: String): List<MessageSegment.CodeBlock> =
        fenceRegex.findAll(markdown).map { match ->
            MessageSegment.CodeBlock(
                language = match.groupValues[1].ifBlank { "js" },
                code = match.groupValues[2].trimEnd(),
                report = null
            )
        }.toList()
}
