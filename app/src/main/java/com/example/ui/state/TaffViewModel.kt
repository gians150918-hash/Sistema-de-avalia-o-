package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppSettings
import com.example.data.model.BankQuestion
import com.example.data.model.CandidateEvaluation
import com.example.data.model.Division
import com.example.data.model.EvaluationQuestionRecord
import com.example.data.model.InstructorProfile
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.PersonnelStatus
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionDuplicateDetector
import com.example.data.model.TimerMode
import com.example.data.repository.TaffRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TaffViewModel(
    private val repository: TaffRepository,
    private val currentUserId: String,
) : ViewModel() {

    val divisionsState: StateFlow<UiState<List<Division>>> =
        repository.observeDivisions(currentUserId)
            .toUiStateFlow("Falha ao carregar divisões operacionais")

    val instructorsState: StateFlow<UiState<List<InstructorProfile>>> =
        repository.observeInstructors(currentUserId)
            .toUiStateFlow("Falha ao carregar instrutores")

    val questionsState: StateFlow<UiState<List<BankQuestion>>> =
        repository.observeQuestions(currentUserId)
            .toUiStateFlow("Falha ao carregar banco de questões")

    val evaluationsState: StateFlow<UiState<List<CandidateEvaluation>>> =
        repository.observeEvaluations(currentUserId)
            .toUiStateFlow("Falha ao carregar histórico de candidatos")

    val settingsState: StateFlow<UiState<AppSettings>> =
        combine(
            repository.observeSettings(currentUserId),
            repository.observeUserActiveInstructorId(currentUserId),
        ) { globalSettings, activeInstructorId ->
            globalSettings.copy(activeInstructorId = activeInstructorId)
        }.toUiStateFlow("Falha ao carregar configurações")

    val personnelState: StateFlow<UiState<List<PersonnelMember>>> =
        repository.observePersonnel(currentUserId)
            .toUiStateFlow("Falha ao carregar lista de efetivos")

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    private val _editingEvaluation = MutableStateFlow<CandidateEvaluation?>(null)
    val editingEvaluation: StateFlow<CandidateEvaluation?> = _editingEvaluation.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

    fun startEditingEvaluation(evaluation: CandidateEvaluation?) {
        _editingEvaluation.value = evaluation
    }

    fun showFeedback(message: String) {
        _feedback.tryEmit(message)
    }

    fun unlockAdmin(pinInput: String, currentPin: String): Boolean {
        val ok = pinInput.trim() == currentPin
        if (ok) {
            _adminUnlocked.value = true
            _feedback.tryEmit("Modo Administrador ativado.")
        } else {
            _feedback.tryEmit("PIN tático incorreto.")
        }
        return ok
    }

    fun lockAdmin() {
        _adminUnlocked.value = false
        _feedback.tryEmit("Modo Administrador bloqueado.")
    }

    fun createDivision(name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createDivision(name).fold(
                onSuccess = {
                    _feedback.tryEmit("Divisão operacional criada.")
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao criar divisão.") }
            )
        }
    }

    fun deleteDivision(divisionId: String) {
        viewModelScope.launch {
            repository.deleteDivision(divisionId).fold(
                onSuccess = { _feedback.tryEmit("Divisão removida.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao remover divisão.") }
            )
        }
    }

    fun saveInstructor(
        instructorId: String?,
        fullName: String,
        qra: String,
        rank: String,
        division: String,
        role: String,
        pinCode: String,
        setAsActive: Boolean = true,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveInstructor(
                instructorId = instructorId,
                fullName = fullName,
                qra = qra,
                rank = rank,
                division = division,
                role = role,
                pinCode = pinCode,
            ).fold(
                onSuccess = { savedId ->
                    if (setAsActive) {
                        repository.setUserActiveInstructorId(savedId)
                    }
                    _feedback.tryEmit(
                        if (instructorId.isNullOrBlank()) "Perfil de instrutor criado e conectado."
                        else "Perfil de instrutor atualizado."
                    )
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao salvar perfil.") }
            )
        }
    }

    fun loginInstructor(instructor: InstructorProfile, pinInput: String): Boolean {
        return if (pinInput.trim() == instructor.pinCode) {
            viewModelScope.launch {
                repository.setUserActiveInstructorId(instructor.id)
            }
            _feedback.tryEmit("Conectado como ${instructor.fullName} (${instructor.qra}).")
            true
        } else {
            _feedback.tryEmit("Senha do perfil incorreta.")
            false
        }
    }

    fun logoutInstructor() {
        viewModelScope.launch {
            repository.setUserActiveInstructorId(null)
            _feedback.tryEmit("Sessão do instrutor encerrada.")
        }
    }

    fun deleteInstructor(instructorId: String, activeInstructorId: String?) {
        viewModelScope.launch {
            repository.deleteInstructor(instructorId).fold(
                onSuccess = {
                    if (activeInstructorId == instructorId) {
                        repository.setUserActiveInstructorId(null)
                    }
                    _feedback.tryEmit("Perfil de instrutor excluído.")
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao excluir instrutor.") }
            )
        }
    }

    fun updateAdminPin(newPin: String) {
        viewModelScope.launch {
            repository.updateAdminPin(newPin).fold(
                onSuccess = { _feedback.tryEmit("PIN mestre atualizado.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao atualizar PIN.") }
            )
        }
    }

    fun updateTimerSettings(mode: TimerMode, durationMinutes: Int) {
        viewModelScope.launch {
            repository.updateTimerSettings(mode, durationMinutes).fold(
                onSuccess = { _feedback.tryEmit("Configuração do cronômetro salva.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao salvar cronômetro.") }
            )
        }
    }

    fun updateDepartmentName(departmentName: String) {
        viewModelScope.launch {
            repository.updateDepartmentName(departmentName).fold(
                onSuccess = { _feedback.tryEmit("Rodapé do departamento atualizado.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao atualizar departamento.") }
            )
        }
    }

    fun saveQuestion(
        questionId: String?,
        category: QuestionCategory,
        prompt: String,
        answer: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveQuestion(questionId, category, prompt, answer).fold(
                onSuccess = {
                    _feedback.tryEmit(
                        if (questionId.isNullOrBlank()) "Pergunta adicionada ao banco."
                        else "Pergunta atualizada."
                    )
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao salvar pergunta.") }
            )
        }
    }

    fun importQuestionsFromText(
        category: QuestionCategory,
        rawText: String,
        onSuccess: () -> Unit = {},
    ) {
        val parsed = QuestionDuplicateDetector.parseBulkQaText(rawText)
        if (parsed.isEmpty()) {
            _feedback.tryEmit("Formato inválido. Use linhas 'Pergunta | Resposta' ou blocos P:/R:.")
            return
        }
        viewModelScope.launch {
            repository.importQuestions(category, parsed).fold(
                onSuccess = { res ->
                    val message = when {
                        res.importedCount > 0 && res.skippedDuplicateCount > 0 ->
                            "${res.importedCount} pergunta(s) importada(s) para ${category.title} (${res.skippedDuplicateCount} repetida(s) ignorada(s))."
                        res.importedCount > 0 ->
                            "${res.importedCount} pergunta(s) importada(s) para ${category.title}."
                        res.skippedDuplicateCount > 0 ->
                            "Todas as ${res.skippedDuplicateCount} pergunta(s) já existem no banco (0 importadas)."
                        else -> "Nenhuma pergunta válida encontrada."
                    }
                    _feedback.tryEmit(message)
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao importar texto.") }
            )
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            repository.deleteQuestion(questionId).fold(
                onSuccess = { _feedback.tryEmit("Pergunta removida.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao remover pergunta.") }
            )
        }
    }

    fun removeDuplicateQuestions(duplicateIds: List<String>) {
        if (duplicateIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteQuestionsBatch(duplicateIds).fold(
                onSuccess = { deleted ->
                    _feedback.tryEmit(
                        if (deleted > 0) "$deleted cópia(s) repetida(s) removida(s) do banco."
                        else "Nenhuma pergunta repetida encontrada."
                    )
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao limpar perguntas repetidas.") }
            )
        }
    }

    fun saveEvaluation(
        evaluationId: String?,
        candidateName: String,
        candidateRank: String,
        candidatePassportId: String,
        candidateRole: PersonnelRole,
        division: String,
        evaluatorName: String,
        evaluatorQra: String,
        theoreticalNotes: String?,
        operationalStatus: OperationalStatus,
        operationalNotes: String?,
        questionResults: List<EvaluationQuestionRecord>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.saveEvaluation(
                evaluationId = evaluationId,
                candidateName = candidateName,
                candidateRank = candidateRank,
                candidatePassportId = candidatePassportId,
                candidateRole = candidateRole,
                division = division,
                evaluatorName = evaluatorName,
                evaluatorQra = evaluatorQra,
                theoreticalNotes = theoreticalNotes,
                operationalStatus = operationalStatus,
                operationalNotes = operationalNotes,
                questionResults = questionResults,
            ).fold(
                onSuccess = {
                    _editingEvaluation.value = null
                    _feedback.tryEmit("Avaliação registrada no histórico com sucesso.")
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao registrar avaliação.") }
            )
        }
    }

    fun moveEvaluationToTrash(evaluationId: String) {
        viewModelScope.launch {
            repository.setEvaluationTrashed(evaluationId, true).fold(
                onSuccess = { _feedback.tryEmit("Avaliação movida para a lixeira.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao mover para lixeira.") }
            )
        }
    }

    fun restoreEvaluation(evaluationId: String) {
        viewModelScope.launch {
            repository.setEvaluationTrashed(evaluationId, false).fold(
                onSuccess = { _feedback.tryEmit("Avaliação restaurada do histórico.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao restaurar avaliação.") }
            )
        }
    }

    fun deleteEvaluationPermanently(
        evaluationId: String,
        personnelIdsToRemove: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.deleteEvaluationPermanently(evaluationId, personnelIdsToRemove).fold(
                onSuccess = { res ->
                    val message = if (res.deletedPersonnelCount > 0) {
                        "Avaliação excluída e efetivo removido da lista."
                    } else {
                        "Avaliação excluída permanentemente."
                    }
                    _feedback.tryEmit(message)
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao excluir registro.") }
            )
        }
    }

    fun emptyTrash(
        evaluationIds: List<String>,
        personnelIdsToRemove: List<String> = emptyList(),
    ) {
        if (evaluationIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteEvaluationsPermanentlyBatch(evaluationIds, personnelIdsToRemove).fold(
                onSuccess = { res ->
                    val message = when {
                        res.deletedPersonnelCount > 0 ->
                            "Lixeira esvaziada (${res.deletedEvaluationsCount} avaliação(ões) e ${res.deletedPersonnelCount} efetivo(s) removidos)."
                        else ->
                            "Lixeira esvaziada (${res.deletedEvaluationsCount} avaliação(ões) removida(s))."
                    }
                    _feedback.tryEmit(message)
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao esvaziar lixeira.") }
            )
        }
    }

    fun savePersonnelMember(
        personnelId: String?,
        fullName: String,
        rank: String,
        passportId: String,
        role: PersonnelRole,
        status: PersonnelStatus,
        division: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.savePersonnelMember(
                personnelId = personnelId,
                fullName = fullName,
                rank = rank,
                passportId = passportId,
                role = role,
                status = status,
                division = division,
            ).fold(
                onSuccess = {
                    _feedback.tryEmit(
                        if (personnelId.isNullOrBlank()) "Efetivo adicionado à lista."
                        else "Cadastro de efetivo atualizado."
                    )
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao salvar efetivo.") }
            )
        }
    }

    fun quickUpdatePersonnel(
        personnelId: String,
        rank: String,
        role: PersonnelRole,
        status: PersonnelStatus,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.quickUpdatePersonnel(personnelId, rank, role, status).fold(
                onSuccess = {
                    _feedback.tryEmit("Patente, função ou status atualizado.")
                    onSuccess()
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao atualizar efetivo.") }
            )
        }
    }

    fun deletePersonnelMember(personnelId: String) {
        viewModelScope.launch {
            repository.deletePersonnelMember(personnelId).fold(
                onSuccess = { _feedback.tryEmit("Efetivo removido da lista.") },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao remover efetivo.") }
            )
        }
    }

    fun syncPersonnelFromEvaluations() {
        viewModelScope.launch {
            repository.syncPersonnelFromEvaluations().fold(
                onSuccess = { count ->
                    val message = if (count > 0) {
                        "$count efetivo(s) sincronizado(s) das avaliações."
                    } else {
                        "Lista de efetivos já está atualizada."
                    }
                    _feedback.tryEmit(message)
                },
                onFailure = { e -> _feedback.tryEmit(e.localizedMessage ?: "Erro ao sincronizar efetivos.") }
            )
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "TaffViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
