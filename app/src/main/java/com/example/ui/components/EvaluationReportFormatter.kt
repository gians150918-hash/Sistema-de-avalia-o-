package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.example.data.model.CandidateEvaluation
import com.example.data.model.EvaluationQuestionRecord
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.PersonnelStatus
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionMark
import com.example.data.model.TheoreticalStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EvaluationReportData(
    val candidateName: String,
    val candidateRank: String,
    val candidatePassportId: String = "",
    val candidateRole: PersonnelRole = PersonnelRole.EFETIVO,
    val division: String,
    val evaluatorName: String,
    val evaluatorQra: String,
    val dateText: String,
    val scorePercent: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val pendingCount: Int,
    val theoreticalStatus: TheoreticalStatus,
    val theoreticalNotes: String?,
    val operationalStatus: OperationalStatus,
    val operationalNotes: String?,
    val questionResults: List<EvaluationQuestionRecord>,
)

fun CandidateEvaluation.toReportData(dateText: String): EvaluationReportData = EvaluationReportData(
    candidateName = candidateName,
    candidateRank = candidateRank,
    candidatePassportId = candidatePassportId,
    candidateRole = PersonnelRole.fromRaw(candidateRole),
    division = division,
    evaluatorName = evaluatorName,
    evaluatorQra = evaluatorQra,
    dateText = dateText,
    scorePercent = theoreticalScorePercent.toInt(),
    correctCount = correctCount.toInt(),
    wrongCount = wrongCount.toInt(),
    pendingCount = pendingCount.toInt(),
    theoreticalStatus = TheoreticalStatus.fromRaw(theoreticalStatus),
    theoreticalNotes = theoreticalNotes,
    operationalStatus = OperationalStatus.fromRaw(operationalStatus),
    operationalNotes = operationalNotes,
    questionResults = questionResults,
)

fun currentFormattedDatePtBr(): String {
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    return formatter.format(Date())
}

fun buildEvaluationSummaryText(data: EvaluationReportData): String = buildString {
    appendLine("=== TAFF OPERACIONAL — BOLETIM DE AVALIAÇÃO ===")
    appendLine("DIVISÃO: ${data.division.ifBlank { "-" }}")
    appendLine("CANDIDATO: ${data.candidateName.ifBlank { "-" }} (${data.candidateRank.ifBlank { "-" }})")
    if (data.candidatePassportId.isNotBlank()) {
        appendLine("ID / PASSAPORTE: ${data.candidatePassportId}")
    }
    appendLine("FUNÇÃO: ${data.candidateRole.label}")
    appendLine("DATA: ${data.dateText}")
    appendLine("AVALIADOR: ${data.evaluatorName.ifBlank { "-" }} (QRA ${data.evaluatorQra.ifBlank { "-" }})")
    appendLine()
    appendLine("[ETAPA 01 • AVALIAÇÃO TEÓRICA]")
    appendLine("STATUS: ${data.theoreticalStatus.label}")
    appendLine(
        "DESEMPENHO: ${data.scorePercent}% " +
            "(${data.correctCount} acertos | ${data.wrongCount} erros | ${data.pendingCount} pendentes)"
    )
    if (!data.theoreticalNotes.isNullOrBlank()) {
        appendLine("OBS. TEÓRICA: ${data.theoreticalNotes.trim()}")
    }
    appendLine()
    appendLine("[ETAPA 02 • AVALIAÇÃO OPERACIONAL]")
    appendLine("STATUS: ${data.operationalStatus.label}")
    if (!data.operationalNotes.isNullOrBlank()) {
        appendLine("OBS. OPERACIONAL: ${data.operationalNotes.trim()}")
    }
    append("===============================================")
}

fun buildFullEvaluationText(data: EvaluationReportData): String = buildString {
    appendLine("=== TAFF OPERACIONAL — AVALIAÇÃO COMPLETA ===")
    appendLine("DIVISÃO: ${data.division.ifBlank { "-" }}")
    appendLine("CANDIDATO: ${data.candidateName.ifBlank { "-" }} (${data.candidateRank.ifBlank { "-" }})")
    if (data.candidatePassportId.isNotBlank()) {
        appendLine("ID / PASSAPORTE: ${data.candidatePassportId}")
    }
    appendLine("FUNÇÃO: ${data.candidateRole.label}")
    appendLine("DATA: ${data.dateText}")
    appendLine("AVALIADOR: ${data.evaluatorName.ifBlank { "-" }} (QRA ${data.evaluatorQra.ifBlank { "-" }})")
    appendLine()
    appendLine("[ETAPA 01 • AVALIAÇÃO TEÓRICA]")
    appendLine("STATUS: ${data.theoreticalStatus.label}")
    appendLine(
        "DESEMPENHO: ${data.scorePercent}% " +
            "(${data.correctCount} acertos | ${data.wrongCount} erros | ${data.pendingCount} pendentes)"
    )
    if (!data.theoreticalNotes.isNullOrBlank()) {
        appendLine("OBS. TEÓRICA: ${data.theoreticalNotes.trim()}")
    }
    if (data.questionResults.isNotEmpty()) {
        appendLine()
        appendLine("--- QUESTÕES APLICADAS (${data.questionResults.size}) ---")
        data.questionResults.forEachIndexed { index, item ->
            val catTitle = QuestionCategory.fromRaw(item.category).title
            val markLabel = QuestionMark.fromRaw(item.result).label.uppercase()
            appendLine("${index + 1}. [$catTitle] ${item.prompt}")
            appendLine("   R: ${item.answer}")
            appendLine("   RESULTADO: $markLabel")
        }
    }
    appendLine()
    appendLine("[ETAPA 02 • AVALIAÇÃO OPERACIONAL]")
    appendLine("STATUS: ${data.operationalStatus.label}")
    if (!data.operationalNotes.isNullOrBlank()) {
        appendLine("OBS. OPERACIONAL: ${data.operationalNotes.trim()}")
    }
    append("=============================================")
}

fun copyTextToClipboard(
    context: Context,
    label: String,
    text: String,
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun sharePlainText(
    context: Context,
    subject: String,
    text: String,
    chooserTitle: String = "Compartilhar avaliação",
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
}

fun buildPersonnelRosterText(
    divisionFilter: String?,
    departmentName: String,
    includeAwayMembers: Boolean = true,
    personnel: List<PersonnelMember>,
): String = buildString {
    val cleanDepartment = departmentName.trim().uppercase().ifBlank { "DEPARTAMENTO REDLAND" }
    val scopedPersonnel = if (includeAwayMembers) {
        personnel
    } else {
        personnel.filter { PersonnelStatus.fromRaw(it.status) == PersonnelStatus.ATIVO }
    }

    val distinctDivisions = scopedPersonnel.map { it.division.trim().uppercase() }
        .filter { it.isNotEmpty() }
        .distinct()
    val operationalTitle = when {
        !divisionFilter.isNullOrBlank() -> divisionFilter.trim().uppercase()
        distinctDivisions.size == 1 -> distinctDivisions.first()
        else -> "TODAS AS DIVISÕES"
    }
    val includeDivisionSuffix = divisionFilter.isNullOrBlank() && distinctDivisions.size > 1

    val sorted = scopedPersonnel.sortedWith(
        compareBy<PersonnelMember>(
            { PersonnelRole.fromRaw(it.role).hierarchyOrder },
            { it.fullName },
        )
    )

    fun formatMemberDetails(member: PersonnelMember): String {
        val passportPart = member.passportId.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { " | ${it.uppercase()}" }
            .orEmpty()
        val divPart = if (includeDivisionSuffix) " (${member.division.uppercase()})" else ""
        val awayPart = if (PersonnelStatus.fromRaw(member.status) == PersonnelStatus.AFASTADO) " [AFASTADO]" else ""
        return "[${member.rank.trim().uppercase()}] ${member.fullName.trim().uppercase()}$passportPart$divPart$awayPart"
    }

    val comandoMembers = sorted.filter {
        val r = PersonnelRole.fromRaw(it.role)
        r == PersonnelRole.PRIMEIRO_COMANDO ||
            r == PersonnelRole.SEGUNDO_COMANDO ||
            r == PersonnelRole.TERCEIRO_COMANDO
    }
    val auxiliarMembers = sorted.filter {
        val r = PersonnelRole.fromRaw(it.role)
        r == PersonnelRole.PRIMEIRO_AUXILIAR ||
            r == PersonnelRole.SEGUNDO_AUXILIAR ||
            r == PersonnelRole.TERCEIRO_AUXILIAR
    }
    val efetivoMembers = sorted.filter {
        PersonnelRole.fromRaw(it.role) == PersonnelRole.EFETIVO
    }
    val estagiarioMembers = sorted.filter {
        PersonnelRole.fromRaw(it.role) == PersonnelRole.ESTAGIARIO
    }

    val divider = "━━━━━━━━━━━━━━━━━━━━"

    appendLine("LISTA ATUALIZADA")
    appendLine(operationalTitle)
    appendLine()
    appendLine(divider)

    if (comandoMembers.isNotEmpty()) {
        appendLine()
        appendLine("🎖️ COMANDO")
        appendLine()
        comandoMembers.forEach { member ->
            val role = PersonnelRole.fromRaw(member.role)
            val prefix = when (role) {
                PersonnelRole.PRIMEIRO_COMANDO -> "🥇 1º CMD:"
                PersonnelRole.SEGUNDO_COMANDO -> "🥈 2º CMD:"
                PersonnelRole.TERCEIRO_COMANDO -> "🏅 3º CMD:"
                else -> "🎖️ CMD:"
            }
            appendLine("$prefix ${formatMemberDetails(member)}")
        }
        appendLine()
        appendLine(divider)
    }

    if (auxiliarMembers.isNotEmpty()) {
        appendLine()
        appendLine("🛡️ AUXILIARES")
        appendLine()
        auxiliarMembers.forEach { member ->
            val role = PersonnelRole.fromRaw(member.role)
            val prefix = when (role) {
                PersonnelRole.PRIMEIRO_AUXILIAR -> "🥇 1º AUX:"
                PersonnelRole.SEGUNDO_AUXILIAR -> "🥈 2º AUX:"
                PersonnelRole.TERCEIRO_AUXILIAR -> "🏅 3º AUX:"
                else -> "🛡️ AUX:"
            }
            appendLine("$prefix ${formatMemberDetails(member)}")
        }
        appendLine()
        appendLine(divider)
    }

    if (efetivoMembers.isNotEmpty()) {
        appendLine()
        appendLine("👮 EFETIVO")
        appendLine()
        efetivoMembers.forEach { member ->
            appendLine("🎖️ ${formatMemberDetails(member)}")
        }
        appendLine()
        appendLine(divider)
    }

    if (estagiarioMembers.isNotEmpty()) {
        appendLine()
        appendLine("📚 ESTAGIÁRIOS")
        appendLine()
        estagiarioMembers.forEach { member ->
            appendLine("📝 ${formatMemberDetails(member)}")
        }
        appendLine()
        appendLine(divider)
    }

    appendLine()
    appendLine(cleanDepartment)
    appendLine()
    appendLine("DATA:${currentFormattedDatePtBr()}")
    appendLine()
    append("EFETIVO TOTAL: ${sorted.size.toString().padStart(2, '0')}")
}
