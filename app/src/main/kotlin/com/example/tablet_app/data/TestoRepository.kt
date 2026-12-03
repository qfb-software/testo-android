package com.example.tablet_app.data

import android.content.Context
import com.example.tablet_app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class TestoApiException(val statusCode: Int, override val message: String) : Exception(message)

class TestoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("testo_native", Context.MODE_PRIVATE)

    fun readToken(): String? = preferences.getString("access-token", null)

    fun saveToken(token: String) = preferences.edit().putString("access-token", token).apply()

    fun clearToken() = preferences.edit().remove("access-token").apply()

    fun savedBranchId(): Long? = preferences.getLong("branch-id", -1L).takeIf { it > 0 }

    fun saveBranchId(id: Long) = preferences.edit().putLong("branch-id", id).apply()

    fun readDraft(branchId: Long, formId: Long): Map<String, Any?> {
        val key = "draft.$branchId.$formId"
        val raw = preferences.getString(key, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().associateWith { id -> json.opt(id).takeUnless { it === JSONObject.NULL } }
        }.getOrDefault(emptyMap())
    }

    fun saveDraft(branchId: Long, formId: Long, answers: Map<String, Any?>) {
        val json = JSONObject()
        answers.forEach { (key, value) -> if (value != null) json.put(key, value) }
        preferences.edit().putString("draft.$branchId.$formId", json.toString()).apply()
    }

    fun saveDraftExplicit(branchId: Long, formId: Long, answers: Map<String, Any?>): Boolean {
        val json = JSONObject()
        answers.forEach { (key, value) -> if (value != null) json.put(key, value) }
        return preferences.edit().putString("draft.$branchId.$formId", json.toString()).commit()
    }

    fun clearDraft(branchId: Long, formId: Long) =
        preferences.edit().remove("draft.$branchId.$formId").apply()

    suspend fun login(email: String, password: String): SignedIn {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("device_name", "Testo Android tablet")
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

    suspend fun submit(token: String, branchId: Long, formId: Long, answers: Map<String, Any?>, shift: String?, notes: Map<String, String>, measurementMethods: Map<String, String>) {
        val encodedAnswers = JSONObject()
        answers.forEach { (id, answer) -> if (answer != null) encodedAnswers.put(id, answer) }
        request(
            "/tablet/branches/$branchId/forms/$formId/submit",
            method = "POST",
            body = JSONObject().put("answers", encodedAnswers).put("shift", shift).put("notes", JSONObject(notes)).put("measurement_methods", JSONObject(measurementMethods)),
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
