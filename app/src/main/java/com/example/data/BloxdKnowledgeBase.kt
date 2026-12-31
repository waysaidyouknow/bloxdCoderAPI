package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BloxdKnowledgeBase(private val context: Context) {

    @Volatile
    private var cachedCatalog: BloxdReferenceCatalog? = null

    private var apiMethodNames: Set<String> = emptySet()
    private var callbackNames: Set<String> = emptySet()
    private var blockRootNames: Set<String> = emptySet()
    private var blockRootLowerMap: Map<String, String> = emptyMap()
    private var clientOptionNames: Set<String> = emptySet()
    private var entitySettingNames: Set<String> = emptySet()
    private var mobSettingNames: Set<String> = emptySet()
    private var soundNames: Set<String> = emptySet()
    private var soundBasePrefixes: Set<String> = emptySet()
    private var songNames: Set<String> = emptySet()
    private var particleTextures: Set<String> = emptySet()
    private var particlePresets: Set<String> = emptySet()
    private var poseNames: Set<String> = emptySet()
    private var npcSkinNames: Set<String> = emptySet()

    suspend fun getCatalog(): BloxdReferenceCatalog = withContext(Dispatchers.IO) {
        cachedCatalog?.let { return@withContext it }
        synchronized(this@BloxdKnowledgeBase) {
            cachedCatalog?.let { return@withContext it }
            val catalog = loadFromAssets()
            indexCatalog(catalog)
            cachedCatalog = catalog
            catalog
        }
    }

    fun getApiMethodNames(): Set<String> = apiMethodNames
    fun getCallbackNames(): Set<String> = callbackNames
    fun getBlockRootNames(): Set<String> = blockRootNames
    fun getBlockRootLowerMap(): Map<String, String> = blockRootLowerMap
    fun getClientOptionNames(): Set<String> = clientOptionNames
    fun getEntitySettingNames(): Set<String> = entitySettingNames
    fun getMobSettingNames(): Set<String> = mobSettingNames
    fun getSoundNames(): Set<String> = soundNames
    fun getSoundBasePrefixes(): Set<String> = soundBasePrefixes
    fun getSongNames(): Set<String> = songNames
    fun getParticleTextures(): Set<String> = particleTextures
    fun getParticlePresets(): Set<String> = particlePresets
    fun getPoseNames(): Set<String> = poseNames
    fun getNpcSkinNames(): Set<String> = npcSkinNames

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseDocArray(path: String, category: RefCategory, copyPrefix: String = ""): List<DocEntry> {
        val arr = JSONArray(readAsset(path))
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.getString("name").trim()
                val doc = obj.optString("doc", "").trim()
                val summary = doc.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("```") && !it.startsWith("|") }
                    ?.take(96)
                    .orEmpty()
                add(
                    DocEntry(
                        name = name,
                        doc = doc,
                        subtitle = summary,
                        copyValue = if (copyPrefix.isNotEmpty()) "$copyPrefix$name" else name,
                        category = category
                    )
                )
            }
        }
    }

    private fun loadFromAssets(): BloxdReferenceCatalog {
        val trainingPrompt = readAsset("bloxd/training_prompt.txt").trim()
        val codeApiNotes = readAsset("bloxd/code_api_notes.txt").trim()
        val meshNotes = readAsset("bloxd/mesh_notes.txt").trim()

        val apiMethods = parseDocArray("bloxd/api_methods.json", RefCategory.API, copyPrefix = "api.")
        val callbacks = parseDocArray("bloxd/callbacks.json", RefCategory.CALLBACKS)
        val clientOpts = parseDocArray("bloxd/client_options.json", RefCategory.CLIENT_OPTS)
        val entitySettings = parseDocArray("bloxd/entity_settings.json", RefCategory.ENTITY)
        val mobSettings = parseDocArray("bloxd/mob_settings.json", RefCategory.MOBS)
        val qtes = parseDocArray("bloxd/qtes.json", RefCategory.QTES)

        val blocksArr = JSONArray(readAsset("bloxd/blocks.json"))
        val blocks = buildList(blocksArr.length()) {
            for (i in 0 until blocksArr.length()) {
                val obj = blocksArr.getJSONObject(i)
                add(
                    BlockEntry(
                        name = obj.getString("name").trim(),
                        meta = obj.optString("meta", "").trim()
                    )
                )
            }
        }

        val ptJson = JSONObject(readAsset("bloxd/particles.json"))
        val particles = ParticlesData(
            textures = ptJson.getJSONArray("textures").toStringList(),
            presets = ptJson.getJSONArray("presets").toStringList()
        )

        val skJson = JSONObject(readAsset("bloxd/skins.json"))
        val catsObj = skJson.getJSONObject("categories")
        val parts = linkedMapOf<String, List<String>>()
        val keys = catsObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            parts[k] = catsObj.getJSONArray(k).toStringList()
        }
        val skins = SkinsData(
            poses = skJson.getJSONArray("poses").toStringList(),
            npcSkins = skJson.getJSONArray("npcSkins").toStringList(),
            parts = parts
        )

        val icJson = JSONObject(readAsset("bloxd/icons.json"))
        val icons = IconsData(
            ingame = icJson.getJSONArray("ingame").toStringList(),
            fontAwesome = icJson.getJSONArray("fontAwesome").toStringList()
        )

        val sndJson = JSONObject(readAsset("bloxd/sounds.json"))
        val songsArr = sndJson.getJSONArray("songs")
        val songs = buildList(songsArr.length()) {
            for (i in 0 until songsArr.length()) {
                val o = songsArr.getJSONObject(i)
                add(SongEntry(name = o.getString("name"), duration = o.optString("duration", "")))
            }
        }
        val sounds = SoundsData(
            sounds = sndJson.getJSONArray("sounds").toStringList(),
            songs = songs
        )

        return BloxdReferenceCatalog(
            trainingPrompt = trainingPrompt,
            codeApiNotes = codeApiNotes,
            meshNotes = meshNotes,
            apiMethods = apiMethods,
            callbacks = callbacks,
            blocks = blocks,
            clientOptions = clientOpts,
            entitySettings = entitySettings,
            mobSettings = mobSettings,
            qtes = qtes,
            particles = particles,
            skins = skins,
            icons = icons,
            sounds = sounds
        )
    }

    private fun indexCatalog(c: BloxdReferenceCatalog) {
        apiMethodNames = c.apiMethods.mapTo(hashSetOf()) { it.name }
        callbackNames = c.callbacks.mapTo(hashSetOf()) { it.name }
        blockRootNames = c.blocks.mapTo(hashSetOf()) { it.name }
        blockRootLowerMap = c.blocks.associate { it.name.lowercase() to it.name }
        clientOptionNames = c.clientOptions.mapTo(hashSetOf()) { it.name }
        entitySettingNames = c.entitySettings.mapTo(hashSetOf()) { it.name }
        mobSettingNames = c.mobSettings.mapTo(hashSetOf()) { it.name }
        soundNames = c.sounds.sounds.toHashSet()
        soundBasePrefixes = c.sounds.sounds
            .mapNotNull { s ->
                val stripped = s.replace(Regex("\\d+$"), "")
                if (stripped.isNotEmpty() && stripped != s) stripped else null
            }
            .toHashSet()
        songNames = c.sounds.songs.mapTo(hashSetOf()) { it.name }
        particleTextures = c.particles.textures.toHashSet()
        particlePresets = c.particles.presets.toHashSet()
        poseNames = c.skins.poses.toHashSet()
        npcSkinNames = c.skins.npcSkins.toHashSet()
    }

    fun buildSystemInstruction(
        catalog: BloxdReferenceCatalog,
        customPrompt: String? = null
    ): String {
        val activePrompt = customPrompt?.trim()?.takeIf { it.isNotEmpty() } ?: catalog.trainingPrompt
        val apiList = catalog.apiMethods.joinToString(", ") { it.name }
        val cbList = catalog.callbacks.joinToString(", ") { it.name }
        val optList = catalog.clientOptions.joinToString(", ") { it.name }
        val entityList = catalog.entitySettings.joinToString(", ") { it.name }
        val mobList = catalog.mobSettings.joinToString(", ") { it.name }
        val qteList = catalog.qtes.joinToString(", ") { it.name }
        val ptList = catalog.particles.textures.joinToString(", ")
        val poseList = catalog.skins.poses.joinToString(", ")
        val npcList = catalog.skins.npcSkins.joinToString(", ")

        return buildString(24_000) {
            appendLine("You are Bloxd Coder, an expert Bloxd.io coder AI grounded in the official Bloxd.io Code API training document.")
            appendLine("Follow every rule from the active API train prompt below:")
            appendLine()
            appendLine(activePrompt)
            appendLine()
            appendLine("=== CRITICAL ZERO-BUG RULES ===")
            appendLine("1. NEVER write // single-line comments inside any code block. Single-line // comments break in Bloxd.io Code API and the user explicitly requested plain copy-paste-ready code without // comments.")
            appendLine("2. Always state clearly whether the code goes into WORLD CODE (press F8 on PC, 64,000 char limit, uses callbacks like tick(), onPlayerJoin(), etc.) or a CODE BLOCK (mobile/creative menu, 32,000 char limit, has globals myId, playerId, thisPos, ownerDbId).")
            appendLine("3. Never put World Code callback definitions like function tick() inside a single-run Code Block unless explaining how to move them to World Code.")
            appendLine("4. Never use unavailable browser/Node/Minecraft APIs: no window, document, fetch, require, import, setTimeout, setInterval, or minecraft: IDs. Use tick() counters or api.now() for timers.")
            appendLine("5. Only call api.<method> names that exist in the OFFICIAL API list below. Never invent methods, options, block names, item names, sounds, or particle textures.")
            appendLine("6. Treat the user as a complete beginner who only knows copy and paste. Keep answers friendly, short, step-by-step, with clean fenced ```js code blocks.")
            appendLine("7. Prefer exact names from the provided lists. For World Code DB persistence use the exact May 2026 names confirmed in the API list.")
            appendLine()
            appendLine("=== AUTHORITATIVE API METHOD NAMES (${catalog.apiMethods.size}) ===")
            appendLine(apiList)
            appendLine()
            appendLine("=== AUTHORITATIVE CALLBACKS (${catalog.callbacks.size}) ===")
            appendLine(cbList)
            appendLine()
            appendLine("=== CLIENT OPTIONS (${catalog.clientOptions.size}) ===")
            appendLine(optList)
            appendLine()
            appendLine("=== ENTITY SETTINGS (${catalog.entitySettings.size}) ===")
            appendLine(entityList)
            appendLine()
            appendLine("=== MOB SETTINGS (${catalog.mobSettings.size}) ===")
            appendLine(mobList)
            appendLine()
            appendLine("=== QTE TYPES ===")
            appendLine(qteList)
            appendLine()
            appendLine("=== PARTICLE TEXTURES ===")
            appendLine(ptList)
            appendLine()
            appendLine("=== POSES & NPC SKINS ===")
            appendLine("Poses: $poseList")
            appendLine("NPC Skins (apply to head part): $npcList")
            appendLine()
            appendLine("If the user asks for something unconfirmed in these lists, clearly say so instead of guessing.")
        }
    }

    fun buildExportableTrainPrompt(
        catalog: BloxdReferenceCatalog,
        customPrompt: String? = null
    ): String = buildString(48_000) {
        appendLine(buildSystemInstruction(catalog, customPrompt))
        appendLine()
        appendLine("=== ALL PARTICLE PRESET IDS (${catalog.particles.presets.size}) ===")
        appendLine(catalog.particles.presets.joinToString(", "))
        appendLine()
        appendLine("=== ALL SOUND EFFECTS (${catalog.sounds.sounds.size}) ===")
        appendLine(catalog.sounds.sounds.joinToString(", "))
        appendLine()
        appendLine("=== ALL MUSIC SONGS (${catalog.sounds.songs.size}) ===")
        appendLine(catalog.sounds.songs.joinToString(", ") { "${it.name} (${it.duration})" })
        appendLine()
        appendLine("=== INGAME ICONS (${catalog.icons.ingame.size}) ===")
        appendLine(catalog.icons.ingame.joinToString(", "))
        appendLine()
        appendLine("=== ALL OFFICIAL BLOCK NAMES (${catalog.blocks.size}) ===")
        appendLine(catalog.blocks.joinToString(", ") {
            if (it.meta.isNotEmpty()) "${it.name} [${it.meta}]" else it.name
        })
    }

    fun buildRelevantContext(catalog: BloxdReferenceCatalog, userPrompt: String, target: CodeTarget): String {
        val q = userPrompt.lowercase()
        val keywords = q.split(Regex("[^a-z0-9_]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .toSet()

        val matchedApi = scoreEntries(catalog.apiMethods, q, keywords).take(12)
        val matchedCb = scoreEntries(catalog.callbacks, q, keywords).take(8)
        val matchedOpt = scoreEntries(catalog.clientOptions, q, keywords).take(6)
        val matchedMob = scoreEntries(catalog.mobSettings, q, keywords).take(6)
        val matchedEntity = scoreEntries(catalog.entitySettings, q, keywords).take(4)
        val matchedQte = scoreEntries(catalog.qtes, q, keywords).take(3)
        val matchedBlocks = catalog.blocks
            .filter { b ->
                val bl = b.name.lowercase()
                bl in q || keywords.any { kw -> kw.length >= 4 && kw in bl }
            }
            .take(35)
        val matchedSounds = catalog.sounds.sounds
            .filter { s ->
                val sl = s.lowercase()
                sl in q || keywords.any { kw -> kw.length >= 4 && kw in sl }
            }
            .take(25)
        val matchedSongs = catalog.sounds.songs
            .filter { s -> keywords.any { kw -> kw in s.name.lowercase() } }
            .take(10)
        val matchedPresets = catalog.particles.presets
            .filter { p -> keywords.any { kw -> kw in p.lowercase() } }
            .take(20)

        return buildString(10_000) {
            appendLine("TARGET MODE: ${target.label} (limit: ${target.charLimit} chars)")
            appendLine("Remember: ZERO // comments inside code blocks!")
            if (target == CodeTarget.CODE_BLOCK) {
                appendLine("Code Block Reminder: Available globals are myId, playerId, thisPos, ownerDbId. " +
                    "Do NOT wrap code in function tick() or onPlayerJoin() unless instructing to paste into World Code (F8).")
            }
            if (matchedApi.isNotEmpty()) {
                appendLine("\n--- RELEVANT OFFICIAL API SIGNATURES ---")
                matchedApi.forEach { e ->
                    appendLine("api.${e.name}: ${e.doc.take(420).replace("\n", " ")}")
                }
            }
            if (matchedCb.isNotEmpty()) {
                appendLine("\n--- RELEVANT CALLBACKS ---")
                matchedCb.forEach { e ->
                    appendLine("${e.name}: ${e.doc.take(320).replace("\n", " ")}")
                }
            }
            if (matchedOpt.isNotEmpty()) {
                appendLine("\n--- RELEVANT CLIENT OPTIONS ---")
                matchedOpt.forEach { e ->
                    appendLine("\"${e.name}\": ${e.doc.take(260).replace("\n", " ")}")
                }
            }
            if (matchedEntity.isNotEmpty()) {
                appendLine("\n--- RELEVANT ENTITY SETTINGS ---")
                matchedEntity.forEach { e ->
                    appendLine("\"${e.name}\": ${e.doc.take(220).replace("\n", " ")}")
                }
            }
            if (matchedMob.isNotEmpty()) {
                appendLine("\n--- RELEVANT MOB SETTINGS ---")
                matchedMob.forEach { e ->
                    appendLine("\"${e.name}\": ${e.doc.take(220).replace("\n", " ")}")
                }
            }
            if (matchedQte.isNotEmpty() || "qte" in q || "quick time" in q) {
                appendLine("\n--- RELEVANT QTE DOCS ---")
                (matchedQte.ifEmpty { catalog.qtes.take(2) }).forEach { e ->
                    appendLine("${e.name}: ${e.doc.take(260).replace("\n", " ")}")
                }
            }
            if (matchedBlocks.isNotEmpty()) {
                appendLine("\n--- MATCHING OFFICIAL BLOCK NAMES ---")
                appendLine(matchedBlocks.joinToString(", ") {
                    if (it.meta.isNotEmpty()) "\"${it.name}\" [${it.meta}]" else "\"${it.name}\""
                })
            }
            if (matchedSounds.isNotEmpty()) {
                appendLine("\n--- MATCHING OFFICIAL SOUND NAMES ---")
                appendLine(matchedSounds.joinToString(", ") { "\"$it\"" })
            }
            if (matchedSongs.isNotEmpty()) {
                appendLine("\n--- MATCHING OFFICIAL SONGS (use setClientOption music) ---")
                appendLine(matchedSongs.joinToString(", ") { "\"${it.name}\"" })
            }
            if (matchedPresets.isNotEmpty()) {
                appendLine("\n--- MATCHING PARTICLE PRESETS ---")
                appendLine(matchedPresets.joinToString(", ") { "\"$it\"" })
            }
            if (listOf("mesh", "throwable", "attach", "bone", "node").any { it in q }) {
                appendLine("\n--- MESH/THROWABLE NOTES ---")
                appendLine(catalog.meshNotes.take(1500))
            }
        }
    }

    private fun scoreEntries(entries: List<DocEntry>, fullQuery: String, keywords: Set<String>): List<DocEntry> {
        return entries.mapNotNull { entry ->
            val nameLower = entry.name.lowercase()
            val docLower = entry.doc.lowercase()
            var score = 0
            if (nameLower in fullQuery) score += 10
            for (kw in keywords) {
                if (kw in nameLower) score += 4
                else if (kw in docLower) score += 1
            }
            if (score > 0) entry to score else null
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun JSONArray.toStringList(): List<String> = buildList(length()) {
        for (i in 0 until length()) add(getString(i))
    }

    companion object {
        private val STOP_WORDS = setOf(
            "the", "and", "for", "with", "that", "this", "from", "make", "create",
            "code", "bloxd", "want", "please", "can", "you", "how", "when", "into",
            "have", "that", "what", "will", "just", "give", "using", "need", "help",
            "some", "like", "very", "simple", "easy", "copy", "paste", "world", "block"
        )
    }
}
