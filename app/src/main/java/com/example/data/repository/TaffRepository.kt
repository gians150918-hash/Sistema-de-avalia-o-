package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AppSettings
import com.example.data.model.BankQuestion
import com.example.data.model.CandidateEvaluation
import com.example.data.model.DefaultOperationalSeeds
import com.example.data.model.Division
import com.example.data.model.EvaluationQuestionRecord
import com.example.data.model.InstructorProfile
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.PersonnelStatus
import com.example.data.model.QuestionCategory
import com.example.data.model.TheoreticalStatus
import com.example.data.model.TimerMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaffRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")

    fun observeDivisions(userId: String): Flow<List<Division>> = flow {
        val path = "users/$userId/divisions"
        emitAll(
            db.collection("users").document(userId).collection("divisions")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Division::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeInstructors(userId: String): Flow<List<InstructorProfile>> = flow {
        val path = "users/$userId/instructors"
        emitAll(
            db.collection("users").document(userId).collection("instructors")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(InstructorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeQuestions(userId: String): Flow<List<BankQuestion>> = flow {
        val path = "users/$userId/questions"
        emitAll(
            db.collection("users").document(userId).collection("questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BankQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeEvaluations(userId: String): Flow<List<CandidateEvaluation>> = flow {
        val path = "users/$userId/evaluations"
        emitAll(
            db.collection("users").document(userId).collection("evaluations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CandidateEvaluation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeSettings(userId: String): Flow<AppSettings> = flow {
        val path = "users/$userId/settings/$SETTINGS_DOC_ID"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document(SETTINGS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings(userId = userId)
                    } else {
                        AppSettings(userId = userId)
                    }
                }
                .catch { handleFlowError(it, OperationType.GET, path, userId) }
        )
    }

    fun observePersonnel(userId: String): Flow<List<PersonnelMember>> = flow {
        val path = "users/$userId/personnel"
        emitAll(
            db.collection("users").document(userId).collection("personnel")
                .orderBy("fullName", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PersonnelMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<PersonnelMember>(
                                { PersonnelRole.fromRaw(it.role).hierarchyOrder },
                                { it.fullName },
                            )
                        )
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    suspend fun ensureSeededDefaults(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val divCol = db.collection("users").document(uid).collection("divisions")
            val existingDivs = divCol.limit(1).get().await()
            if (existingDivs.isEmpty) {
                val batch = db.batch()
                DefaultOperationalSeeds.defaultDivisions.forEach { name ->
                    val ref = divCol.document()
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "name" to name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }

            val qCol = db.collection("users").document(uid).collection("questions")
            val existingQs = qCol.limit(1).get().await()
            if (existingQs.isEmpty) {
                val batch = db.batch()
                DefaultOperationalSeeds.baselineQuestions.forEach { (cat, qa) ->
                    val ref = qCol.document()
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "category" to cat.name,
                            "prompt" to qa.first,
                            "answer" to qa.second,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }

            val settingsRef = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            val existingSettings = settingsRef.get().await()
            if (!existingSettings.exists()) {
                settingsRef.set(
                    mapOf(
                        "userId" to uid,
                        "adminPin" to AppSettings.DEFAULT_ADMIN_PIN,
                        "timerMode" to TimerMode.REGRESSIVO.name,
                        "timerDurationMinutes" to AppSettings.DEFAULT_TIMER_MINUTES.toLong(),
                        "departmentName" to AppSettings.DEFAULT_DEPARTMENT_NAME,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else if (existingSettings.getString("adminPin") == AppSettings.LEGACY_ADMIN_PIN) {
                settingsRef.update(
                    mapOf(
                        "adminPin" to AppSettings.DEFAULT_ADMIN_PIN,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val personnelCol = db.collection("users").document(uid).collection("personnel")
            val existingPersonnel = personnelCol.limit(1).get().await()
            if (existingPersonnel.isEmpty) {
                syncPersonnelFromEvaluationsInternal(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/seed")
            Result.failure(e)
        }
    }

    suspend fun createDivision(name: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/divisions"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().uppercase()
            require(cleanName.length in 2..50) { "Nome da divisão deve ter entre 2 e 50 caracteres." }
            val ref = db.collection("users").document(uid).collection("divisions").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDivision(divisionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/divisions/$divisionId"
        return try {
            val uid = requireUserId()
            require(divisionId.isNotBlank()) { "ID da divisão inválido." }
            val ref = db.collection("users").document(uid).collection("divisions").document(divisionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveInstructor(
        instructorId: String?,
        fullName: String,
        qra: String,
        rank: String,
        division: String,
        role: String,
        pinCode: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/instructors"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().uppercase()
            val cleanQra = qra.trim().uppercase()
            val cleanRank = rank.trim()
            val cleanDiv = division.trim().uppercase()
            val cleanRole = role.trim().uppercase()
            val cleanPin = pinCode.trim()

            require(cleanName.length in 2..80) { "Nome completo deve ter entre 2 e 80 caracteres." }
            require(cleanQra.length in 1..40) { "QRA deve ter entre 1 e 40 caracteres." }
            require(cleanRank.length in 1..50) { "Patente/graduação é obrigatória." }
            require(cleanDiv.length in 1..50) { "Divisão operacional é obrigatória." }
            require(cleanRole.length in 1..50) { "Função na divisão é obrigatória." }
            require(cleanPin.length in 4..30) { "Senha do perfil deve ter mínimo de 4 caracteres." }

            val col = db.collection("users").document(uid).collection("instructors")
            if (instructorId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to cleanName,
                        "qra" to cleanQra,
                        "rank" to cleanRank,
                        "division" to cleanDiv,
                        "role" to cleanRole,
                        "pinCode" to cleanPin,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(instructorId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "fullName" to cleanName,
                        "qra" to cleanQra,
                        "rank" to cleanRank,
                        "division" to cleanDiv,
                        "role" to cleanRole,
                        "pinCode" to cleanPin,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(instructorId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (instructorId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInstructor(instructorId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/instructors/$instructorId"
        return try {
            val uid = requireUserId()
            require(instructorId.isNotBlank()) { "ID inválido." }
            val ref = db.collection("users").document(uid).collection("instructors").document(instructorId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveQuestion(
        questionId: String?,
        category: QuestionCategory,
        prompt: String,
        answer: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/questions"
        return try {
            val uid = requireUserId()
            val cleanPrompt = prompt.trim()
            val cleanAnswer = answer.trim()
            require(cleanPrompt.length in 3..400) { "Pergunta deve ter entre 3 e 400 caracteres." }
            require(cleanAnswer.length in 1..600) { "Resposta deve ter entre 1 e 600 caracteres." }

            val col = db.collection("users").document(uid).collection("questions")
            if (questionId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "prompt" to cleanPrompt,
                        "answer" to cleanAnswer,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val ref = col.document(questionId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "category" to category.name,
                        "prompt" to cleanPrompt,
                        "answer" to cleanAnswer,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (questionId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun importQuestions(
        category: QuestionCategory,
        items: List<Pair<String, String>>,
    ): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/questions"
        return try {
            val uid = requireUserId()
            val validItems = items.mapNotNull { (p, a) ->
                val cp = p.trim().take(400)
                val ca = a.trim().take(600)
                if (cp.length >= 3 && ca.isNotEmpty()) cp to ca else null
            }
            require(validItems.isNotEmpty()) { "Nenhuma pergunta válida encontrada no texto." }
            val col = db.collection("users").document(uid).collection("questions")
            val batch = db.batch()
            validItems.take(50).forEach { (prompt, answer) ->
                val ref = col.document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "prompt" to prompt,
                        "answer" to answer,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(validItems.take(50).size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/questions/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank()) { "ID inválido." }
            val ref = db.collection("users").document(uid).collection("questions").document(questionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveEvaluation(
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
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/evaluations"
        return try {
            val uid = requireUserId()
            val cleanName = candidateName.trim().uppercase()
            val cleanRank = candidateRank.trim()
            val cleanPassportId = candidatePassportId.trim().uppercase().take(30).takeIf { it.isNotEmpty() }
            val cleanDiv = division.trim().uppercase()
            val cleanEvalName = evaluatorName.trim().uppercase()
            val cleanEvalQra = evaluatorQra.trim().uppercase()
            val cleanTheoNotes = theoreticalNotes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val cleanOpNotes = operationalNotes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            require(cleanName.length in 2..80) { "Nome do candidato deve ter entre 2 e 80 caracteres." }
            require(cleanRank.length in 1..50) { "Patente do candidato é obrigatória." }
            require(cleanDiv.length in 1..50) { "Divisão operacional é obrigatória." }
            require(cleanEvalName.length in 2..80) { "Nome do avaliador inválido." }
            require(cleanEvalQra.length in 1..40) { "QRA do avaliador inválido." }

            val trimmedRecords = questionResults.take(40).map { rec ->
                mapOf(
                    "prompt" to rec.prompt.take(400),
                    "answer" to rec.answer.take(600),
                    "result" to rec.result,
                    "category" to rec.category,
                )
            }
            val correctCount = questionResults.count { it.result == "ACERTOU" }
            val wrongCount = questionResults.count { it.result == "ERROU" }
            val pendingCount = questionResults.count { it.result == "PENDENTE" }
            val total = questionResults.size.coerceAtLeast(1)
            val scorePercent = ((correctCount * 100.0) / total).toInt().coerceIn(0, 100)
            val theoreticalStatus = if (scorePercent >= 70) TheoreticalStatus.APROVADO else TheoreticalStatus.REPROVADO

            val col = db.collection("users").document(uid).collection("evaluations")
            val savedEvaluationId: String
            if (evaluationId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                savedEvaluationId = ref.id
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "candidateName" to cleanName,
                    "candidateRank" to cleanRank,
                    "candidatePassportId" to cleanPassportId,
                    "candidateRole" to candidateRole.name,
                    "division" to cleanDiv,
                    "evaluatorName" to cleanEvalName,
                    "evaluatorQra" to cleanEvalQra,
                    "theoreticalScorePercent" to scorePercent.toLong(),
                    "correctCount" to correctCount.toLong(),
                    "wrongCount" to wrongCount.toLong(),
                    "pendingCount" to pendingCount.toLong(),
                    "theoreticalStatus" to theoreticalStatus.name,
                    "theoreticalNotes" to cleanTheoNotes,
                    "operationalStatus" to operationalStatus.name,
                    "operationalNotes" to cleanOpNotes,
                    "questionResults" to trimmedRecords,
                    "trashed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            } else {
                val ref = col.document(evaluationId)
                docPath = ref.path
                savedEvaluationId = evaluationId
                val updatePayload = mutableMapOf<String, Any>(
                    "candidateName" to cleanName,
                    "candidateRank" to cleanRank,
                    "candidateRole" to candidateRole.name,
                    "division" to cleanDiv,
                    "evaluatorName" to cleanEvalName,
                    "evaluatorQra" to cleanEvalQra,
                    "theoreticalScorePercent" to scorePercent.toLong(),
                    "correctCount" to correctCount.toLong(),
                    "wrongCount" to wrongCount.toLong(),
                    "pendingCount" to pendingCount.toLong(),
                    "theoreticalStatus" to theoreticalStatus.name,
                    "operationalStatus" to operationalStatus.name,
                    "questionResults" to trimmedRecords,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                updatePayload["candidatePassportId"] = cleanPassportId ?: FieldValue.delete()
                updatePayload["theoreticalNotes"] = cleanTheoNotes ?: FieldValue.delete()
                updatePayload["operationalNotes"] = cleanOpNotes ?: FieldValue.delete()
                ref.update(updatePayload).await()
            }
            upsertPersonnelFromEvaluationInternal(
                uid = uid,
                fullName = cleanName,
                rank = cleanRank,
                passportId = cleanPassportId,
                role = candidateRole,
                division = cleanDiv,
                evaluationId = savedEvaluationId,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (evaluationId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun setEvaluationTrashed(evaluationId: String, trashed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/evaluations/$evaluationId"
        return try {
            val uid = requireUserId()
            require(evaluationId.isNotBlank()) { "ID inválido." }
            val ref = db.collection("users").document(uid).collection("evaluations").document(evaluationId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "trashed" to trashed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEvaluationPermanently(evaluationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/evaluations/$evaluationId"
        return try {
            val uid = requireUserId()
            require(evaluationId.isNotBlank()) { "ID inválido." }
            val ref = db.collection("users").document(uid).collection("evaluations").document(evaluationId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        adminPin: String,
        activeInstructorId: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanPin = adminPin.trim()
            require(cleanPin.length in 4..20) { "PIN mestre deve ter entre 4 e 20 caracteres." }
            val cleanInst = activeInstructorId?.trim()?.takeIf { it.isNotEmpty() }

            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                val payload = mutableMapOf<String, Any>(
                    "adminPin" to cleanPin,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                payload["activeInstructorId"] = cleanInst ?: FieldValue.delete()
                ref.update(payload).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "adminPin" to cleanPin,
                    "activeInstructorId" to cleanInst,
                    "timerMode" to TimerMode.REGRESSIVO.name,
                    "timerDurationMinutes" to AppSettings.DEFAULT_TIMER_MINUTES.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTimerSettings(
        mode: TimerMode,
        durationMinutes: Int,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            require(durationMinutes in AppSettings.MIN_TIMER_MINUTES..AppSettings.MAX_TIMER_MINUTES) {
                "Duração do cronômetro deve estar entre ${AppSettings.MIN_TIMER_MINUTES} e ${AppSettings.MAX_TIMER_MINUTES} minutos."
            }

            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "timerMode" to mode.name,
                        "timerDurationMinutes" to durationMinutes.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "adminPin" to AppSettings.DEFAULT_ADMIN_PIN,
                        "timerMode" to mode.name,
                        "timerDurationMinutes" to durationMinutes.toLong(),
                        "departmentName" to AppSettings.DEFAULT_DEPARTMENT_NAME,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDepartmentName(departmentName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanDepartment = departmentName.trim().uppercase()
            require(cleanDepartment.length in 2..60) {
                "Nome do departamento deve ter entre 2 e 60 caracteres."
            }

            val ref = db.collection("users").document(uid)
                .collection("settings").document(SETTINGS_DOC_ID)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "departmentName" to cleanDepartment,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "adminPin" to AppSettings.DEFAULT_ADMIN_PIN,
                        "timerMode" to TimerMode.REGRESSIVO.name,
                        "timerDurationMinutes" to AppSettings.DEFAULT_TIMER_MINUTES.toLong(),
                        "departmentName" to cleanDepartment,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePersonnelMember(
        personnelId: String?,
        fullName: String,
        rank: String,
        passportId: String,
        role: PersonnelRole,
        status: PersonnelStatus,
        division: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personnel"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().uppercase()
            val cleanRank = rank.trim()
            val cleanPassportId = passportId.trim().uppercase().take(30).takeIf { it.isNotEmpty() }
            val cleanDiv = division.trim().uppercase()

            require(cleanName.length in 2..80) { "Nome completo deve ter entre 2 e 80 caracteres." }
            require(cleanRank.length in 1..50) { "Patente ou graduação é obrigatória." }
            require(cleanDiv.length in 1..50) { "Divisão operacional é obrigatória." }

            val col = db.collection("users").document(uid).collection("personnel")
            if (personnelId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "rank" to cleanRank,
                    "passportId" to cleanPassportId,
                    "role" to role.name,
                    "status" to status.name,
                    "division" to cleanDiv,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            } else {
                val ref = col.document(personnelId)
                docPath = ref.path
                val updatePayload = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "rank" to cleanRank,
                    "role" to role.name,
                    "status" to status.name,
                    "division" to cleanDiv,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                updatePayload["passportId"] = cleanPassportId ?: FieldValue.delete()
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (personnelId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun quickUpdatePersonnel(
        personnelId: String,
        rank: String,
        role: PersonnelRole,
        status: PersonnelStatus,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personnel/$personnelId"
        return try {
            val uid = requireUserId()
            val cleanRank = rank.trim()
            require(personnelId.isNotBlank()) { "ID do efetivo inválido." }
            require(cleanRank.length in 1..50) { "Patente ou graduação é obrigatória." }
            val ref = db.collection("users").document(uid).collection("personnel").document(personnelId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "rank" to cleanRank,
                    "role" to role.name,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePersonnelMember(personnelId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personnel/$personnelId"
        return try {
            val uid = requireUserId()
            require(personnelId.isNotBlank()) { "ID do efetivo inválido." }
            val ref = db.collection("users").document(uid).collection("personnel").document(personnelId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPersonnelFromEvaluations(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Usuário precisa estar autenticado com Google.")
        )
        return try {
            val count = syncPersonnelFromEvaluationsInternal(uid)
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/personnel")
            Result.failure(e)
        }
    }

    private suspend fun upsertPersonnelFromEvaluationInternal(
        uid: String,
        fullName: String,
        rank: String,
        passportId: String?,
        role: PersonnelRole,
        division: String,
        evaluationId: String,
    ) {
        val col = db.collection("users").document(uid).collection("personnel")
        val matches = col.whereEqualTo("fullName", fullName).get().await()
        val existingDoc = matches.documents.firstOrNull {
            it.getString("division").orEmpty().equals(division, ignoreCase = true)
        }
        val cleanSourceId = evaluationId.take(128).takeIf { it.isNotBlank() }
        if (existingDoc != null) {
            val payload = mutableMapOf<String, Any>(
                "fullName" to fullName,
                "rank" to rank,
                "role" to role.name,
                "division" to division,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (passportId != null) {
                payload["passportId"] = passportId
            }
            if (cleanSourceId != null) {
                payload["sourceEvaluationId"] = cleanSourceId
            }
            existingDoc.reference.update(payload).await()
        } else {
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "fullName" to fullName,
                "rank" to rank,
                "passportId" to passportId,
                "role" to role.name,
                "status" to PersonnelStatus.ATIVO.name,
                "division" to division,
                "sourceEvaluationId" to cleanSourceId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            col.document().set(payload).await()
        }
    }

    private suspend fun syncPersonnelFromEvaluationsInternal(uid: String): Int {
        val evalSnap = db.collection("users").document(uid).collection("evaluations")
            .whereEqualTo("trashed", false)
            .get()
            .await()
        val evaluations = evalSnap.toObjects(
            CandidateEvaluation::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }

        if (evaluations.isEmpty()) return 0

        val personnelCol = db.collection("users").document(uid).collection("personnel")
        val existingSnap = personnelCol.get().await()
        val existingMap = existingSnap.documents.associateBy { doc ->
            val n = doc.getString("fullName").orEmpty().trim().uppercase()
            val d = doc.getString("division").orEmpty().trim().uppercase()
            "$n|$d"
        }

        val seenKeys = mutableSetOf<String>()
        var syncedCount = 0
        val batch = db.batch()
        evaluations.forEach { eval ->
            val cleanName = eval.candidateName.trim().uppercase()
            val cleanRank = eval.candidateRank.trim()
            val cleanPassportId = eval.candidatePassportId.trim().uppercase().take(30).takeIf { it.isNotEmpty() }
            val cleanRole = PersonnelRole.fromRaw(eval.candidateRole)
            val cleanDiv = eval.division.trim().uppercase()
            if (cleanName.length !in 2..80 || cleanRank.isEmpty() || cleanDiv.isEmpty()) return@forEach

            val key = "$cleanName|$cleanDiv"
            if (!seenKeys.add(key)) return@forEach

            val existing = existingMap[key]
            val cleanSourceId = eval.id.take(128).takeIf { it.isNotBlank() }
            if (existing == null) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "rank" to cleanRank,
                    "passportId" to cleanPassportId,
                    "role" to cleanRole.name,
                    "status" to PersonnelStatus.ATIVO.name,
                    "division" to cleanDiv,
                    "sourceEvaluationId" to cleanSourceId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                batch.set(personnelCol.document(), payload)
                syncedCount++
            } else {
                val currentRank = existing.getString("rank").orEmpty()
                val currentRole = existing.getString("role").orEmpty()
                val currentPassport = existing.getString("passportId").orEmpty()
                val needsPassportUpdate = cleanPassportId != null && currentPassport != cleanPassportId
                if (!currentRank.equals(cleanRank, ignoreCase = true) ||
                    currentRole != cleanRole.name ||
                    needsPassportUpdate
                ) {
                    val updatePayload = mutableMapOf<String, Any>(
                        "rank" to cleanRank,
                        "role" to cleanRole.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (cleanPassportId != null) {
                        updatePayload["passportId"] = cleanPassportId
                    }
                    if (cleanSourceId != null) {
                        updatePayload["sourceEvaluationId"] = cleanSourceId
                    }
                    batch.update(existing.reference, updatePayload)
                    syncedCount++
                }
            }
        }

        if (syncedCount > 0) {
            batch.commit().await()
        }
        return syncedCount
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    companion object {
        const val SETTINGS_DOC_ID = "app_config"
    }
}
