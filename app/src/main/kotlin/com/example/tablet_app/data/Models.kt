package com.example.tablet_app.data

import org.json.JSONArray
import org.json.JSONObject

data class Branch(
    val id: Long,
    val name: String,
    val timezone: String,
    val isInternational: Boolean = false,
    val shiftSchedule: Map<String, ShiftHours> = emptyMap(),
)

data class ShiftHours(val start: String, val end: String)

fun Branch.isShiftOpen(shift: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val hours = shiftSchedule[shift] ?: return true
    return runCatching {
        val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(timezone)).apply { timeInMillis = nowMillis }
        val localTime = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
        val start = hours.start.toMinuteOfDay()
        val end = hours.end.toMinuteOfDay()
        if (start < end) localTime >= start && localTime < end else localTime >= start || localTime < end
    }.getOrDefault(true)
}

fun Branch.activeShift(shifts: Collection<String>, nowMillis: Long = System.currentTimeMillis()): String? =
    shifts.sorted().firstOrNull { isShiftOpen(it, nowMillis) }

fun Branch.shiftBoundaryKey(shifts: Collection<String>, nowMillis: Long = System.currentTimeMillis()): String {
    val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
        .apply { timeZone = java.util.TimeZone.getTimeZone(timezone) }
        .format(java.util.Date(nowMillis))
    return "$date|${activeShift(shifts, nowMillis)}"
}

fun Branch.defaultShift(shifts: Collection<String>, previous: String?, nowMillis: Long = System.currentTimeMillis()): String? {
    if (previous != null && previous in shifts && isShiftOpen(previous, nowMillis)) return previous
    return activeShift(shifts, nowMillis) ?: previous?.takeIf(shifts::contains) ?: shifts.sorted().firstOrNull()
}

fun Branch.isOvernightCarryWindow(shift: String, nowMillis: Long = System.currentTimeMillis()): Boolean = runCatching {
    val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(timezone)).apply { timeInMillis = nowMillis }
    val localTime = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
    val hours = shiftSchedule[shift] ?: return false
    val start = hours.start.toMinuteOfDay()
    val end = hours.end.toMinuteOfDay()
    start >= end && localTime < end
}.getOrDefault(false)

private fun String.toMinuteOfDay(): Int {
    val parts = split(':')
    require(parts.size == 2)
    val hour = parts[0].toInt()
    val minute = parts[1].toInt()
    require(hour in 0..23 && minute in 0..59)
    return hour * 60 + minute
}

data class TrainingDocument(
    val id: Long,
    val title: String,
    val fileName: String,
    val mimeType: String,
)

data class FormField(
    val id: String,
    val label: String,
    val type: String,
    val required: Boolean,
    val helpText: String? = null,
    val unit: String? = null,
    val options: List<String> = emptyList(),
    val sourceOptions: List<String> = options,
    val warningMin: Double? = null,
    val warningMax: Double? = null,
    val alarmMin: Double? = null,
    val alarmMax: Double? = null,
    val correctiveAction: String? = null,
    val visibleIfId: String? = null,
    val visibleIfValue: Any? = null,
    val rules: List<FormRule> = emptyList(),
    val measurementMethods: List<String> = emptyList(),
)

data class FormRule(val name: String, val operator: String, val value: Any?, val severity: String, val action: String?)

data class ChecklistForm(
    val id: Long,
    val title: String,
    val englishTitle: String? = null,
    val folder: String,
    val englishFolder: String? = null,
    val category: String,
    val englishCategory: String? = null,
    val shifts: List<String>,
    val optional: Boolean,
    val fields: List<FormField>,
    val englishFields: List<FormField> = emptyList(),
    val completed: Boolean,
    val completedShifts: List<String> = emptyList(),
    val submissionsByShift: Map<String, CompletedSubmission> = emptyMap(),
    val submissionCountByShift: Map<String, Int> = emptyMap(),
    val submissions: List<CompletedSubmission> = emptyList(),
    val drafts: List<FormDraft> = emptyList(),
) {
    val hasDraft: Boolean get() = drafts.isNotEmpty()
    fun localized(english: Boolean): ChecklistForm = if (english) {
        copy(
            title = englishTitle?.takeIf(String::isNotBlank) ?: title,
            folder = englishFolder?.takeIf(String::isNotBlank) ?: folder,
            category = englishCategory?.takeIf(String::isNotBlank) ?: category,
            fields = englishFields,
        )
    } else this
}

data class FormDraft(
    val id: String,
    val shift: String?,
    val date: String,
    val allowRepeat: Boolean,
    val createdAt: String,
    val sourceSubmissionId: Long? = null,
)

fun FormDraft.isVisibleFor(date: String, branch: Branch?, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (sourceSubmissionId != null && this.date <= date) return true
    if (this.date.isBlank() || this.date == date) return true
    if (sourceSubmissionId != null || branch == null) return false
    val draftShift = shift ?: return false
    return runCatching {
        val formatter = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).apply { isLenient = false }
        val currentDate = formatter.parse(date) ?: return@runCatching false
        val previous = java.util.Calendar.getInstance().apply { time = currentDate; add(java.util.Calendar.DAY_OF_YEAR, -1) }.time
        this.date == formatter.format(previous) && branch.isShiftOpen(draftShift, nowMillis) && branch.isOvernightCarryWindow(draftShift, nowMillis)
    }.getOrDefault(false)
}

fun Collection<ChecklistForm>.availableShifts(): Set<String> {
    val carry = any { form -> form.fields.any { it.type == "end" } }
    return (flatMap(ChecklistForm::shifts) + if (carry) listOf("1. Vardiya", "2. Vardiya") else emptyList()).toSet()
}

data class CompletedSubmission(
    val answers: Map<String, Any?>,
    val notes: Map<String, String>,
    val measurementMethods: Map<String, String>,
    val submittedAt: String?,
    val id: Long = 0,
    val shift: String? = null,
    val user: String? = null,
)

data class FormList(val date: String, val forms: List<ChecklistForm>)

data class SessionUser(val id: Long, val name: String, val email: String, val role: String)

data class SignedIn(val token: String, val user: SessionUser)

internal fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

internal fun JSONObject.nullableString(key: String): String? =
    if (isNull(key) || !has(key)) null else optString(key).takeIf(String::isNotBlank)

internal fun JSONObject.toBranch() = Branch(
    id = getLong("id"),
    name = getString("name"),
    timezone = optString("timezone", "Europe/Istanbul"),
    isInternational = optString("branch_type") == "international",
    shiftSchedule = optJSONObject("shift_schedule")?.let { schedule ->
        schedule.keys().asSequence().mapNotNull { shift ->
            schedule.optJSONObject(shift)?.let { hours ->
                val start = hours.optString("start").takeIf(String::isNotBlank) ?: return@let null
                val end = hours.optString("end").takeIf(String::isNotBlank) ?: return@let null
                shift to ShiftHours(start, end)
            }
        }.toMap()
    }.orEmpty(),
)

internal fun JSONObject.toSessionUser() = SessionUser(
    id = getLong("id"),
    name = optString("name"),
    email = optString("email"),
    role = optString("role"),
)

internal fun JSONObject.toChecklistForm(): ChecklistForm {
    val metadata = optJSONObject("metadata") ?: JSONObject()
    val folder = nullableString("folder")?.takeUnless { it == "null" } ?: "Genel"
    val category = nullableString("category")
        ?: metadata.nullableString("category")
        ?: metadata.nullableString("tablet_group")
        ?: folder
    val englishFolder = nullableString("folder_translation")
    val englishCategory = nullableString("category_translation")
    val fields = (optJSONArray("fields") ?: JSONArray()).objects().map { field ->
        FormField(
            id = field.getString("id"),
            label = field.optString("label", field.optString("id")),
            type = field.optString("type", "text"),
            required = field.optBoolean("required", false),
            helpText = field.nullableString("help_text"),
            unit = field.nullableString("unit"),
            alarmMin = if (field.has("alarm_min") && !field.isNull("alarm_min")) field.optDouble("alarm_min").takeIf { it.isFinite() } else null,
            alarmMax = if (field.has("alarm_max") && !field.isNull("alarm_max")) field.optDouble("alarm_max").takeIf { it.isFinite() } else null,
            correctiveAction = field.nullableString("corrective_action"),
            visibleIfId = field.optJSONObject("visible_if")?.nullableString("field_id"),
            visibleIfValue = field.optJSONObject("visible_if")?.let { condition ->
                condition.opt("equals")?.takeUnless { it === JSONObject.NULL }
            },
            rules = (field.optJSONArray("rules") ?: JSONArray()).objects().map { rule ->
                FormRule(rule.optString("name"), rule.optString("operator"), rule.opt("value"), rule.optString("severity", "warning"), rule.nullableString("action"))
            },
            warningMin = if (field.has("warning_min") && !field.isNull("warning_min")) field.optDouble("warning_min").takeIf { it.isFinite() } else null,
            warningMax = if (field.has("warning_max") && !field.isNull("warning_max")) field.optDouble("warning_max").takeIf { it.isFinite() } else null,
            options = (field.optJSONArray("options") ?: JSONArray())
                .let { list -> List(list.length()) { index -> list.getString(index) } },
            measurementMethods = (field.optJSONArray("measurement_methods") ?: JSONArray())
                .let { list -> List(list.length()) { index -> list.getString(index) } },
        )
    }
    val english = optJSONObject("translations")?.optJSONObject("EN")
    val englishFieldRows = (english?.optJSONArray("fields") ?: JSONArray()).objects()
    val englishFields = fields.map { field ->
        val translation = englishFieldRows.firstOrNull { it.optString("id") == field.id }
        field.copy(
            label = translation?.optString("label")?.takeIf(String::isNotBlank) ?: field.label,
            helpText = translation?.nullableString("help_text")?.takeIf(String::isNotBlank) ?: field.helpText,
            correctiveAction = translation?.nullableString("corrective_action")?.takeIf(String::isNotBlank) ?: field.correctiveAction,
            measurementMethods = (translation?.optJSONArray("measurement_methods") ?: JSONArray()).let { list ->
                if (list.length() == 0) field.measurementMethods else List(list.length()) { index -> list.getString(index) }
            },
            options = (translation?.optJSONArray("options") ?: JSONArray()).let { list ->
                if (list.length() == 0) field.options else field.options.mapIndexed { index, option ->
                    list.optString(index).takeIf(String::isNotBlank) ?: option
                }
            },
        )
    }
    val submissionsByShift = optJSONObject("submissions_by_shift")?.let { submissions ->
        submissions.keys().asSequence().associateWith { shift ->
            val submission = submissions.optJSONObject(shift) ?: JSONObject()
            val answers = submission.optJSONObject("answers") ?: JSONObject()
            CompletedSubmission(
                answers = answers.toAnyMap().filterKeys { it != "__measurement_methods" },
                notes = submission.optJSONObject("notes")?.toStringMap().orEmpty(),
                measurementMethods = answers.optJSONObject("__measurement_methods")?.toStringMap().orEmpty(),
                submittedAt = submission.nullableString("submitted_at"),
            )
        }
    }.orEmpty()
    val submissionCountByShift = optJSONObject("submission_count_by_shift")?.let { counts ->
        counts.keys().asSequence().associateWith { shift -> counts.optInt(shift, 0) }
    }.orEmpty()
    val submissionArray = optJSONArray("submissions")
    val submissionHistory = (submissionArray ?: JSONArray()).objects().mapIndexed { index, entry ->
        val answers = entry.optJSONObject("answers") ?: JSONObject()
        CompletedSubmission(
            // Some older API responses omit submission IDs. Giving those rows
            // the same default ID (0) made repeat submissions collapse in the
            // Android lists, especially when a carry-over form had several rows.
            id = entry.optLong("id").takeIf { it != 0L } ?: -(index + 1L),
            shift = entry.nullableString("shift"),
            user = entry.nullableString("user"),
            answers = answers.toAnyMap().filterKeys { it != "__measurement_methods" },
            notes = entry.optJSONObject("notes")?.toStringMap().orEmpty(),
            measurementMethods = answers.optJSONObject("__measurement_methods")?.toStringMap().orEmpty(),
            submittedAt = entry.nullableString("submitted_at"),
        )
    }.ifEmpty {
        if (submissionArray != null) emptyList() else submissionsByShift.entries.mapIndexed { index, (shift, submission) ->
            submission.copy(id = -(index + 1L), shift = shift)
        }
    }
    return ChecklistForm(
        id = getLong("id"),
        title = optString("title"),
        englishTitle = english?.optString("title")?.takeIf(String::isNotBlank),
        folder = folder,
        englishFolder = englishFolder,
        category = category,
        englishCategory = englishCategory,
        optional = metadata.optString("form_mode") == "optional",
        shifts = (metadata.optJSONArray("shifts") ?: JSONArray())
            .let { list -> List(list.length()) { index -> list.getString(index) } },
        fields = fields,
        englishFields = englishFields,
        completed = optBoolean("completed", false),
        completedShifts = (optJSONArray("completed_shifts") ?: JSONArray()).let { list -> List(list.length()) { index -> list.getString(index) } },
        submissionsByShift = submissionsByShift,
        submissionCountByShift = submissionCountByShift,
        submissions = submissionHistory,
    )
}

internal fun JSONObject.toAnyMap(): Map<String, Any?> = keys().asSequence().associateWith { key ->
    opt(key).let { if (it === JSONObject.NULL) null else it }
}

private fun JSONObject.toStringMap(): Map<String, String> = keys().asSequence().associateWith { key -> optString(key) }

internal fun FormField.isVisible(answers: Map<String, Any?>): Boolean = visibleIfId == null || answers[visibleIfId] == visibleIfValue

internal fun FormField.isVisible(answers: Map<String, Any?>, fields: List<FormField>): Boolean =
    isVisible(answers, fields, mutableSetOf())

private fun FormField.isVisible(
    answers: Map<String, Any?>,
    fields: List<FormField>,
    visiting: MutableSet<String>,
): Boolean {
    val sourceId = visibleIfId ?: return true
    if (!visiting.add(id)) return false
    val source = fields.firstOrNull { it.id == sourceId } ?: return false
    val sourceVisible = source.isVisible(answers, fields, visiting)
    visiting.remove(id)
    val answer = answers[sourceId]
    val matches = if (source.type == "product" && visibleIfValue == null) {
        answer != null && answer.toString().isNotBlank()
    } else {
        answer == visibleIfValue
    }
    return sourceVisible && answers.containsKey(sourceId) && matches
}
