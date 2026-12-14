package com.example.tablet_app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tablet_app.data.Branch
import com.example.tablet_app.data.ChecklistForm
import com.example.tablet_app.data.FormField
import com.example.tablet_app.data.FormDraft
import com.example.tablet_app.data.isVisible
import com.example.tablet_app.data.availableShifts
import com.example.tablet_app.data.defaultShift
import com.example.tablet_app.data.shiftBoundaryKey
import com.example.tablet_app.data.SessionUser
import com.example.tablet_app.data.TestoApiException
import com.example.tablet_app.data.TestoRepository
import com.example.tablet_app.data.TrainingDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TabletState(
    val booting: Boolean = true,
    val busy: Boolean = false,
    val loading: Boolean = false,
    val token: String? = null,
    val user: SessionUser? = null,
    val branches: List<Branch> = emptyList(),
    val branch: Branch? = null,
    val isEnglish: Boolean = false,
    val forms: List<ChecklistForm> = emptyList(),
    val date: String = "",
    val completedForms: List<ChecklistForm> = emptyList(),
    val completedDate: String = "",
    val completedLoading: Boolean = false,
    val selectedShift: String? = null,
    val documents: List<TrainingDocument> = emptyList(),
    val answers: Map<String, Any?> = emptyMap(),
    val error: String? = null,
    val notice: String? = null,
)

class TabletViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TestoRepository(application)
    private val mutableState = MutableStateFlow(TabletState())
    val state: StateFlow<TabletState> = mutableState.asStateFlow()
    private var branchRequestVersion = 0L
    private var observedShiftBoundary: String? = null
    private var boundaryRefreshInFlight = false

    init {
        viewModelScope.launch { restoreSession() }
    }

    private suspend fun restoreSession() {
        val token = repository.readToken()
        if (token == null) {
            mutableState.update { it.copy(booting = false) }
            return
        }
        mutableState.update { it.copy(token = token, loading = true) }
        try {
            val user = repository.me(token)
            mutableState.update { it.copy(user = user) }
            refreshBranchData(showLoader = false)
        } catch (error: Exception) {
            handleError(error)
            if (error is TestoApiException && error.statusCode == 401) repository.clearToken()
        } finally {
            mutableState.update { it.copy(booting = false, loading = false) }
        }
    }

    fun login(email: String, password: String) {
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, error = null) }
            try {
                val session = repository.login(email.trim(), password)
                mutableState.update { it.copy(token = session.token, user = session.user) }
                refreshBranchData(showLoader = true)
            } catch (error: Exception) {
                handleError(error)
            } finally {
                mutableState.update { it.copy(busy = false, loading = false) }
            }
        }
    }

    fun logout() {
        observedShiftBoundary = null
        boundaryRefreshInFlight = false
        repository.clearToken()
        mutableState.value = TabletState(booting = false)
    }

    fun refreshBranchData() {
        viewModelScope.launch { refreshBranchData(showLoader = true) }
    }

    fun loadCompletedForms(date: String) {
        val snapshot = mutableState.value
        val token = snapshot.token ?: return
        val branch = snapshot.branch ?: return
        if (snapshot.completedLoading && snapshot.completedDate == date) return
        mutableState.update { it.copy(completedForms = emptyList(), completedDate = date, completedLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val result = repository.completedForms(token, branch.id, date, snapshot.forms)
                if (mutableState.value.branch?.id != branch.id || mutableState.value.token != token || mutableState.value.completedDate != date) return@launch
                mutableState.update { state ->
                    state.copy(completedForms = result.forms, completedDate = result.date, completedLoading = false)
                }
            } catch (error: Exception) {
                if (mutableState.value.branch?.id == branch.id && mutableState.value.completedDate == date) {
                    handleError(error)
                    mutableState.update { it.copy(completedLoading = false) }
                }
            }
        }
    }

    fun refreshIfShiftBoundaryChanged() {
        val snapshot = mutableState.value
        if (snapshot.loading || snapshot.busy || boundaryRefreshInFlight) return
        val branch = snapshot.branch ?: return
        val shifts = snapshot.forms.availableShifts()
        val now = System.currentTimeMillis()
        val key = runCatching { branch.shiftBoundaryKey(shifts, now) }.getOrNull() ?: return
        if (observedShiftBoundary != null && observedShiftBoundary != key) {
            boundaryRefreshInFlight = true
            viewModelScope.launch {
                try { refreshBranchData(showLoader = false) }
                finally { boundaryRefreshInFlight = false }
            }
        }
    }

    private suspend fun refreshBranchData(showLoader: Boolean) {
        val token = mutableState.value.token ?: return
        val requestVersion = ++branchRequestVersion
        if (showLoader) mutableState.update { it.copy(loading = true, error = null) }
        try {
            val branches = repository.branches(token)
            if (requestVersion != branchRequestVersion) return
            val preferredId = mutableState.value.branch?.id ?: repository.savedBranchId()
            val selected = branches.firstOrNull { it.id == preferredId } ?: branches.firstOrNull()
            selected?.let { repository.saveBranchId(it.id) }
            mutableState.update { it.copy(branches = branches, branch = selected) }
            if (selected != null) loadBranchForms(token, selected, requestVersion)
        } catch (error: Exception) {
            if (requestVersion == branchRequestVersion) handleError(error)
        } finally {
            if (showLoader && requestVersion == branchRequestVersion) mutableState.update { it.copy(loading = false) }
        }
    }

    fun changeBranch(branch: Branch) {
        if (mutableState.value.branch?.id == branch.id) return
        val requestVersion = ++branchRequestVersion
        repository.saveBranchId(branch.id)
        observedShiftBoundary = null
        mutableState.update {
            it.copy(
                branch = branch,
                isEnglish = false,
                forms = emptyList(),
                completedForms = emptyList(),
                completedDate = "",
                completedLoading = false,
                answers = emptyMap(),
                selectedShift = null,
                loading = true,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val token = mutableState.value.token ?: return@launch
                loadBranchForms(token, branch, requestVersion)
            } catch (error: Exception) {
                if (requestVersion == branchRequestVersion) handleError(error)
            } finally {
                if (requestVersion == branchRequestVersion) mutableState.update { it.copy(loading = false) }
            }
        }
    }

    private suspend fun loadBranchForms(token: String, branch: Branch, requestVersion: Long = branchRequestVersion) {
        val result = repository.forms(token, branch.id)
        if (requestVersion != branchRequestVersion || mutableState.value.branch?.id != branch.id) return
        val availableShifts = result.forms.availableShifts()
        val selectedShift = branch.defaultShift(availableShifts, mutableState.value.selectedShift)
        val formsWithDrafts = result.forms.map { form ->
            form.copy(drafts = repository.listDrafts(branch.id, form.id, result.date, null, branch))
        }
        observedShiftBoundary = runCatching { branch.shiftBoundaryKey(availableShifts) }.getOrNull()
        mutableState.update {
            it.copy(forms = formsWithDrafts, date = result.date, selectedShift = selectedShift)
        }
    }

    fun selectShift(shift: String?) = mutableState.update { it.copy(selectedShift = shift) }

    fun selectLanguage(english: Boolean) = mutableState.update {
        it.copy(isEnglish = english)
    }

    fun loadDocuments() {
        viewModelScope.launch {
            val token = mutableState.value.token ?: return@launch
            mutableState.update { it.copy(loading = true, error = null) }
            try {
                mutableState.update { it.copy(documents = repository.documents(token)) }
            } catch (error: Exception) {
                handleError(error)
            } finally {
                mutableState.update { it.copy(loading = false) }
            }
        }
    }

    fun createDraft(form: ChecklistForm, allowRepeat: Boolean, sourceSubmission: com.example.tablet_app.data.CompletedSubmission? = null): FormDraft? {
        val snapshot = mutableState.value
        val branch = snapshot.branch ?: return null
        val existingCarryDraft = sourceSubmission?.let { source ->
            repository.listDrafts(branch.id, form.id, snapshot.date, null, branch)
                .firstOrNull { it.sourceSubmissionId == source.id }
        }
        if (existingCarryDraft != null) return existingCarryDraft
        // Only a tapped open submission is continued. This keeps multiple
        // simultaneous thawing records independent instead of merging them.
        val continuationSource = sourceSubmission
        val draft = repository.createDraft(branch.id, form.id, snapshot.selectedShift, snapshot.date, allowRepeat, continuationSource?.id)
        continuationSource?.let {
            val carriedAnswers = it.answers.toMutableMap().apply {
                it.notes.forEach { (id, note) -> put("__note__$id", note) }
                it.measurementMethods.forEach { (id, method) -> put("__measurement_method__$id", method) }
            }
            repository.saveDraft(branch.id, form.id, draft.id, carriedAnswers)
        }
        mutableState.update { state -> state.copy(forms = state.forms.map { if (it.id == form.id) it.copy(drafts = it.drafts + draft) else it }) }
        return draft
    }

    fun beginForm(form: ChecklistForm, draftId: String) {
        val snapshot = mutableState.value
        val branchId = snapshot.branch?.id ?: return
        val answers = repository.readDraft(branchId, form.id, draftId)
        mutableState.update { it.copy(answers = answers, error = null, notice = null) }
    }

    fun answer(form: ChecklistForm, draftId: String, field: FormField, value: Any?) {
        val current = mutableState.value.answers
        val candidate = current + (field.id to value)
        val newlyHidden = form.fields.filter { !it.isVisible(candidate, form.fields) }
        val updated = candidate.toMutableMap().apply {
            newlyHidden.forEach { hidden ->
                remove(hidden.id)
                remove("__note__${hidden.id}")
                remove("__measurement_method__${hidden.id}")
            }
        }.toMap()
        mutableState.update { it.copy(answers = updated, error = null) }
        val branchId = mutableState.value.branch?.id ?: return
        repository.saveDraft(branchId, form.id, draftId, updated)
    }

    fun updateNote(form: ChecklistForm, draftId: String, field: FormField, value: String) {
        val updated = mutableState.value.answers + ("__note__${field.id}" to value)
        mutableState.update { it.copy(answers = updated, error = null) }
        val branchId = mutableState.value.branch?.id ?: return
        repository.saveDraft(branchId, form.id, draftId, updated)
    }

    fun saveDraft(form: ChecklistForm, draftId: String) {
        val snapshot = mutableState.value
        val branchId = snapshot.branch?.id ?: return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { repository.saveDraftExplicit(branchId, form.id, draftId, snapshot.answers) }
            mutableState.update {
                if (saved) it.copy(
                    notice = "Taslak kaydedildi.",
                    error = null,
                )
                else it.copy(error = "Taslak kaydedilemedi. Tekrar deneyin.")
            }
        }
    }

    fun pauseForm() {
        mutableState.update { it.copy(answers = emptyMap(), error = null) }
    }

    suspend fun submit(form: ChecklistForm, draftId: String, allowRepeat: Boolean = false): Boolean {
        val snapshot = mutableState.value
        val branch = snapshot.branch ?: return false
        val missing = form.fields.firstOrNull { field ->
            field.isVisible(snapshot.answers, form.fields) && ((field.required && field.type != "end" && (!snapshot.answers.containsKey(field.id) || snapshot.answers[field.id] == null || snapshot.answers[field.id] == "")) || (field.measurementMethods.isNotEmpty() && snapshot.answers["__measurement_method__${field.id}"] !in field.measurementMethods))
        }
        if (missing != null) {
            val prompt = if (missing.measurementMethods.isNotEmpty() && snapshot.answers["__measurement_method__${missing.id}"] !in missing.measurementMethods) "‘${missing.label}’ için ölçüm şeklini seçin." else "‘${missing.label}’ sorusunu yanıtlayın."
            mutableState.update { it.copy(error = prompt) }
            return false
        }

        val normalized = try {
            form.fields.filter { it.isVisible(snapshot.answers, form.fields) }.mapNotNull { field ->
                val answer = snapshot.answers[field.id] ?: return@mapNotNull null
                field.id to when (field.type) {
                    "number", "temperature" -> (answer as? Number)?.toDouble() ?: answer.toString().replace(',', '.').toDouble()
                    "checkbox" -> answer as? Boolean ?: (answer.toString().toBooleanStrictOrNull() ?: false)
                    else -> answer.toString()
                }
            }.toMap()
        } catch (_: NumberFormatException) {
            mutableState.update { it.copy(error = "Sayı alanlarına geçerli bir değer girin.") }
            return false
        }

        mutableState.update { it.copy(busy = true, error = null) }
        return try {
            val token = snapshot.token ?: return false
            val notes = form.fields.filter { it.isVisible(snapshot.answers, form.fields) }.mapNotNull { field ->
                (snapshot.answers["__note__${field.id}"] as? String)?.takeIf { it.isNotBlank() }?.let { field.id to it }
            }.toMap()
            val measurementMethods = form.fields.filter { it.isVisible(snapshot.answers, form.fields) && it.measurementMethods.isNotEmpty() }.mapNotNull { field ->
                (snapshot.answers["__measurement_method__${field.id}"] as? String)?.takeIf { it in field.measurementMethods }?.let { field.id to it }
            }.toMap()
            val sourceSubmissionId = form.drafts.firstOrNull { it.id == draftId }?.sourceSubmissionId
            repository.submit(token, branch.id, form.id, normalized, snapshot.selectedShift, notes, measurementMethods, allowRepeat, sourceSubmissionId)
            repository.clearDraft(branch.id, form.id, draftId)
            mutableState.update { it.copy(answers = emptyMap(), notice = "Form başarıyla gönderildi.") }
            loadBranchForms(token, branch, branchRequestVersion)
            true
        } catch (error: Exception) {
            handleError(error)
            false
        } finally {
            mutableState.update { it.copy(busy = false) }
        }
    }

    suspend fun downloadDocument(document: TrainingDocument): Pair<ByteArray, String?>? {
        val token = mutableState.value.token ?: return null
        return try {
            repository.downloadDocument(token, document.id)
        } catch (error: Exception) {
            handleError(error)
            null
        }
    }

    fun clearMessages() = mutableState.update { it.copy(error = null, notice = null) }

    private fun handleError(error: Exception) {
        val message = when (error) {
            is TestoApiException -> error.message
            else -> error.message ?: "İstek tamamlanamadı. Bağlantınızı kontrol edip yeniden deneyin."
        }
        mutableState.update { it.copy(error = message) }
    }
}
