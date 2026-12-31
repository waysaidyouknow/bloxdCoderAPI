package com.example.data

import kotlin.math.min

class BloxdCodeValidator(private val kb: BloxdKnowledgeBase) {

    private val apiCallRegex = Regex("""\bapi\.([A-Za-z_][A-Za-z0-9_]*)\s*\(""")
    private val clientOptRegex = Regex("""\bapi\.(?:setClientOption|getClientOption|setClientOptions)\s*\([^,]+,\s*["']([^"']+)["']""")
    private val musicOptRegex = Regex("""\bapi\.setClientOption\s*\([^,]+,\s*["']music["']\s*,\s*["']([^"']+)["']""")
    private val playSoundRegex = Regex("""\bapi\.(?:playSound|broadcastSound)\s*\(\s*(?:[^,"']+,)?\s*["']([^"']+)["']""")
    private val poseRegex = Regex("""\bapi\.setPlayerPose\s*\([^,]+,\s*["']([^"']+)["']""")
    private val blockCallRegex = Regex("""\bapi\.(?:setBlock|attemptWorldChangeBlock)\s*\([^)]*?["']([^"'|]+)""")
    private val callbackDefRegex = Regex("""^\s*(?:function\s+)?(tick|onPlayerJoin|onPlayerLeave|onPlayerRespawn|onPlayerChat|onPlayerJump|onPlayerAttemptAltAction|onPlayerKilledOtherPlayer|onPlayerDamagingOtherPlayer|onPlayerClick|onPlayerChangeBlock|onPlayerFinishQTE|onPlayerToggledShopMenu)\s*\(""")

    private val unsupportedPatterns = listOf(
        Regex("""\bwindow\.""") to "Browser 'window' API is unavailable in Bloxd.io.",
        Regex("""\bdocument\.""") to "Browser 'document' API is unavailable in Bloxd.io.",
        Regex("""\bfetch\s*\(""") to "Network 'fetch()' is not allowed in Bloxd.io code.",
        Regex("""\bsetTimeout\s*\(""") to "Use a counter inside World Code tick() or api.now() instead of setTimeout().",
        Regex("""\bsetInterval\s*\(""") to "Use tick() in World Code instead of setInterval().",
        Regex("""\brequire\s*\(""") to "Node.js require() is not supported in Bloxd.io.",
        Regex("""^\s*import\s+""") to "ES module import statements are not supported in Bloxd.io.",
        Regex("""minecraft:""") to "Do not use 'minecraft:' IDs. Use exact Bloxd.io block/item names."
    )

    private val validApiGlobals = setOf("myId", "playerId", "thisPos", "ownerDbId", "log", "ids")

    fun validate(code: String, target: CodeTarget): ValidationReport {
        val lines = code.lines()
        val issues = mutableListOf<ValidationIssue>()
        val apiNames = kb.getApiMethodNames()
        val clientOpts = kb.getClientOptionNames()
        val sounds = kb.getSoundNames()
        val soundBases = kb.getSoundBasePrefixes()
        val songs = kb.getSongNames()
        val poses = kb.getPoseNames()
        val blockRoots = kb.getBlockRootNames()
        val blockLower = kb.getBlockRootLowerMap()

        var detectedApiCalls = 0

        if (code.length > target.charLimit) {
            issues += ValidationIssue(
                severity = ValidationSeverity.ERROR,
                line = 1,
                title = "Exceeds ${target.shortLabel} character limit",
                detail = "Your script is ${code.length} chars, over the ${target.charLimit} limit.",
                suggestion = if (target == CodeTarget.CODE_BLOCK) {
                    "Switch to World Code (64,000 chars) or shorten the script."
                } else {
                    "Split repetitive data into arrays/loops to fit under 64,000 chars."
                }
            )
        }

        val braceStack = ArrayDeque<Pair<Char, Int>>()
        var inBlockComment = false

        lines.forEachIndexed { idx, rawLine ->
            val lineNum = idx + 1
            var i = 0
            var inSingle = false
            var inDouble = false
            var inBacktick = false
            var escaped = false

            while (i < rawLine.length) {
                val ch = rawLine[i]
                val next = if (i + 1 < rawLine.length) rawLine[i + 1] else '\u0000'

                if (inBlockComment) {
                    if (ch == '*' && next == '/') {
                        inBlockComment = false
                        i += 2
                        continue
                    }
                    i++
                    continue
                }

                if (escaped) {
                    escaped = false
                    i++
                    continue
                }

                if (inSingle) {
                    if (ch == '\\') escaped = true
                    else if (ch == '\'') inSingle = false
                    i++
                    continue
                }
                if (inDouble) {
                    if (ch == '\\') escaped = true
                    else if (ch == '"') inDouble = false
                    i++
                    continue
                }
                if (inBacktick) {
                    if (ch == '\\') escaped = true
                    else if (ch == '`') inBacktick = false
                    i++
                    continue
                }

                if (ch == '/' && next == '/') {
                    issues += ValidationIssue(
                        severity = ValidationSeverity.ERROR,
                        line = lineNum,
                        title = "Avoid // single-line comments",
                        detail = "Bloxd.io Code API warns // comments can break, and generated code should stay comment-free.",
                        suggestion = "Remove this // comment or use /* ... */ only when explaining."
                    )
                    break
                }
                if (ch == '/' && next == '*') {
                    inBlockComment = true
                    i += 2
                    continue
                }
                when (ch) {
                    '\'' -> inSingle = true
                    '"' -> inDouble = true
                    '`' -> inBacktick = true
                    '{', '(', '[' -> braceStack.addLast(ch to lineNum)
                    '}', ')', ']' -> {
                        val expected = when (ch) {
                            '}' -> '{'
                            ')' -> '('
                            else -> '['
                        }
                        if (braceStack.isEmpty() || braceStack.last().first != expected) {
                            issues += ValidationIssue(
                                severity = ValidationSeverity.ERROR,
                                line = lineNum,
                                title = "Unmatched closing '$ch'",
                                detail = "Found '$ch' without a matching opening '$expected'."
                            )
                        } else {
                            braceStack.removeLast()
                        }
                    }
                }
                i++
            }

            if (inSingle || inDouble) {
                issues += ValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    line = lineNum,
                    title = "Unclosed string quote",
                    detail = "A quote opened on line $lineNum was never closed on the same line."
                )
            }

            if (inBlockComment && lineNum == lines.size) {
                issues += ValidationIssue(
                    severity = ValidationSeverity.ERROR,
                    line = lineNum,
                    title = "Unclosed /* block comment",
                    detail = "Block comment opened without a closing */."
                )
            }

            val strippedLine = stripCommentsForMatching(rawLine)

            for ((pattern, msg) in unsupportedPatterns) {
                if (pattern.containsMatchIn(strippedLine)) {
                    issues += ValidationIssue(
                        severity = ValidationSeverity.ERROR,
                        line = lineNum,
                        title = "Unsupported feature detected",
                        detail = msg
                    )
                }
            }

            apiCallRegex.findAll(strippedLine).forEach { m ->
                detectedApiCalls++
                val method = m.groupValues[1]
                if (apiNames.isNotEmpty() && method !in apiNames && method !in validApiGlobals) {
                    val closest = findClosest(method, apiNames)
                    issues += ValidationIssue(
                        severity = ValidationSeverity.ERROR,
                        line = lineNum,
                        title = "Unknown API method: api.$method()",
                        detail = "Not found in the ${apiNames.size} official Bloxd.io API methods from your training file.",
                        suggestion = closest?.let { "Did you mean api.$it()?" }
                    )
                }
            }

            clientOptRegex.findAll(strippedLine).forEach { m ->
                val opt = m.groupValues[1]
                if (clientOpts.isNotEmpty() && opt !in clientOpts) {
                    val closest = findClosest(opt, clientOpts)
                    issues += ValidationIssue(
                        severity = ValidationSeverity.WARNING,
                        line = lineNum,
                        title = "Unconfirmed client option: \"$opt\"",
                        detail = "Not listed among the ${clientOpts.size} documented client options.",
                        suggestion = closest?.let { "Did you mean \"$it\"?" }
                    )
                }
            }

            musicOptRegex.findAll(strippedLine).forEach { m ->
                val song = m.groupValues[1]
                if (songs.isNotEmpty() && song !in songs) {
                    issues += ValidationIssue(
                        severity = ValidationSeverity.WARNING,
                        line = lineNum,
                        title = "Unconfirmed song: \"$song\"",
                        detail = "Not found in the ${songs.size} official songs list."
                    )
                }
            }

            playSoundRegex.findAll(strippedLine).forEach { m ->
                val snd = m.groupValues[1]
                if (sounds.isNotEmpty() && snd !in sounds && snd !in soundBases) {
                    val closest = findClosest(snd, sounds)
                    issues += ValidationIssue(
                        severity = ValidationSeverity.WARNING,
                        line = lineNum,
                        title = "Unconfirmed sound: \"$snd\"",
                        detail = "Not found in the ${sounds.size} official Bloxd.io sound names.",
                        suggestion = closest?.let { "Did you mean \"$it\"?" }
                    )
                }
            }

            poseRegex.findAll(strippedLine).forEach { m ->
                val pose = m.groupValues[1]
                if (poses.isNotEmpty() && pose !in poses) {
                    issues += ValidationIssue(
                        severity = ValidationSeverity.ERROR,
                        line = lineNum,
                        title = "Invalid player pose: \"$pose\"",
                        detail = "Valid poses are: ${poses.sorted().joinToString(", ")}"
                    )
                }
            }

            blockCallRegex.findAll(strippedLine).forEach { m ->
                val blk = m.groupValues[1].trim()
                if (blockRoots.isNotEmpty() && blk.isNotEmpty() && blk !in blockRoots) {
                    val caseFix = blockLower[blk.lowercase()]
                    if (caseFix != null) {
                        issues += ValidationIssue(
                            severity = ValidationSeverity.ERROR,
                            line = lineNum,
                            title = "Wrong block capitalization: \"$blk\"",
                            detail = "Bloxd.io block names are case-sensitive.",
                            suggestion = "Use \"$caseFix\" instead."
                        )
                    } else if (!blk.contains(" ")) {
                        issues += ValidationIssue(
                            severity = ValidationSeverity.INFO,
                            line = lineNum,
                            title = "Verify block name: \"$blk\"",
                            detail = "Double-check against the 1,116 official block names in API Ref."
                        )
                    }
                }
            }

            if (target == CodeTarget.CODE_BLOCK && callbackDefRegex.containsMatchIn(strippedLine)) {
                issues += ValidationIssue(
                    severity = ValidationSeverity.WARNING,
                    line = lineNum,
                    title = "Callback inside Code Block",
                    detail = "Callbacks like tick() or onPlayerJoin() only run automatically in World Code (F8).",
                    suggestion = "Switch target to World Code (F8) if this is a lobby callback."
                )
            }

            if (target == CodeTarget.WORLD_CODE && Regex("""\b(myId|thisPos)\b""").containsMatchIn(strippedLine)) {
                issues += ValidationIssue(
                    severity = ValidationSeverity.WARNING,
                    line = lineNum,
                    title = "Code Block global in World Code",
                    detail = "myId and thisPos are Code Block / Board globals, not defined in World Code (F8).",
                    suggestion = "Use callback parameters (like playerId) or switch target to Code Block."
                )
            }
        }

        while (braceStack.isNotEmpty()) {
            val (openCh, openLine) = braceStack.removeLast()
            val expectedClose = when (openCh) {
                '{' -> '}'
                '(' -> ')'
                else -> ']'
            }
            issues += ValidationIssue(
                severity = ValidationSeverity.ERROR,
                line = openLine,
                title = "Unclosed '$openCh'",
                detail = "Opened on line $openLine without a matching '$expectedClose'."
            )
        }

        return ValidationReport(
            target = target,
            charCount = code.length,
            charLimit = target.charLimit,
            lineCount = lines.size,
            detectedApiCalls = detectedApiCalls,
            issues = issues.sortedWith(compareBy({ it.severity.ordinal }, { it.line }))
        )
    }

    fun stripLineComments(code: String): String {
        return code.lines().mapNotNull { line ->
            var inSingle = false
            var inDouble = false
            var inBacktick = false
            var escaped = false
            var commentStart = -1
            for (i in line.indices) {
                val ch = line[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if ((inSingle || inDouble || inBacktick) && ch == '\\') {
                    escaped = true
                    continue
                }
                if (inSingle) {
                    if (ch == '\'') inSingle = false
                    continue
                }
                if (inDouble) {
                    if (ch == '"') inDouble = false
                    continue
                }
                if (inBacktick) {
                    if (ch == '`') inBacktick = false
                    continue
                }
                when (ch) {
                    '\'' -> inSingle = true
                    '"' -> inDouble = true
                    '`' -> inBacktick = true
                    '/' -> if (i + 1 < line.length && line[i + 1] == '/') {
                        commentStart = i
                        break
                    }
                }
            }
            if (commentStart == -1) {
                line
            } else {
                val trimmed = line.substring(0, commentStart).trimEnd()
                if (trimmed.isEmpty()) null else trimmed
            }
        }.joinToString("\n")
    }

    private fun stripCommentsForMatching(line: String): String {
        val idx = line.indexOf("//")
        return if (idx >= 0 && !line.substring(0, idx).contains("\"") && !line.substring(0, idx).contains("'")) {
            line.substring(0, idx)
        } else {
            line
        }
    }

    private fun findClosest(target: String, candidates: Set<String>): String? {
        val targetLower = target.lowercase()
        var best: String? = null
        var bestDist = Int.MAX_VALUE
        for (cand in candidates) {
            val d = levenshtein(targetLower, cand.lowercase())
            if (d < bestDist) {
                bestDist = d
                best = cand
            }
        }
        val threshold = (target.length / 3).coerceIn(2, 4)
        return if (bestDist <= threshold) best else null
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }
}
