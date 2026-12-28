package com.shafin.gymfolio.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

data class CatalogLookup(
    val id: String,
    val name: String,
)

data class ParsedSet(
    val reps: Int,
    val weightKg: Double?,
)

data class ParsedExercise(
    val exerciseId: String,
    val displayName: String,
    val note: String,
    val sets: List<ParsedSet>,
    val isNewCustom: Boolean,
)

data class ParsedWorkoutDay(
    val name: String,
    val exercises: List<ParsedExercise>,
)

data class ParsedRoutine(
    val name: String,
    val days: List<ParsedWorkoutDay>,
)

/**
 * Pure Kotlin parsers for AI Markdown workouts/routines and GymMane JSON exports.
 * Strictly metric (kg) and reps-first (Reps x Weight kg, optional).
 */
object WorkoutImporters {

    const val AI_WORKOUT_PROMPT = """Generate a GymFolio workout in this exact Markdown format (metric kg only; reps first; omit weight or use BW for bodyweight sets):

# Workout: Upper A
- Barbell Bench Press | 7 x 70kg, 7 x 72.5kg, 7 x 75kg
- Dumbbell Incline Row | 4 x 10
- Assisted Pull-up | 8 x BW, 8 x BW, 8 x BW
- Cable Lateral Raise | 4 x 15"""

    const val AI_ROUTINE_PROMPT = """Generate a complete GymFolio routine in this exact Markdown format (metric kg only; reps first; omit weight or use BW for bodyweight sets):

# Routine: Upper / Lower Split
## Workout: Upper A
- Barbell Bench Press | 4 x 7
- Dumbbell Incline Row | 4 x 10
- Assisted Pull-up | 4 x 8

## Workout: Lower A
- Barbell Full Squat | 4 x 7
- Barbell Romanian Deadlift | 3 x 9
- Leg Press | 3 x 12"""

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val ALIAS_TO_KEYWORDS = mapOf(
        "barbell full squat" to listOf("back squat", "barbell squat", "squat"),
        "barbell romanian deadlift" to listOf("romanian deadlift", "rdl"),
        "barbell deadlift" to listOf("deadlift", "conventional deadlift"),
        "cable pulldown" to listOf("lat pulldown", "pulldown"),
        "dumbbell incline row" to listOf("chest supported row", "incline dumbbell row", "dumbbell row"),
        "machine reverse fly" to listOf("reverse pec deck", "reverse fly", "rear delt fly"),
        "pec deck" to listOf("pec deck", "chest fly", "butterfly"),
        "rope tricep pushdown" to listOf("tricep pushdown", "cable tricep pushdown", "pushdown"),
        "cable overhead triceps extension" to listOf("overhead tricep extension", "triceps extension"),
        "cable overhead triceps extension (rope attachment)" to listOf("overhead tricep extension", "triceps extension"),
        "lever standing calf raise" to listOf("standing calf raise", "calf raise"),
        "barbell seated calf raise" to listOf("seated calf raise", "calf raise"),
        "cable kneeling crunch" to listOf("cable crunch", "kneeling crunch"),
        "dumbbell standing overhead press" to listOf("dumbbell shoulder press", "overhead press"),
        "barbell preacher curl" to listOf("preacher curl"),
        "barbell wrist curl" to listOf("wrist curl"),
        "barbell reverse wrist curl" to listOf("reverse wrist curl"),
    )

    private val STOP_WORDS = setOf("the", "and", "with", "on", "of", "for", "attachment", "machine", "lever")

    fun normalizeName(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    fun resolveExerciseMatch(rawName: String, catalog: List<CatalogLookup>): CatalogLookup? {
        if (catalog.isEmpty()) return null
        val low = normalizeName(rawName)
        if (low.isEmpty()) return null

        // 1. Exact normalized match
        catalog.firstOrNull { normalizeName(it.name) == low }?.let { return it }

        // 2. Curated alias match
        val aliases = ALIAS_TO_KEYWORDS[rawName.trim().lowercase()]
            ?: ALIAS_TO_KEYWORDS[low]
        if (aliases != null) {
            for (alias in aliases) {
                val aNorm = normalizeName(alias)
                catalog.firstOrNull { normalizeName(it.name) == aNorm }?.let { return it }
                catalog.firstOrNull { normalizeName(it.name).contains(aNorm) }?.let { return it }
            }
        }

        // 3. Substring containment
        catalog.firstOrNull {
            val cNorm = normalizeName(it.name)
            cNorm.contains(low) || (low.length >= 5 && low.contains(cNorm))
        }?.let { return it }

        // 4. Token overlap scoring
        val queryTokens = low.split(' ').filter { it.length >= 2 && it !in STOP_WORDS }.toSet()
        if (queryTokens.isEmpty()) return null
        var best: CatalogLookup? = null
        var bestScore = 0.0
        for (item in catalog) {
            val itemTokens = normalizeName(item.name).split(' ').filter { it.length >= 2 && it !in STOP_WORDS }.toSet()
            if (itemTokens.isEmpty()) continue
            val overlap = queryTokens.intersect(itemTokens).size.toDouble()
            if (overlap == 0.0) continue
            val score = overlap / maxOf(queryTokens.size, itemTokens.size).toDouble()
            if (score > bestScore && score >= 0.5) {
                bestScore = score
                best = item
            }
        }
        return best
    }

    /**
     * Parses either comma-separated sets ("10 x 70kg, 8 x 72.5kg, 12 x BW")
     * or shorthand set-count notation ("4 x 7", "3x12 @ 60kg").
     */
    fun parseSetsSpec(specRaw: String): List<ParsedSet> {
        val spec = specRaw.trim()
        if (spec.isEmpty()) return listOf(ParsedSet(reps = 10, weightKg = null))

        // Check single shorthand: "<sets> x <reps> [@ <weight>kg]" when no comma is present
        if (!spec.contains(',')) {
            val shorthand = Regex("""^(\d+)\s*[x×X]\s*(\d+)(?:\s*(?:@|at)?\s*(\d+(?:\.\d+)?)\s*(?:kg)?)?$""")
                .matchEntire(spec)
            if (shorthand != null) {
                val a = shorthand.groupValues[1].toIntOrNull() ?: 1
                val b = shorthand.groupValues[2].toIntOrNull() ?: 10
                val wRaw = shorthand.groupValues[3].toDoubleOrNull()
                // Heuristic: if "@ weight" is present OR right value >= 1 and left value <= 10 (typical 3x10, 4x7)
                return if (wRaw != null || (a in 1..10 && b in 1..100 && !spec.contains("kg", ignoreCase = true))) {
                    List(a) { ParsedSet(reps = b, weightKg = wRaw?.let(::round1)) }
                } else {
                    listOf(ParsedSet(reps = a, weightKg = b.toDouble()))
                }
            }
        }

        val tokens = spec.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<ParsedSet>()
        for (tok in tokens) {
            val bwMatch = Regex("""^(\d+)\s*[x×X]\s*(?:bw|bodyweight)$""", RegexOption.IGNORE_CASE).matchEntire(tok)
            if (bwMatch != null) {
                val reps = bwMatch.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 10
                result.add(ParsedSet(reps = reps, weightKg = null))
                continue
            }
            val repsWeight = Regex("""^(\d+)\s*[x×X]\s*(\d+(?:\.\d+)?)\s*(?:kg)?$""", RegexOption.IGNORE_CASE).matchEntire(tok)
            if (repsWeight != null) {
                val reps = repsWeight.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 10
                val wKg = repsWeight.groupValues[2].toDoubleOrNull()?.let(::round1)
                result.add(ParsedSet(reps = reps, weightKg = wKg))
                continue
            }
            val repsOnly = Regex("""^(\d+)(?:\s*reps?)?$""", RegexOption.IGNORE_CASE).matchEntire(tok)
            if (repsOnly != null) {
                val reps = repsOnly.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 10
                result.add(ParsedSet(reps = reps, weightKg = null))
            }
        }
        return if (result.isNotEmpty()) result else listOf(ParsedSet(reps = 10, weightKg = null))
    }

    fun parseAiWorkoutMarkdown(markdown: String, catalog: List<CatalogLookup>): ParsedWorkoutDay? {
        val lines = markdown.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        var workoutName = "Imported Workout"
        val exercises = mutableListOf<ParsedExercise>()

        for (line in lines) {
            val headerMatch = Regex("""^#{1,3}\s*(?:Workout\s*:\s*)?(.+)$""", RegexOption.IGNORE_CASE).matchEntire(line)
            if (headerMatch != null) {
                workoutName = headerMatch.groupValues[1].trim()
                continue
            }
            val bulletMatch = Regex("""^[-*•]\s*(.+)$""").matchEntire(line) ?: continue
            val content = bulletMatch.groupValues[1].trim()
            val parts = if (content.contains('|')) {
                content.split('|', limit = 2)
            } else if (content.contains('—')) {
                content.split('—', limit = 2)
            } else {
                listOf(content, "")
            }
            val rawName = parts[0].trim()
            if (rawName.isEmpty()) continue
            val setsSpec = parts.getOrElse(1) { "" }.trim()
            val sets = parseSetsSpec(setsSpec)
            val match = resolveExerciseMatch(rawName, catalog)
            exercises.add(
                ParsedExercise(
                    exerciseId = match?.id ?: customIdFor(rawName),
                    displayName = match?.name ?: rawName,
                    note = if (match != null && normalizeName(match.name) != normalizeName(rawName)) rawName else "",
                    sets = sets,
                    isNewCustom = match == null,
                ),
            )
        }
        return if (exercises.isNotEmpty()) ParsedWorkoutDay(workoutName, exercises) else null
    }

    fun parseAiRoutineMarkdown(markdown: String, catalog: List<CatalogLookup>): ParsedRoutine? {
        val lines = markdown.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        var routineName = "Imported Routine"
        var currentDayName: String? = null
        var currentExercises = mutableListOf<ParsedExercise>()
        val days = mutableListOf<ParsedWorkoutDay>()

        fun flushDay() {
            val dName = currentDayName
            if (dName != null && currentExercises.isNotEmpty()) {
                days.add(ParsedWorkoutDay(dName, currentExercises.toList()))
            }
            currentExercises = mutableListOf()
        }

        for (line in lines) {
            val rHeader = Regex("""^#\s+Routine\s*:\s*(.+)$""", RegexOption.IGNORE_CASE).matchEntire(line)
            if (rHeader != null) {
                routineName = rHeader.groupValues[1].trim()
                continue
            }
            val dHeader = Regex("""^#{1,3}\s*Workout\s*:\s*(.+)$""", RegexOption.IGNORE_CASE).matchEntire(line)
                ?: Regex("""^##\s+(.+)$""").matchEntire(line)
            if (dHeader != null) {
                flushDay()
                currentDayName = dHeader.groupValues[1].trim()
                continue
            }
            val bulletMatch = Regex("""^[-*•]\s*(.+)$""").matchEntire(line) ?: continue
            if (currentDayName == null) currentDayName = "Workout 1"
            val content = bulletMatch.groupValues[1].trim()
            val parts = if (content.contains('|')) {
                content.split('|', limit = 2)
            } else if (content.contains('—')) {
                content.split('—', limit = 2)
            } else {
                listOf(content, "")
            }
            val rawName = parts[0].trim()
            if (rawName.isEmpty()) continue
            val sets = parseSetsSpec(parts.getOrElse(1) { "" }.trim())
            val match = resolveExerciseMatch(rawName, catalog)
            currentExercises.add(
                ParsedExercise(
                    exerciseId = match?.id ?: customIdFor(rawName),
                    displayName = match?.name ?: rawName,
                    note = if (match != null && normalizeName(match.name) != normalizeName(rawName)) rawName else "",
                    sets = sets,
                    isNewCustom = match == null,
                ),
            )
        }
        flushDay()
        return if (days.isNotEmpty()) ParsedRoutine(routineName, days) else null
    }

    /**
     * Parses a GymMane workout `.json` export cleanly across its common schemas
     * (name/title, exercises array with sets array or numeric sets + reps + optional weight).
     */
    fun parseGymManeWorkoutJson(jsonText: String, catalog: List<CatalogLookup>): ParsedWorkoutDay? {
        val root = runCatching { json.parseToJsonElement(jsonText).jsonObject }.getOrNull() ?: return null
        val workoutName = root.firstString("name", "title", "workoutName", "label")
            ?.takeIf { it.isNotBlank() } ?: "Imported Workout"
        val exArray: JsonArray = root["exercises"]?.jsonArray
            ?: root["items"]?.jsonArray
            ?: root["workout"]?.jsonObject?.get("exercises")?.jsonArray
            ?: return null

        val exercises = mutableListOf<ParsedExercise>()
        for (el in exArray) {
            val obj = el as? JsonObject ?: continue
            val rawName = obj.firstString("name", "exerciseName", "title")
                ?: obj["exercise"]?.jsonObject?.firstString("name", "title")
                ?: continue
            val note = obj.firstString("note", "notes") ?: ""
            val sets = parseJsonSets(obj)
            val match = resolveExerciseMatch(rawName, catalog)
            exercises.add(
                ParsedExercise(
                    exerciseId = match?.id ?: customIdFor(rawName),
                    displayName = match?.name ?: rawName,
                    note = note.ifBlank {
                        if (match != null && normalizeName(match.name) != normalizeName(rawName)) rawName else ""
                    },
                    sets = sets,
                    isNewCustom = match == null,
                ),
            )
        }
        return if (exercises.isNotEmpty()) ParsedWorkoutDay(workoutName, exercises) else null
    }

    private fun parseJsonSets(obj: JsonObject): List<ParsedSet> {
        val setsEl = obj["sets"]
        if (setsEl is JsonArray && setsEl.isNotEmpty()) {
            val parsed = setsEl.mapNotNull { item ->
                val s = item as? JsonObject ?: return@mapNotNull null
                val reps = s.firstInt("reps", "targetReps", "count") ?: 10
                val wKg = s.firstDouble("weightKg", "weight", "targetWeight")?.takeIf { it > 0.0 }?.let(::round1)
                ParsedSet(reps = reps.coerceAtLeast(1), weightKg = wKg)
            }
            if (parsed.isNotEmpty()) return parsed
        }
        val count = (obj.firstInt("sets", "setCount", "targetSets") ?: 3).coerceIn(1, 20)
        val reps = (obj.firstInt("reps", "targetReps", "repCount") ?: 10).coerceAtLeast(1)
        val wKg = obj.firstDouble("weightKg", "weight", "targetWeight")?.takeIf { it > 0.0 }?.let(::round1)
        return List(count) { ParsedSet(reps = reps, weightKg = wKg) }
    }

    private fun JsonObject.firstString(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { k -> this[k]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } }

    private fun JsonObject.firstInt(vararg keys: String): Int? =
        keys.firstNotNullOfOrNull { k -> this[k]?.jsonPrimitive?.intOrNull }

    private fun JsonObject.firstDouble(vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { k -> this[k]?.jsonPrimitive?.doubleOrNull }

    private fun customIdFor(name: String): String =
        "cx_" + normalizeName(name).replace(' ', '_').take(40)

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
}
