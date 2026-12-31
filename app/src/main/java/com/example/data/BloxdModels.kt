package com.example.data

import androidx.compose.runtime.Immutable

enum class AppTab(val route: String, val label: String) {
    CODER("coder", "AI Coder"),
    CHECKER("checker", "Checker"),
    EXPLORER("explorer", "API Ref"),
    TRAIN("train", "Prompt"),
    SAVED("saved", "Saved")
}

enum class CodeTarget(
    val label: String,
    val shortLabel: String,
    val charLimit: Int,
    val description: String
) {
    WORLD_CODE(
        label = "World Code (F8)",
        shortLabel = "World Code",
        charLimit = 64_000,
        description = "Press F8 on PC for lobby-wide events, timers, and callbacks."
    ),
    CODE_BLOCK(
        label = "Code Block",
        shortLabel = "Code Block",
        charLimit = 32_000,
        description = "Runs when triggered with myId, playerId, thisPos, and ownerDbId."
    ),
    FIX_BUG(
        label = "Fix Error",
        shortLabel = "Fix Error",
        charLimit = 64_000,
        description = "Paste broken Bloxd.io code and an error to get a clean fixed version."
    ),
    EXPLAIN(
        label = "Explain Code",
        shortLabel = "Explain",
        charLimit = 64_000,
        description = "Step-by-step beginner explanation of any Bloxd.io script."
    )
}

enum class RefCategory(val label: String) {
    API("API"),
    CALLBACKS("Callbacks"),
    BLOCKS("Blocks"),
    CLIENT_OPTS("Client Opts"),
    ENTITY("Entity"),
    MOBS("Mobs"),
    SOUNDS("Sounds"),
    SONGS("Songs"),
    PARTICLES("Particles"),
    QTES("QTEs"),
    SKINS("Skins"),
    ICONS("Icons"),
    GUIDES("Guides")
}

@Immutable
data class DocEntry(
    val name: String,
    val doc: String,
    val subtitle: String = "",
    val copyValue: String = name,
    val category: RefCategory = RefCategory.API
)

@Immutable
data class BlockEntry(
    val name: String,
    val meta: String
)

@Immutable
data class SongEntry(
    val name: String,
    val duration: String
)

@Immutable
data class ParticlesData(
    val textures: List<String>,
    val presets: List<String>
)

@Immutable
data class SkinsData(
    val poses: List<String>,
    val npcSkins: List<String>,
    val parts: Map<String, List<String>>
)

@Immutable
data class IconsData(
    val ingame: List<String>,
    val fontAwesome: List<String>
)

@Immutable
data class SoundsData(
    val sounds: List<String>,
    val songs: List<SongEntry>
)

@Immutable
data class BloxdReferenceCatalog(
    val trainingPrompt: String,
    val codeApiNotes: String,
    val meshNotes: String,
    val apiMethods: List<DocEntry>,
    val callbacks: List<DocEntry>,
    val blocks: List<BlockEntry>,
    val clientOptions: List<DocEntry>,
    val entitySettings: List<DocEntry>,
    val mobSettings: List<DocEntry>,
    val qtes: List<DocEntry>,
    val particles: ParticlesData,
    val skins: SkinsData,
    val icons: IconsData,
    val sounds: SoundsData
) {
    val totalIndexedItems: Int
        get() = apiMethods.size + callbacks.size + blocks.size + clientOptions.size +
            entitySettings.size + mobSettings.size + qtes.size +
            particles.textures.size + particles.presets.size +
            skins.poses.size + skins.npcSkins.size + skins.parts.values.sumOf { it.size } +
            icons.ingame.size + icons.fontAwesome.size +
            sounds.sounds.size + sounds.songs.size
}

enum class ValidationSeverity { ERROR, WARNING, INFO }

@Immutable
data class ValidationIssue(
    val severity: ValidationSeverity,
    val line: Int,
    val title: String,
    val detail: String,
    val suggestion: String? = null
)

@Immutable
data class ValidationReport(
    val target: CodeTarget,
    val charCount: Int,
    val charLimit: Int,
    val lineCount: Int,
    val detectedApiCalls: Int,
    val issues: List<ValidationIssue>
) {
    val errorCount: Int get() = issues.count { it.severity == ValidationSeverity.ERROR }
    val warningCount: Int get() = issues.count { it.severity == ValidationSeverity.WARNING }
    val isClean: Boolean get() = errorCount == 0 && warningCount == 0
}

enum class ChatRole { USER, ASSISTANT }

sealed interface MessageSegment {
    data class Text(val content: String) : MessageSegment
    data class CodeBlock(
        val language: String,
        val code: String,
        val report: ValidationReport? = null
    ) : MessageSegment
}

@Immutable
data class ChatMessageUi(
    val id: Long,
    val role: ChatRole,
    val rawText: String,
    val target: CodeTarget,
    val timestamp: Long,
    val modelTag: String? = null,
    val autoFixedCount: Int = 0,
    val isError: Boolean = false
)

@Immutable
data class SavedSnippetUi(
    val id: Long,
    val title: String,
    val code: String,
    val target: CodeTarget,
    val note: String,
    val updatedAt: Long,
    val issueCount: Int
)

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}
