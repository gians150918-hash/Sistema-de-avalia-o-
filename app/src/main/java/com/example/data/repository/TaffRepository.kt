package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AppSettings
import com.example.data.model.BankQuestion
import com.example.data.model.CandidateEvaluation
import com.example.data.model.DefaultOperationalSeeds
import com.example.data.model.DeleteEvaluationsResult
import com.example.data.model.Division
import com.example.data.model.EvaluationQuestionRecord
import com.example.data.model.ImportQuestionsResult
import com.example.data.model.InstructorProfile
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.PersonnelStatus
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionDuplicateDetector
import com.example.data.model.TheoreticalStatus
import com.example.data.model.TimerMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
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

    private fun globalDoc(): DocumentReference =
        db.collection("corporations").document(GLOBAL_CORP_ID)

    private fun globalCol(name: String): CollectionReference =
        globalDoc().collection(name)

    private fun globalSettingsDoc(): DocumentReference =
        globalCol("settings").document(SETTINGS_DOC_ID)

    private fun userSettingsDoc(uid: String): DocumentReference =
        db.collection("users").document(uid).collection("settings").document(SETTINGS_DOC_ID)

    fun observeDivisions(userId: String): Flow<List<Division>> = flow {
        val path = "$GLOBAL_PATH/divisions"
        emitAll(
            globalCol("divisions")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Division::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeInstructors(userId: String): Flow<List<InstructorProfile>> = flow {
        val path = "$GLOBAL_PATH/instructors"
        emitAll(
            globalCol("instructors")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(InstructorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeQuestions(userId: String): Flow<List<BankQuestion>> = flow {
        val path = "$GLOBAL_PATH/questions"
        emitAll(
            globalCol("questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BankQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeEvaluations(userId: String): Flow<List<CandidateEvaluation>> = flow {
        val path = "$GLOBAL_PATH/evaluations"
        emitAll(
            globalCol("evaluations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CandidateEvaluation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleFlowError(it, OperationType.LIST, path, userId) }
        )
    }

    fun observeSettings(userId: String): Flow<AppSettings> = flow {
        val path = "$GLOBAL_PATH/settings/$SETTINGS_DOC_ID"
        emitAll(
            globalSettingsDoc()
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

    fun observeUserActiveInstructorId(userId: String): Flow<String?> = flow {
        val path = "users/$userId/settings/$SETTINGS_DOC_ID"
        emitAll(
            userSettingsDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.getString("activeInstructorId")?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
                }
                .catch { handleFlowError(it, OperationType.GET, path, userId) }
        )
    }

    fun observePersonnel(userId: String): Flow<List<PersonnelMember>> = flow {
        val path = "$GLOBAL_PATH/personnel"
        emitAll(
            globalCol("personnel")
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
            migrateLegacyUserToGlobalIfNeeded(uid)

            val divCol = globalCol("divisions")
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

            val qCol = globalCol("questions")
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

            val settingsRef = globalSettingsDoc()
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

            val personnelCol = globalCol("personnel")
            val existingPersonnel = personnelCol.limit(1).get().await()
            if (existingPersonnel.isEmpty) {
                syncPersonnelFromEvaluationsInternal(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$GLOBAL_PATH/seed")
            Result.failure(e)
        }
    }

    private suspend fun migrateLegacyUserToGlobalIfNeeded(uid: String) {
        val globalHasQuestions = !globalCol("questions").limit(1).get().await().isEmpty
        val globalHasDivisions = !globalCol("divisions").limit(1).get().await().isEmpty
        val globalHasPersonnel = !globalCol("personnel").limit(1).get().await().isEmpty
        val globalHasEvaluations = !globalCol("evaluations").limit(1).get().await().isEmpty
        if (globalHasQuestions || globalHasDivisions || globalHasPersonnel || globalHasEvaluations) {
            return
        }

        val userRoot = db.collection("users").document(uid)
        val collectionsToCopy = listOf("divisions", "instructors", "questions", "evaluations", "personnel")
        collectionsToCopy.forEach { colName ->
            val oldDocs = userRoot.collection(colName).get().await().documents
            if (oldDocs.isNotEmpty()) {
                oldDocs.chunked(BATCH_WRITE_LIMIT).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        val data = doc.data?.toMutableMap() ?: return@forEach
                        data.remove("id")
                        data["userId"] = uid
                        data["createdAt"] = doc.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        data["updatedAt"] = doc.getTimestamp("updatedAt") ?: FieldValue.serverTimestamp()
                        val targetRef = globalCol(colName).document(doc.id)
                        batch.set(targetRef, data)
                    }
                    batch.commit().await()
                }
            }
        }

        val oldSettings = userSettingsDoc(uid).get().await()
        if (oldSettings.exists() && !globalSettingsDoc().get().await().exists()) {
            val rawPin = oldSettings.getString("adminPin")?.takeIf { it.length in 4..20 }
                ?.let { if (it == AppSettings.LEGACY_ADMIN_PIN) AppSettings.DEFAULT_ADMIN_PIN else it }
                ?: AppSettings.DEFAULT_ADMIN_PIN
            val rawMode = TimerMode.fromRaw(oldSettings.getString("timerMode").orEmpty()).name
            val rawMinutes = ((oldSettings.get("timerDurationMinutes") as? Number)?.toInt()
                ?: AppSettings.DEFAULT_TIMER_MINUTES)
                .coerceIn(AppSettings.MIN_TIMER_MINUTES, AppSettings.MAX_TIMER_MINUTES)
                .toLong()
            val rawDept = oldSettings.getString("departmentName")
                ?.trim()
                ?.takeIf { it.length in 2..60 }
                ?: AppSettings.DEFAULT_DEPARTMENT_NAME
            globalSettingsDoc().set(
                mapOf(
                    "userId" to uid,
                    "adminPin" to rawPin,
                    "timerMode" to rawMode,
                    "timerDurationMinutes" to rawMinutes,
                    "departmentName" to rawDept,
                    "createdAt" to (oldSettings.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun createDivision(name: String): Result<Unit> {
        var docPath = "$GLOBAL_PATH/divisions"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().uppercase()
            require(cleanName.length in 2..50) { "Nome da divisão deve ter entre 2 e 50 caracteres." }
            val ref = globalCol("divisions").document()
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
        var docPath = "$GLOBAL_PATH/divisions/$divisionId"
        return try {
            requireUserId()
            require(divisionId.isNotBlank()) { "ID da divisão inválido." }
            val ref = globalCol("divisions").document(divisionId)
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
        var docPath = "$GLOBAL_PATH/instructors"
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

            val col = globalCol("instructors")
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
        var docPath = "$GLOBAL_PATH/instructors/$instructorId"
        return try {
            requireUserId()
            require(instructorId.isNotBlank()) { "ID inválido." }
            val ref = globalCol("instructors").document(instructorId)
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
        var docPath = "$GLOBAL_PATH/questions"
        return try {
            val uid = requireUserId()
            val cleanPrompt = prompt.trim()
            val cleanAnswer = answer.trim()
            require(cleanPrompt.length in 3..400) { "Pergunta deve ter entre 3 e 400 caracteres." }
            require(cleanAnswer.length in 1..600) { "Resposta deve ter entre 1 e 600 caracteres." }

            val col = globalCol("questions")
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
    ): Result<ImportQuestionsResult> {
        val docPath = "$GLOBAL_PATH/questions"
        return try {
            val uid = requireUserId()
            val validItems = items.mapNotNull { (p, a) ->
                val cp = p.trim().take(400)
                val ca = a.trim().take(600)
                if (cp.length >= 3 && ca.isNotEmpty()) cp to ca else null
            }
            require(validItems.isNotEmpty()) { "Nenhuma pergunta válida encontrada no texto." }

            val col = globalCol("questions")
            val existingSnap = col.get().await()
            val seenNormalizedPrompts = existingSnap.documents
                .mapNotNull { it.getString("prompt") }
                .map { QuestionDuplicateDetector.normalize(it) }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            val uniqueToInsert = mutableListOf<Pair<String, String>>()
            var skippedDuplicates = 0
            validItems.forEach { pair ->
                val normPrompt = QuestionDuplicateDetector.normalize(pair.first)
                if (normPrompt.isNotEmpty() && seenNormalizedPrompts.add(normPrompt)) {
                    uniqueToInsert.add(pair)
                } else {
                    skippedDuplicates++
                }
            }

            if (uniqueToInsert.isNotEmpty()) {
                uniqueToInsert.chunked(BATCH_WRITE_LIMIT).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { (prompt, answer) ->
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
                }
            }

            Result.success(
                ImportQuestionsResult(
                    importedCount = uniqueToInsert.size,
                    skippedDuplicateCount = skippedDuplicates,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        var docPath = "$GLOBAL_PATH/questions/$questionId"
        return try {
            requireUserId()
            require(questionId.isNotBlank()) { "ID inválido." }
            val ref = globalCol("questions").document(questionId)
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

    suspend fun deleteQuestionsBatch(questionIds: List<String>): Result<Int> {
        val docPath = "$GLOBAL_PATH/questions"
        return try {
            requireUserId()
            val validIds = questionIds.filter { it.isNotBlank() }.distinct()
            if (validIds.isEmpty()) return Result.success(0)

            val col = globalCol("questions")
            validIds.chunked(BATCH_WRITE_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(col.document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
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
        var docPath = "$GLOBAL_PATH/evaluations"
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

            val col = globalCol("evaluations")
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
        var docPath = "$GLOBAL_PATH/evaluations/$evaluationId"
        return try {
            requireUserId()
            require(evaluationId.isNotBlank()) { "ID inválido." }
            val ref = globalCol("evaluations").document(evaluationId)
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

    suspend fun deleteEvaluationPermanently(
        evaluationId: String,
        personnelIdsToRemove: List<String> = emptyList(),
    ): Result<DeleteEvaluationsResult> =
        deleteEvaluationsPermanentlyBatch(
            evaluationIds = listOf(evaluationId),
            personnelIdsToRemove = personnelIdsToRemove,
        )

    suspend fun deleteEvaluationsPermanentlyBatch(
        evaluationIds: List<String>,
        personnelIdsToRemove: List<String> = emptyList(),
    ): Result<DeleteEvaluationsResult> {
        val docPath = "$GLOBAL_PATH/evaluations"
        return try {
            requireUserId()
            val cleanEvalIds = evaluationIds.filter { it.isNotBlank() }.distinct()
            val cleanPersonnelIds = personnelIdsToRemove.filter { it.isNotBlank() }.distinct()
            require(cleanEvalIds.isNotEmpty()) { "Nenhuma avaliação selecionada para exclusão." }

            val evalCol = globalCol("evaluations")
            val personnelCol = globalCol("personnel")
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            cleanEvalIds.forEach { id ->
                ops.add { batch -> batch.delete(evalCol.document(id)) }
            }
            cleanPersonnelIds.forEach { id ->
                ops.add { batch -> batch.delete(personnelCol.document(id)) }
            }

            ops.chunked(BATCH_WRITE_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { apply -> apply(batch) }
                batch.commit().await()
            }

            Result.success(
                DeleteEvaluationsResult(
                    deletedEvaluationsCount = cleanEvalIds.size,
                    deletedPersonnelCount = cleanPersonnelIds.size,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAdminPin(adminPin: String): Result<Unit> {
        var docPath = "$GLOBAL_PATH/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanPin = adminPin.trim()
            require(cleanPin.length in 4..20) { "PIN mestre deve ter entre 4 e 20 caracteres." }

            val ref = globalSettingsDoc()
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "adminPin" to cleanPin,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "adminPin" to cleanPin,
                        "timerMode" to TimerMode.REGRESSIVO.name,
                        "timerDurationMinutes" to AppSettings.DEFAULT_TIMER_MINUTES.toLong(),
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

    suspend fun setUserActiveInstructorId(activeInstructorId: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanInst = activeInstructorId?.trim()?.takeIf { it.isNotEmpty() }
            val ref = userSettingsDoc(uid)
            docPath = ref.path
            val exists = ref.get().await().exists()
            if (exists) {
                val payload = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                payload["activeInstructorId"] = cleanInst ?: FieldValue.delete()
                ref.update(payload).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "adminPin" to AppSettings.DEFAULT_ADMIN_PIN,
                    "activeInstructorId" to cleanInst,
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
        var docPath = "$GLOBAL_PATH/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            require(durationMinutes in AppSettings.MIN_TIMER_MINUTES..AppSettings.MAX_TIMER_MINUTES) {
                "Duração do cronômetro deve estar entre ${AppSettings.MIN_TIMER_MINUTES} e ${AppSettings.MAX_TIMER_MINUTES} minutos."
            }

            val ref = globalSettingsDoc()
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
        var docPath = "$GLOBAL_PATH/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val cleanDepartment = departmentName.trim().uppercase()
            require(cleanDepartment.length in 2..60) {
                "Nome do departamento deve ter entre 2 e 60 caracteres."
            }

            val ref = globalSettingsDoc()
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
        var docPath = "$GLOBAL_PATH/personnel"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().uppercase()
            val cleanRank = rank.trim()
            val cleanPassportId = passportId.trim().uppercase().take(30).takeIf { it.isNotEmpty() }
            val cleanDiv = division.trim().uppercase()

            require(cleanName.length in 2..80) { "Nome completo deve ter entre 2 e 80 caracteres." }
            require(cleanRank.length in 1..50) { "Patente ou graduação é obrigatória." }
            require(cleanDiv.length in 1..50) { "Divisão operacional é obrigatória." }

            val col = globalCol("personnel")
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
        var docPath = "$GLOBAL_PATH/personnel/$personnelId"
        return try {
            requireUserId()
            val cleanRank = rank.trim()
            require(personnelId.isNotBlank()) { "ID do efetivo inválido." }
            require(cleanRank.length in 1..50) { "Patente ou graduação é obrigatória." }
            val ref = globalCol("personnel").document(personnelId)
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
        var docPath = "$GLOBAL_PATH/personnel/$personnelId"
        return try {
            requireUserId()
            require(personnelId.isNotBlank()) { "ID do efetivo inválido." }
            val ref = globalCol("personnel").document(personnelId)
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
            handleFirestoreError(e, OperationType.WRITE, "$GLOBAL_PATH/personnel")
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
        val col = globalCol("personnel")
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
        val evalSnap = globalCol("evaluations")
            .whereEqualTo("trashed", false)
            .get()
            .await()
        val evaluations = evalSnap.toObjects(
            CandidateEvaluation::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }

        if (evaluations.isEmpty()) return 0

        val personnelCol = globalCol("personnel")
        val existingSnap = personnelCol.get().await()
        val existingMap = existingSnap.documents.associateBy { doc ->
            val n = doc.getString("fullName").orEmpty().trim().uppercase()
            val d = doc.getString("division").orEmpty().trim().uppercase()
            "$n|$d"
        }

        val seenKeys = mutableSetOf<String>()
        var syncedCount = 0
        val pendingOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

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
                val docRef = personnelCol.document()
                pendingOps.add { batch -> batch.set(docRef, payload) }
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
                    pendingOps.add { batch -> batch.update(existing.reference, updatePayload) }
                    syncedCount++
                }
            }
        }

        if (pendingOps.isNotEmpty()) {
            pendingOps.chunked(BATCH_WRITE_LIMIT).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { apply -> apply(batch) }
                batch.commit().await()
            }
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
        const val GLOBAL_CORP_ID = "global"
        const val GLOBAL_PATH = "corporations/global"
        const val SETTINGS_DOC_ID = "app_config"
        private const val BATCH_WRITE_LIMIT = 400
    }
}
