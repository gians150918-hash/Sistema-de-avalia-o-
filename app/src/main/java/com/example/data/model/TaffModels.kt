package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
