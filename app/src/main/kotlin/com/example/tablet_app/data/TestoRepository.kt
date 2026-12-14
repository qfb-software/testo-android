package com.example.tablet_app.data

import android.content.Context
import com.qfoodbeverage.qtesto.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class TestoApiException(val statusCode: Int, override val message: String) : Exception(message)

class TestoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("testo_native", Context.MODE_PRIVATE)

    fun readToken(): String? = preferences.getString("access-token", null)

    fun saveToken(token: String) = preferences.edit().putString("access-token", token).apply()

    fun clearToken() = preferences.edit().remove("access-token").apply()

    fun savedBranchId(): Long? = preferences.getLong("branch-id", -1L).takeIf { it > 0 }

    fun saveBranchId(id: Long) = preferences.edit().putLong("branch-id", id).apply()

    fun createDraft(branchId: Long, formId: Long, shift: String?, date: String, allowRepeat: Boolean, sourceSubmissionId: Long? = null): FormDraft {
        val id = UUID.randomUUID().toString()
        val createdAt = System.currentTimeMillis().toString()
        val value = JSONObject()
            .put("id", id).put("branch_id", branchId).put("form_id", formId)
            .put("shift", shift ?: JSONObject.NULL).put("date", date)
            .put("allow_repeat", allowRepeat).put("created_at", createdAt)
            .put("answers", JSONObject())
        if (sourceSubmissionId != null) value.put("source_submission_id", sourceSubmissionId)
        preferences.edit().putString(draftKey(branchId, formId, id), value.toString()).commit()
        return FormDraft(id, shift, date, allowRepeat, createdAt, sourceSubmissionId)
    }

    fun listDrafts(branchId: Long, formId: Long, date: String, shift: String?, branch: Branch? = null): List<FormDraft> {
        migrateLegacyDraft(branchId, formId)
        val prefix = "draft.$branchId.$formId."
        return preferences.all.entries.asSequence()
            .filter { it.key.startsWith(prefix) && it.value is String }
            .mapNotNull { (key, raw) -> runCatching { JSONObject(raw as String) }.getOrNull()?.let { json ->
                FormDraft(
                    id = json.optString("id", key.removePrefix(prefix)),
                    shift = json.optString("shift").takeIf { it.isNotBlank() && it != "null" },
                    date = json.optString("date"),
                    allowRepeat = json.optBoolean("allow_repeat", true),
                    createdAt = json.optString("created_at", "0"),
                    sourceSubmissionId = json.optLong("source_submission_id").takeIf { it > 0 },
                )
            } }
            .filter { it.isVisibleFor(date, branch) && (it.shift == null || shift == null || it.shift == shift) }
            .sortedBy { it.createdAt }
            .toList()
    }

    fun readDraft(branchId: Long, formId: Long, draftId: String): Map<String, Any?> =
        readDraftObject(branchId, formId, draftId)?.optJSONObject("answers")?.toAnyMap().orEmpty()

    fun saveDraft(branchId: Long, formId: Long, draftId: String, answers: Map<String, Any?>) {
        updateDraft(branchId, formId, draftId, answers)?.let { value ->
            preferences.edit().putString(draftKey(branchId, formId, draftId), value.toString()).apply()
        }
    }

    fun saveDraftExplicit(branchId: Long, formId: Long, draftId: String, answers: Map<String, Any?>): Boolean {
        val value = updateDraft(branchId, formId, draftId, answers) ?: return false
        return preferences.edit().putString(draftKey(branchId, formId, draftId), value.toString()).commit()
    }

    fun clearDraft(branchId: Long, formId: Long, draftId: String) {
        preferences.edit().remove(draftKey(branchId, formId, draftId)).apply()
    }

    private fun updateDraft(branchId: Long, formId: Long, draftId: String, answers: Map<String, Any?>): JSONObject? {
        val value = readDraftObject(branchId, formId, draftId) ?: return null
        val answerJson = JSONObject()
        answers.forEach { (key, answer) -> if (answer != null) answerJson.put(key, answer) }
        return value.put("answers", answerJson).put("updated_at", System.currentTimeMillis().toString())
    }

    private fun readDraftObject(branchId: Long, formId: Long, draftId: String): JSONObject? =
        preferences.getString(draftKey(branchId, formId, draftId), null)?.let { runCatching { JSONObject(it) }.getOrNull() }

    private fun migrateLegacyDraft(branchId: Long, formId: Long) {
        val legacyKey = "draft.$branchId.$formId"
        val raw = preferences.getString(legacyKey, null) ?: return
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis().toString()
        val legacyAnswers = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
        val migrated = JSONObject()
            .put("id", id).put("branch_id", branchId).put("form_id", formId)
            .put("shift", JSONObject.NULL).put("date", "").put("allow_repeat", true)
            .put("created_at", now).put("answers", legacyAnswers)
        preferences.edit().putString(draftKey(branchId, formId, id), migrated.toString()).remove(legacyKey).commit()
    }

    private fun draftKey(branchId: Long, formId: Long, draftId: String) = "draft.$branchId.$formId.$draftId"

    suspend fun login(email: String, password: String): SignedIn {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("device_name", "QSafeCheck Android tablet")
        val result = request("/mobile/login", method = "POST", body = body)
        val token = result.getString("token")
        val user = result.getJSONObject("user").toSessionUser()
        saveToken(token)
        return SignedIn(token, user)
    }

    suspend fun me(token: String): SessionUser = request("/me", token = token).toSessionUser()

    suspend fun branches(token: String): List<Branch> = withContext(Dispatchers.IO) {
        requestBlocking("/branches", token = token).let { json ->
            when {
                json.has("items") -> json.getJSONArray("items")
                else -> JSONArray(json.optString("__array", "[]"))
            }.objects().map(JSONObject::toBranch)
        }
    }

    suspend fun forms(token: String, branchId: Long): FormList {
        val result = request("/tablet/branches/$branchId/forms", token = token)
        val forms = result.optJSONArray("forms") ?: JSONArray()
        return FormList(
            date = result.optString("date"),
            forms = forms.objects().map(JSONObject::toChecklistForm),
        )
    }

    suspend fun completedForms(token: String, branchId: Long, date: String, currentForms: List<ChecklistForm>): FormList {
        val result = request("/reports?date=$date&branch_id=$branchId", token = token)
        val branch = result.optJSONArray("branches")?.objects()?.firstOrNull { it.optLong("branch_id") == branchId }
            ?: return FormList(date, emptyList())
        val currentById = currentForms.associateBy(ChecklistForm::id)
        val forms = branch.optJSONArray("forms")?.objects().orEmpty().mapNotNull { reportForm ->
            val formId = reportForm.optLong("id")
            val history = reportForm.optJSONObject("submission_history_by_shift") ?: JSONObject()
            val submissions = history.keys().asSequence().flatMap { shift ->
                val entries = history.optJSONArray(shift) ?: JSONArray()
                entries.objects().asSequence().map { entry ->
                    val answers = entry.optJSONObject("answers") ?: JSONObject()
                    CompletedSubmission(
                        id = entry.optLong("id"),
                        shift = shift,
                        user = entry.nullableString("user"),
                        answers = answers.toAnyMap().filterKeys { it != "__measurement_methods" },
                        notes = entry.optJSONObject("notes")?.let { notes ->
                            notes.keys().asSequence().associateWith(notes::optString)
                        }.orEmpty(),
                        measurementMethods = answers.optJSONObject("__measurement_methods")?.let { methods ->
                            methods.keys().asSequence().associateWith(methods::optString)
                        }.orEmpty(),
                        submittedAt = entry.nullableString("submitted_at"),
                    )
                }
            }.sortedBy { it.submittedAt.orEmpty() }.toList()
            if (submissions.isEmpty()) return@mapNotNull null

            val base = currentById[formId]
            val fields = base?.fields ?: history.keys().asSequence()
                .mapNotNull { history.optJSONArray(it)?.objects()?.firstOrNull()?.optJSONArray("answer_rows") }
                .firstOrNull()?.objects().orEmpty().map { row ->
                    FormField(
                        id = row.optString("id"),
                        label = row.optString("label", row.optString("id")),
                        type = "text",
                        required = false,
                        unit = row.nullableString("unit"),
                    )
                }
            val shifts = reportForm.optJSONArray("shifts")?.let { values ->
                List(values.length()) { index -> values.optString(index) }
            }.orEmpty()
            val latestByShift = submissions.groupBy { it.shift ?: "Belirtilmemiş" }
                .mapValues { (_, entries) -> entries.last() }
            val countsByShift = submissions.groupBy { it.shift ?: "Belirtilmemiş" }.mapValues { it.value.size }
            val isOptional = reportForm.optString("form_mode") == "optional"

            if (base != null) {
                base.copy(
                    title = reportForm.optString("title", base.title),
                    optional = isOptional,
                    shifts = shifts,
                    completed = true,
                    completedShifts = submissions.mapNotNull(CompletedSubmission::shift).distinct(),
                    submissionsByShift = latestByShift,
                    submissionCountByShift = countsByShift,
                    submissions = submissions,
                    drafts = emptyList(),
                )
            } else {
                ChecklistForm(
                    id = formId,
                    title = reportForm.optString("title", "Form"),
                    folder = "Genel",
                    category = "Genel",
                    shifts = shifts,
                    optional = isOptional,
                    fields = fields,
                    completed = true,
                    completedShifts = submissions.mapNotNull(CompletedSubmission::shift).distinct(),
                    submissionsByShift = latestByShift,
                    submissionCountByShift = countsByShift,
                    submissions = submissions,
                )
            }
        }
        return FormList(date, forms)
    }

    suspend fun documents(token: String): List<TrainingDocument> = withContext(Dispatchers.IO) {
        val response = requestBlockingArray("/documents", token)
        response.objects().map { item ->
            TrainingDocument(
                id = item.getLong("id"),
                title = item.optString("title"),
                fileName = item.optString("original_name", "Eğitim belgesi"),
                mimeType = item.optString("mime_type", "application/octet-stream"),
            )
        }
    }

    suspend fun submit(token: String, branchId: Long, formId: Long, answers: Map<String, Any?>, shift: String?, notes: Map<String, String>, measurementMethods: Map<String, String>, allowRepeat: Boolean = false, carrySubmissionId: Long? = null) {
        val encodedAnswers = JSONObject()
        answers.forEach { (id, answer) -> if (answer != null) encodedAnswers.put(id, answer) }
        request(
            "/tablet/branches/$branchId/forms/$formId/submit",
            method = "POST",
            body = JSONObject().put("answers", encodedAnswers).put("shift", shift).put("notes", JSONObject(notes)).put("measurement_methods", JSONObject(measurementMethods)).put("repeat", allowRepeat).apply { carrySubmissionId?.let { put("carry_submission_id", it) } },
            token = token,
        )
    }

    suspend fun downloadDocument(token: String, documentId: Long): Pair<ByteArray, String?> = withContext(Dispatchers.IO) {
        val connection = URL("${BuildConfig.API_BASE_URL}/documents/$documentId/download").openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "*/*")
        connection.setRequestProperty("Authorization", "Bearer $token")
        try {
            if (connection.responseCode !in 200..299) {
                val message = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    ?.let { runCatching { JSONObject(it).optString("message") }.getOrNull() }
                    .orEmpty().ifBlank { "Dosya indirilemedi (${connection.responseCode})." }
                throw TestoApiException(connection.responseCode, message)
            }
            connection.inputStream.use { it.readBytes() } to connection.contentType
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        token: String? = readToken(),
    ): JSONObject = withContext(Dispatchers.IO) { requestBlocking(path, method, body, token) }

    private fun requestBlocking(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        token: String? = readToken(),
    ): JSONObject {
        val connection = URL("${BuildConfig.API_BASE_URL}$path").openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/json")
        if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val content = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(content).optString("message") }.getOrNull()
                    .orEmpty().ifBlank { "Sunucu isteği başarısız oldu ($status)." }
                throw TestoApiException(status, message)
            }
            if (content.isBlank()) return JSONObject()
            val trimmed = content.trimStart()
            return if (trimmed.startsWith("[")) JSONObject().put("__array", content) else JSONObject(content)
        } finally {
            connection.disconnect()
        }
    }

    private fun requestBlockingArray(path: String, token: String): JSONArray {
        val response = requestBlocking(path, token = token)
        return if (response.has("__array")) JSONArray(response.getString("__array"))
        else response.optJSONArray("items") ?: JSONArray()
    }
}
