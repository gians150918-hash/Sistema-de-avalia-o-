package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.Normalizer

enum class QuestionCategory(
    val code: String,
    val title: String,
    val description: String,
) {
    REGRAS_RP(
        code = "CAT-01",
        title = "REGRAS DO RP",
        description = "Espaço destinado às perguntas sobre regras gerais do Roleplay."
    ),
    REGRAS_DP(
        code = "CAT-02",
        title = "REGRAS DA DP",
        description = "Espaço destinado às perguntas sobre normas, regulamentos, conduta e procedimentos internos do Departamento de Polícia."
    ),
    CODIGOS_OPERACIONAIS(
        code = "CAT-03",
        title = "CÓDIGOS OPERACIONAIS",
        description = "Espaço destinado às perguntas sobre códigos de comunicação e procedimentos operacionais."
    ),
    INFRACOES(
        code = "CAT-04",
        title = "INFRAÇÕES",
        description = "Espaço destinado às perguntas sobre infrações, classificações e penalidades."
    );

    companion object {
        fun fromRaw(raw: String): QuestionCategory =
            entries.firstOrNull { it.name == raw } ?: REGRAS_RP
    }
}

enum class QuestionMark(val label: String) {
    ACERTOU("Acertou"),
    ERROU("Errou"),
    PENDENTE("Pendente");

    companion object {
        fun fromRaw(raw: String): QuestionMark =
            entries.firstOrNull { it.name == raw } ?: PENDENTE
    }
}

enum class TheoreticalStatus(val label: String) {
    APROVADO("APROVADO"),
    REPROVADO("REPROVADO");

    companion object {
        fun fromRaw(raw: String): TheoreticalStatus =
            entries.firstOrNull { it.name == raw } ?: REPROVADO
    }
}

enum class OperationalStatus(val label: String) {
    APROVADO("APROVADO"),
    REPROVADO("REPROVADO"),
    EM_AVALIACAO("EM AVALIAÇÃO");

    companion object {
        fun fromRaw(raw: String): OperationalStatus =
            entries.firstOrNull { it.name == raw } ?: EM_AVALIACAO
    }
}

enum class TimerMode(val label: String) {
    REGRESSIVO("REGRESSIVO"),
    PROGRESSIVO("PROGRESSIVO");

    companion object {
        fun fromRaw(raw: String): TimerMode =
            entries.firstOrNull { it.name == raw } ?: REGRESSIVO
    }
}

enum class PersonnelRole(
    val label: String,
    val hierarchyOrder: Int,
    val isUniqueSeat: Boolean,
) {
    PRIMEIRO_COMANDO("1º Comando", 0, true),
    SEGUNDO_COMANDO("2º Comando", 1, true),
    TERCEIRO_COMANDO("3º Comando", 2, true),
    PRIMEIRO_AUXILIAR("1º Auxiliar", 3, true),
    SEGUNDO_AUXILIAR("2º Auxiliar", 4, true),
    TERCEIRO_AUXILIAR("3º Auxiliar", 5, true),
    EFETIVO("Efetivo", 6, false),
    ESTAGIARIO("Estagiário", 7, false);

    companion object {
        fun fromRaw(raw: String?): PersonnelRole =
            entries.firstOrNull {
                it.name == raw || it.label.equals(raw?.trim(), ignoreCase = true)
            } ?: EFETIVO
    }
}

enum class PersonnelStatus(val label: String) {
    ATIVO("ATIVO"),
    AFASTADO("AFASTADO");

    companion object {
        fun fromRaw(raw: String?): PersonnelStatus =
            entries.firstOrNull {
                it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: ATIVO
    }
}

@Keep
@IgnoreExtraProperties
data class Division(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InstructorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val qra: String = "",
    val rank: String = "",
    val division: String = "",
    val role: String = "",
    val pinCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BankQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = QuestionCategory.REGRAS_RP.name,
    val prompt: String = "",
    val answer: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EvaluationQuestionRecord(
    val prompt: String = "",
    val answer: String = "",
    val result: String = QuestionMark.PENDENTE.name,
    val category: String = QuestionCategory.REGRAS_RP.name,
)

@Keep
@IgnoreExtraProperties
data class CandidateEvaluation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val candidateName: String = "",
    val candidateRank: String = "",
    val candidatePassportId: String = "",
    val candidateRole: String = PersonnelRole.EFETIVO.name,
    val division: String = "",
    val evaluatorName: String = "",
    val evaluatorQra: String = "",
    val theoreticalScorePercent: Long = 0L,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val pendingCount: Long = 0L,
    val theoreticalStatus: String = TheoreticalStatus.REPROVADO.name,
    val theoreticalNotes: String? = null,
    val operationalStatus: String = OperationalStatus.EM_AVALIACAO.name,
    val operationalNotes: String? = null,
    val questionResults: List<EvaluationQuestionRecord> = emptyList(),
    val trashed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "app_config",
    val userId: String = "",
    val adminPin: String = DEFAULT_ADMIN_PIN,
    val activeInstructorId: String? = null,
    val timerMode: String = TimerMode.REGRESSIVO.name,
    val timerDurationMinutes: Long = DEFAULT_TIMER_MINUTES.toLong(),
    val departmentName: String = DEFAULT_DEPARTMENT_NAME,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val DEFAULT_ADMIN_PIN = "150918"
        const val LEGACY_ADMIN_PIN = "1900"
        const val DEFAULT_TIMER_MINUTES = 15
        const val MIN_TIMER_MINUTES = 1
        const val MAX_TIMER_MINUTES = 60
        const val DEFAULT_DEPARTMENT_NAME = "DEPARTAMENTO REDLAND"
    }
}

@Keep
@IgnoreExtraProperties
data class PersonnelMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val rank: String = "",
    val passportId: String = "",
    val role: String = PersonnelRole.EFETIVO.name,
    val status: String = PersonnelStatus.ATIVO.name,
    val division: String = "",
    val sourceEvaluationId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object DefaultOperationalSeeds {
    val defaultDivisions = listOf("OP RAIO", "OP ROTA")

    val roleChips = listOf(
        "COMANDO",
        "SUBCOMANDO",
        "INSTRUTOR CHEFE",
        "INSTRUTOR",
        "AUXILIAR"
    )

    val baselineQuestions: List<Pair<QuestionCategory, Pair<String, String>>> = listOf(
        // CAT-01: REGRAS DO RP
        QuestionCategory.REGRAS_RP to (
            "É permitido prender um cidadão sem uma causa justificável?" to
                "Não. Toda detenção ou prisão deve possuir uma causa legítima e justificável dentro do RolePlay."
            ),
        QuestionCategory.REGRAS_RP to (
            "O que caracteriza PowerGaming (PG)?" to
                "Executar ações impossíveis na vida real ou forçar situações sem dar chance de reação."
            ),
        QuestionCategory.REGRAS_RP to (
            "O que caracteriza MetaGaming (MG)?" to
                "Utilizar informações obtidas fora do jogo (Discord, stream, chat OOC) dentro do RolePlay."
            ),
        QuestionCategory.REGRAS_RP to (
            "O que é Dark RP e qual a penalidade padrão?" to
                "Práticas extremas e antiéticas proibidas pelas diretrizes gerais, sujeitas a banimento imediato."
            ),
        QuestionCategory.REGRAS_RP to (
            "O que significa Combat Logging (CL)?" to
                "Desconectar-se intencionalmente do servidor para evitar uma abordagem, prisão ou consequência em andamento."
            ),
        // CAT-02: REGRAS DA DP
        QuestionCategory.REGRAS_DP to (
            "É permitido utilizar veículos da corporação para benefício pessoal?" to
                "Não. Os veículos oficiais devem ser utilizados exclusivamente para atividades relacionadas ao serviço policial."
            ),
        QuestionCategory.REGRAS_DP to (
            "Qual a conduta obrigatória ao dar voz de abordagem a um suspeito?" to
                "Comunicar-se de forma clara, respeitosa e firme, informando o motivo da abordagem sempre que seguro."
            ),
        QuestionCategory.REGRAS_DP to (
            "Como proceder com itens ilícitos apreendidos em ocorrência?" to
                "Registrar no boletim de ocorrência e encaminhar imediatamente para apreensão/depósito oficial da DP."
            ),
        QuestionCategory.REGRAS_DP to (
            "Em uma perseguição, quem assume a modulação prioritária na rede de rádio?" to
                "A primeira viatura em contato visual (primária), mantendo informações claras de direção e velocidade."
            ),
        QuestionCategory.REGRAS_DP to (
            "Qual o uso correto da força letal segundo o regulamento da DP?" to
                "Somente em legítima defesa própria ou de terceiros diante de ameaça iminente à vida."
            ),
        // CAT-03: CÓDIGOS OPERACIONAIS
        QuestionCategory.CODIGOS_OPERACIONAIS to (
            "O que significa o Código 04?" to
                "Alta intensidade / Situação crítica exigindo prioridade e atenção máxima na frequência."
            ),
        QuestionCategory.CODIGOS_OPERACIONAIS to (
            "O que significa o Código 0 (QTH / Ocorrência em andamento)?" to
                "Situação sob controle, sem necessidade de apoio adicional imediato."
            ),
        QuestionCategory.CODIGOS_OPERACIONAIS to (
            "O que significa QRR no padrão de comunicação policial?" to
                "Solicitação de reforço / apoio imediato no local informado."
            ),
        QuestionCategory.CODIGOS_OPERACIONAIS to (
            "O que significa QAP na modulação operacional?" to
                "Na escuta / atento à frequência de rádio."
            ),
        QuestionCategory.CODIGOS_OPERACIONAIS to (
            "O que significa QTH na comunicação tática?" to
                "Localização exata ou endereço atual da equipe ou ocorrência."
            ),
        // CAT-04: INFRAÇÕES
        QuestionCategory.INFRACOES to (
            "Qual a infração 1.2?" to
                "Tomada do poder pela força."
            ),
        QuestionCategory.INFRACOES to (
            "Qual a infração 1.10?" to
                "Suborno de policial."
            ),
        QuestionCategory.INFRACOES to (
            "Qual a infração 1.12?" to
                "Ataque a policial."
            ),
        QuestionCategory.INFRACOES to (
            "Qual a infração 2.6?" to
                "Insulto a funcionário público."
            ),
        QuestionCategory.INFRACOES to (
            "Como agir diante de desacato seguido de fuga?" to
                "Modular o ocorrido na rede, iniciar acompanhamento seguro e aplicar as tipificações acumuladas na prisão."
            ),
    )
}

data class ImportQuestionsResult(
    val importedCount: Int,
    val skippedDuplicateCount: Int,
)

data class DuplicateQuestionAudit(
    val duplicatePromptIds: Set<String> = emptySet(),
    val duplicateAnswerIds: Set<String> = emptySet(),
    val redundantPromptCopyIds: List<String> = emptyList(),
) {
    val repeatedGroupCount: Int
        get() = redundantPromptCopyIds.size

    val answerOnlyConflictCount: Int
        get() = (duplicateAnswerIds - duplicatePromptIds).size

    val hasAnyDuplicates: Boolean
        get() = duplicatePromptIds.isNotEmpty() || duplicateAnswerIds.isNotEmpty()
}

data class BulkImportPreview(
    val totalParsed: Int,
    val uniqueNewCount: Int,
    val duplicateCount: Int,
)

object QuestionDuplicateDetector {
    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val punctuationRegex = Regex("[?!.:;,()\\[\\]\"'«»\\-]+")
    private val whitespaceRegex = Regex("\\s+")

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        val noAccents = diacriticsRegex.replace(decomposed, "")
        val noPunct = punctuationRegex.replace(noAccents, " ")
        return whitespaceRegex.replace(noPunct, " ").trim()
    }

    fun audit(questions: List<BankQuestion>): DuplicateQuestionAudit {
        val promptGroups = questions
            .groupBy { normalize(it.prompt) }
            .filterKeys { it.isNotEmpty() }
            .filterValues { it.size > 1 }

        val duplicatePromptIds = mutableSetOf<String>()
        val redundantPromptCopyIds = mutableListOf<String>()
        promptGroups.values.forEach { group ->
            group.forEach { if (it.id.isNotBlank()) duplicatePromptIds.add(it.id) }
            val ordered = group.sortedWith(
                compareBy<BankQuestion>(
                    { it.createdAt?.seconds ?: Long.MAX_VALUE },
                    { it.id },
                )
            )
            ordered.drop(1).forEach { dup ->
                if (dup.id.isNotBlank()) {
                    redundantPromptCopyIds.add(dup.id)
                }
            }
        }

        val duplicateAnswerIds = questions
            .groupBy { normalize(it.answer) }
            .filterKeys { it.isNotEmpty() }
            .filterValues { it.size > 1 }
            .values
            .flatten()
            .mapNotNull { q -> q.id.takeIf { it.isNotBlank() } }
            .toSet()

        return DuplicateQuestionAudit(
            duplicatePromptIds = duplicatePromptIds,
            duplicateAnswerIds = duplicateAnswerIds,
            redundantPromptCopyIds = redundantPromptCopyIds.distinct(),
        )
    }

    fun findPromptMatch(
        prompt: String,
        questions: List<BankQuestion>,
        excludeQuestionId: String? = null,
    ): BankQuestion? {
        val norm = normalize(prompt)
        if (norm.length < 3) return null
        return questions.firstOrNull {
            it.id != excludeQuestionId && normalize(it.prompt) == norm
        }
    }

    fun findAnswerMatch(
        answer: String,
        questions: List<BankQuestion>,
        excludeQuestionId: String? = null,
    ): BankQuestion? {
        val norm = normalize(answer)
        if (norm.length < 2) return null
        return questions.firstOrNull {
            it.id != excludeQuestionId && normalize(it.answer) == norm
        }
    }

    fun parseBulkQaText(raw: String): List<Pair<String, String>> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val results = mutableListOf<Pair<String, String>>()
        var pendingPrompt: String? = null
        for (line in lines) {
            when {
                '|' in line -> {
                    val parts = line.split('|', limit = 2)
                    if (parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        results.add(parts[0].trim() to parts[1].trim())
                    }
                    pendingPrompt = null
                }
                line.startsWith("P:", ignoreCase = true) || line.startsWith("Pergunta:", ignoreCase = true) -> {
                    pendingPrompt = line.substringAfter(':').trim()
                }
                (line.startsWith("R:", ignoreCase = true) || line.startsWith("Resposta:", ignoreCase = true)) && pendingPrompt != null -> {
                    val ans = line.substringAfter(':').trim()
                    if (pendingPrompt.isNotBlank() && ans.isNotBlank()) {
                        results.add(pendingPrompt to ans)
                    }
                    pendingPrompt = null
                }
                line.startsWith("R .", ignoreCase = true) && pendingPrompt != null -> {
                    val ans = line.removePrefix("R .").removePrefix("r .").trim()
                    if (pendingPrompt.isNotBlank() && ans.isNotBlank()) {
                        results.add(pendingPrompt to ans)
                    }
                    pendingPrompt = null
                }
                else -> {
                    if (pendingPrompt == null) {
                        pendingPrompt = line.replace(Regex("^\\d+[.)\\-]\\s*"), "")
                    } else {
                        results.add(pendingPrompt to line)
                        pendingPrompt = null
                    }
                }
            }
        }
        return results
    }

    fun previewBulkImport(raw: String, existingQuestions: List<BankQuestion>): BulkImportPreview {
        val parsed = parseBulkQaText(raw).mapNotNull { (p, a) ->
            val cp = p.trim().take(400)
            val ca = a.trim().take(600)
            if (cp.length >= 3 && ca.isNotEmpty()) cp to ca else null
        }
        if (parsed.isEmpty()) return BulkImportPreview(0, 0, 0)
        val seenPrompts = existingQuestions.map { normalize(it.prompt) }.filter { it.isNotEmpty() }.toMutableSet()
        var uniqueCount = 0
        var duplicateCount = 0
        parsed.forEach { (prompt, _) ->
            val key = normalize(prompt)
            if (key.isNotEmpty() && seenPrompts.add(key)) {
                uniqueCount++
            } else {
                duplicateCount++
            }
        }
        return BulkImportPreview(
            totalParsed = parsed.size,
            uniqueNewCount = uniqueCount,
            duplicateCount = duplicateCount,
        )
    }
}

data class DeleteEvaluationsResult(
    val deletedEvaluationsCount: Int,
    val deletedPersonnelCount: Int,
)

object EvaluationPersonnelLinker {
    fun findLinkedPersonnel(
        evaluationsToDelete: List<CandidateEvaluation>,
        personnel: List<PersonnelMember>,
    ): List<PersonnelMember> {
        if (evaluationsToDelete.isEmpty() || personnel.isEmpty()) return emptyList()
        val targetEvalIds = evaluationsToDelete.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }.toSet()
        val targetNameDivKeys = evaluationsToDelete.mapNotNull { eval ->
            val name = QuestionDuplicateDetector.normalize(eval.candidateName)
            val div = QuestionDuplicateDetector.normalize(eval.division)
            if (name.isNotEmpty() && div.isNotEmpty()) "$name|$div" else null
        }.toSet()

        return personnel.filter { member ->
            if (member.id.isBlank()) return@filter false
            val linkedBySource = !member.sourceEvaluationId.isNullOrBlank() &&
                member.sourceEvaluationId in targetEvalIds
            val memberKey = "${QuestionDuplicateDetector.normalize(member.fullName)}|${QuestionDuplicateDetector.normalize(member.division)}"
            val linkedByNameDiv = memberKey in targetNameDivKeys
            linkedBySource || linkedByNameDiv
        }.distinctBy { it.id }
    }
}


