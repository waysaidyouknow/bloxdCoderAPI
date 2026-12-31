package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.BloxdAiRepository
import com.example.data.BloxdCodeValidator
import com.example.data.BloxdKnowledgeBase
import com.example.data.BloxdReferenceCatalog
import com.example.data.ChatMessageUi
import com.example.data.ChatRole
import com.example.data.CodeTarget
import com.example.data.DocEntry
import com.example.data.LoadState
import com.example.data.RefCategory
import com.example.data.SavedSnippetUi
import com.example.data.ValidationReport
import com.example.data.local.BloxdDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SavedSnippetEntity
import com.example.data.local.TrainPromptStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StreamingMessageState(
    val isActive: Boolean = false,
    val text: String = "",
    val modelLabel: String = "",
    val isRefining: Boolean = false,
    val autoFixedCount: Int = 0
)

data class MainUiState(
    val currentTab: AppTab = AppTab.CODER,
    val codeTarget: CodeTarget = CodeTarget.WORLD_CODE,
    val strictVerifyEnabled: Boolean = true,
    val promptInput: String = "",
    val streaming: StreamingMessageState = StreamingMessageState(),
    val checkerCode: String = DEFAULT_CHECKER_SCRIPT,
    val checkerTarget: CodeTarget = CodeTarget.WORLD_CODE,
    val checkerReport: ValidationReport? = null,
    val selectedRefCategory: RefCategory = RefCategory.API,
    val refSearchQuery: String = "",
    val selectedDocEntry: DocEntry? = null,
    val savedSearchQuery: String = "",
    val savedFilterTarget: CodeTarget? = null,
    val trainPromptDraft: String = "",
    val activeCustomTrainPrompt: String? = null,
    val liveSystemPromptPreview: String = "",
    val catalogState: LoadState<BloxdReferenceCatalog> = LoadState.Loading
) {
    val isCustomTrainPrompt: Boolean get() = !activeCustomTrainPrompt.isNullOrBlank()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val kb = BloxdKnowledgeBase(application.applicationContext)
    val validator = BloxdCodeValidator(kb)
    private val aiRepository = BloxdAiRepository(kb, validator)
    private val dao = BloxdDatabase.getInstance(application.applicationContext).bloxdDao()
    private val trainPromptStore = TrainPromptStore(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val messages: StateFlow<List<ChatMessageUi>> = dao.observeMessages()
        .map { list ->
            list.map { e ->
                ChatMessageUi(
                    id = e.id,
                    role = if (e.role == "USER") ChatRole.USER else ChatRole.ASSISTANT,
                    rawText = e.rawText,
                    target = parseTarget(e.targetName),
                    timestamp = e.timestamp,
                    modelTag = e.modelTag,
                    autoFixedCount = e.autoFixedCount
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedSnippets: StateFlow<List<SavedSnippetUi>> = dao.observeSnippets()
        .map { list ->
            list.map { e ->
                val target = parseTarget(e.targetName)
                val report = validator.validate(e.code, target)
                SavedSnippetUi(
                    id = e.id,
                    title = e.title,
                    code = e.code,
                    target = target,
                    note = e.note,
                    updatedAt = e.updatedAt,
                    issueCount = report.errorCount + report.warningCount
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var generationJob: Job? = null

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            try {
                val catalog = kb.getCatalog()
                val custom = trainPromptStore.loadCustomPrompt()
                val initialDraft = custom ?: catalog.trainingPrompt
                val preview = kb.buildSystemInstruction(catalog, custom)
                _uiState.update { state ->
                    state.copy(
                        catalogState = LoadState.Success(catalog),
                        checkerReport = validator.validate(state.checkerCode, state.checkerTarget),
                        activeCustomTrainPrompt = custom,
                        trainPromptDraft = initialDraft,
                        liveSystemPromptPreview = preview
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        catalogState = LoadState.Error(
                            e.message ?: "Failed to load Bloxd.io reference library."
                        )
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectCodeTarget(target: CodeTarget) {
        _uiState.update { it.copy(codeTarget = target) }
    }

    fun toggleStrictVerify() {
        _uiState.update { it.copy(strictVerifyEnabled = !it.strictVerifyEnabled) }
    }

    fun updatePromptInput(text: String) {
        _uiState.update { it.copy(promptInput = text) }
    }

    fun sendPrompt(overridePrompt: String? = null) {
        val state = _uiState.value
        val prompt = (overridePrompt ?: state.promptInput).trim()
        if (prompt.isEmpty() || state.streaming.isActive) return

        val target = state.codeTarget
        val strict = state.strictVerifyEnabled
        val historySnapshot = messages.value

        _uiState.update {
            it.copy(
                promptInput = "",
                currentTab = AppTab.CODER,
                streaming = StreamingMessageState(
                    isActive = true,
                    text = "",
                    modelLabel = BloxdAiRepository.PRIMARY_MODEL
                )
            )
        }

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            val userTime = System.currentTimeMillis()
            dao.insertMessage(
                ChatMessageEntity(
                    role = "USER",
                    rawText = prompt,
                    targetName = target.name,
                    timestamp = userTime
                )
            )

            var finalText = ""
            var finalModel = BloxdAiRepository.PRIMARY_MODEL
            var finalAutoFixed = 0

            try {
                aiRepository.generateStream(
                    userPrompt = prompt,
                    target = target,
                    recentHistory = historySnapshot,
                    strictVerify = strict,
                    customTrainPrompt = state.activeCustomTrainPrompt
                ).collect { event ->
                    finalText = event.textSoFar
                    finalModel = event.modelLabel
                    finalAutoFixed = event.autoFixedCount
                    _uiState.update {
                        it.copy(
                            streaming = StreamingMessageState(
                                isActive = true,
                                text = event.textSoFar,
                                modelLabel = event.modelLabel,
                                isRefining = event.isRefining,
                                autoFixedCount = event.autoFixedCount
                            )
                        )
                    }
                }

                if (finalText.isNotBlank()) {
                    dao.insertMessage(
                        ChatMessageEntity(
                            role = "ASSISTANT",
                            rawText = finalText,
                            targetName = target.name,
                            timestamp = System.currentTimeMillis(),
                            modelTag = finalModel,
                            autoFixedCount = finalAutoFixed
                        )
                    )
                }
            } catch (e: CancellationException) {
                if (finalText.isNotBlank()) {
                    dao.insertMessage(
                        ChatMessageEntity(
                            role = "ASSISTANT",
                            rawText = finalText,
                            targetName = target.name,
                            timestamp = System.currentTimeMillis(),
                            modelTag = finalModel,
                            autoFixedCount = finalAutoFixed
                        )
                    )
                }
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                val friendly = when {
                    msg.contains("403") || msg.contains("App Check", ignoreCase = true) ||
                        msg.contains("attestation", ignoreCase = true) ->
                        "App verification failed (403). Please reopen the app and try again."
                    msg.contains("timeout", ignoreCase = true) ->
                        "The request timed out. Please try a shorter prompt or retry."
                    else -> msg.ifBlank { "Unable to reach Gemini right now. Please try again." }
                }
                _events.tryEmit(friendly)
                dao.insertMessage(
                    ChatMessageEntity(
                        role = "ASSISTANT",
                        rawText = "Error: $friendly",
                        targetName = target.name,
                        timestamp = System.currentTimeMillis(),
                        modelTag = "error"
                    )
                )
            } finally {
                _uiState.update { it.copy(streaming = StreamingMessageState()) }
            }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        _uiState.update { it.copy(streaming = StreamingMessageState()) }
    }

    fun clearChat() {
        generationJob?.cancel()
        viewModelScope.launch {
            dao.clearMessages()
            _uiState.update { it.copy(streaming = StreamingMessageState()) }
            _events.tryEmit("Chat cleared")
        }
    }

    fun updateCheckerCode(code: String) {
        _uiState.update { state ->
            state.copy(
                checkerCode = code,
                checkerReport = validator.validate(code, state.checkerTarget)
            )
        }
    }

    fun selectCheckerTarget(target: CodeTarget) {
        val cleanTarget = if (target == CodeTarget.CODE_BLOCK) CodeTarget.CODE_BLOCK else CodeTarget.WORLD_CODE
        _uiState.update { state ->
            state.copy(
                checkerTarget = cleanTarget,
                checkerReport = validator.validate(state.checkerCode, cleanTarget)
            )
        }
    }

    fun stripCommentsInChecker() {
        val cleaned = validator.stripLineComments(_uiState.value.checkerCode)
        updateCheckerCode(cleaned)
        _events.tryEmit("Removed // single-line comments")
    }

    fun openInChecker(code: String, target: CodeTarget) {
        val checkerTarget = if (target == CodeTarget.CODE_BLOCK) CodeTarget.CODE_BLOCK else CodeTarget.WORLD_CODE
        _uiState.update {
            it.copy(
                currentTab = AppTab.CHECKER,
                checkerCode = code,
                checkerTarget = checkerTarget,
                checkerReport = validator.validate(code, checkerTarget)
            )
        }
    }

    fun fixCodeWithAi(code: String, target: CodeTarget) {
        val checkTarget = if (target == CodeTarget.CODE_BLOCK) CodeTarget.CODE_BLOCK else CodeTarget.WORLD_CODE
        val report = validator.validate(code, checkTarget)
        val issueSummary = if (report.issues.isEmpty()) {
            "Review this script for any subtle Bloxd.io logic bugs and make sure it has zero // comments."
        } else {
            report.issues.take(10).joinToString("\n") {
                "- Line ${it.line}: ${it.title} (${it.detail})"
            }
        }
        val prompt = buildString {
            appendLine("Fix this Bloxd.io ${checkTarget.label} script so it works cleanly with ZERO // comments:")
            appendLine("Issues found by validator:")
            appendLine(issueSummary)
            appendLine()
            appendLine("```js")
            appendLine(code)
            appendLine("```")
        }
        _uiState.update { it.copy(codeTarget = CodeTarget.FIX_BUG) }
        sendPrompt(prompt)
    }

    fun askAiAboutDoc(entry: DocEntry) {
        _uiState.update { it.copy(selectedDocEntry = null) }
        val prompt = "Show me a short beginner-friendly Bloxd.io example using ${entry.copyValue} (${entry.category.label}) with zero // comments and explain where to paste it."
        sendPrompt(prompt)
    }

    fun selectRefCategory(category: RefCategory) {
        _uiState.update { it.copy(selectedRefCategory = category) }
    }

    fun updateRefSearch(query: String) {
        _uiState.update { it.copy(refSearchQuery = query) }
    }

    fun openDocDetail(entry: DocEntry?) {
        _uiState.update { it.copy(selectedDocEntry = entry) }
    }

    fun updateSavedSearch(query: String) {
        _uiState.update { it.copy(savedSearchQuery = query) }
    }

    fun selectSavedFilter(target: CodeTarget?) {
        _uiState.update { it.copy(savedFilterTarget = target) }
    }

    fun saveSnippet(title: String, code: String, target: CodeTarget, note: String = "") {
        val cleanTitle = title.trim().ifBlank { "Bloxd Script" }
        val cleanTarget = if (target == CodeTarget.CODE_BLOCK) CodeTarget.CODE_BLOCK else CodeTarget.WORLD_CODE
        viewModelScope.launch {
            dao.upsertSnippet(
                SavedSnippetEntity(
                    title = cleanTitle,
                    code = code,
                    targetName = cleanTarget.name,
                    note = note.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _events.tryEmit("Saved \"$cleanTitle\"")
        }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            dao.deleteSnippet(id)
            _events.tryEmit("Snippet deleted")
        }
    }

    fun updateTrainPromptDraft(text: String) {
        _uiState.update { it.copy(trainPromptDraft = text) }
    }

    fun saveTrainPrompt() {
        val draft = _uiState.value.trainPromptDraft.trim()
        if (draft.isEmpty()) return
        val catalog = (_uiState.value.catalogState as? LoadState.Success)?.data ?: return
        val isSameAsDefault = draft == catalog.trainingPrompt.trim()
        val storedValue = if (isSameAsDefault) null else draft
        trainPromptStore.saveCustomPrompt(storedValue)
        aiRepository.invalidateSystemPrompt()
        val preview = kb.buildSystemInstruction(catalog, storedValue)
        _uiState.update {
            it.copy(
                activeCustomTrainPrompt = storedValue,
                trainPromptDraft = draft,
                liveSystemPromptPreview = preview
            )
        }
        _events.tryEmit(
            if (storedValue == null) "Using default bundled API train prompt" else "Custom API train prompt applied to Bloxd AI"
        )
    }

    fun resetTrainPromptToDefault() {
        val catalog = (_uiState.value.catalogState as? LoadState.Success)?.data ?: return
        trainPromptStore.saveCustomPrompt(null)
        aiRepository.invalidateSystemPrompt()
        val preview = kb.buildSystemInstruction(catalog, null)
        _uiState.update {
            it.copy(
                activeCustomTrainPrompt = null,
                trainPromptDraft = catalog.trainingPrompt,
                liveSystemPromptPreview = preview
            )
        }
        _events.tryEmit("Reset to bundled V2 API train prompt")
    }

    fun importTrainPromptFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText().take(200_000)
                    }
                }.getOrNull()
            }?.trim()
            if (imported.isNullOrEmpty()) {
                _events.tryEmit("Could not read text from the selected file")
                return@launch
            }
            val catalog = (_uiState.value.catalogState as? LoadState.Success)?.data
            trainPromptStore.saveCustomPrompt(imported)
            aiRepository.invalidateSystemPrompt()
            val preview = catalog?.let { kb.buildSystemInstruction(it, imported) }.orEmpty()
            _uiState.update {
                it.copy(
                    activeCustomTrainPrompt = imported,
                    trainPromptDraft = imported,
                    liveSystemPromptPreview = preview
                )
            }
            _events.tryEmit("Imported & applied API train prompt (${imported.length} chars)")
        }
    }

    fun buildExportableTrainPromptText(onReady: (String) -> Unit) {
        val state = _uiState.value
        val catalog = (state.catalogState as? LoadState.Success)?.data ?: return
        val text = kb.buildExportableTrainPrompt(catalog, state.activeCustomTrainPrompt)
        onReady(text)
    }

    fun notifyMessage(msg: String) {
        _events.tryEmit(msg)
    }

    private fun parseTarget(name: String): CodeTarget =
        runCatching { CodeTarget.valueOf(name) }.getOrDefault(CodeTarget.WORLD_CODE)

}

private const val DEFAULT_CHECKER_SCRIPT = """function onPlayerJoin(playerId) {
    api.sendMessage(playerId, "Welcome to the world!", { color: "#10B981" })
    api.playSound(playerId, "exp_levelup", 0.8, 1.0)
}"""
