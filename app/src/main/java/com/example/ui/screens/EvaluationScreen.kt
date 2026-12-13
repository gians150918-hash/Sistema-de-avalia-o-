package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.BankQuestion
import com.example.data.model.CandidateEvaluation
import com.example.data.model.Division
import com.example.data.model.EvaluationQuestionRecord
import com.example.data.model.InstructorProfile
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionMark
import com.example.data.model.TheoreticalStatus
import com.example.data.model.TimerMode
import com.example.ui.components.EvaluationReportData
import com.example.ui.components.QuestionQuantityControl
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalDropdownField
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTimerHeaderBar
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.buildFullEvaluationText
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.currentFormattedDatePtBr
import com.example.ui.components.sharePlainText
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgInput
import com.example.ui.theme.BgTrack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GreenOk
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil

@Composable
fun EvaluationScreen(
    divisions: List<Division>,
    questions: List<BankQuestion>,
    personnel: List<PersonnelMember>,
    activeInstructor: InstructorProfile?,
    fallbackEvaluatorName: String,
    editingEvaluation: CandidateEvaluation?,
    defaultTimerMode: TimerMode,
    defaultTimerDurationMinutes: Int,
    onSaveEvaluation: (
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
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    onBackHome: () -> Unit,
) {
    val context = LocalContext.current
    val divisionOptions = remember(divisions) {
        divisions.map { it.name }.ifEmpty { listOf("OP RAIO", "OP ROTA") }
    }

    var candidateName by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation?.candidateName.orEmpty())
    }
    var candidateRank by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation?.candidateRank.orEmpty())
    }
    var candidatePassportId by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation?.candidatePassportId.orEmpty())
    }
    var selectedRole by remember(editingEvaluation?.id) {
        mutableStateOf(
            editingEvaluation?.let { PersonnelRole.fromRaw(it.candidateRole) }
                ?: PersonnelRole.EFETIVO
        )
    }
    var selectedDivision by remember(editingEvaluation?.id, divisionOptions) {
        mutableStateOf(
            editingEvaluation?.division?.takeIf { it.isNotBlank() }
                ?: activeInstructor?.division?.takeIf { it.isNotBlank() }
                ?: divisionOptions.first()
        )
    }
    var theoreticalNotes by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation?.theoreticalNotes.orEmpty())
    }
    var operationalStatus by remember(editingEvaluation?.id) {
        mutableStateOf(
            editingEvaluation?.let { OperationalStatus.fromRaw(it.operationalStatus) }
                ?: OperationalStatus.EM_AVALIACAO
        )
    }
    var operationalNotes by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation?.operationalNotes.orEmpty())
    }

    var questionsPerCategory by remember(editingEvaluation?.id) {
        val initialSize = editingEvaluation?.questionResults?.size ?: 0
        val inferred = if (initialSize > 0) (initialSize / 4).coerceIn(1, 10) else 5
        mutableIntStateOf(inferred)
    }

    var evaluationStarted by remember(editingEvaluation?.id) {
        mutableStateOf(editingEvaluation != null)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val drawnQuestions = remember(editingEvaluation?.id) {
        mutableStateListOf<EvaluationQuestionRecord>().apply {
            editingEvaluation?.questionResults?.let { addAll(it) }
        }
    }

    val safeDefaultMinutes = defaultTimerDurationMinutes.coerceIn(
        AppSettings.MIN_TIMER_MINUTES,
        AppSettings.MAX_TIMER_MINUTES,
    )
    var activeTimerMode by remember(editingEvaluation?.id) {
        mutableStateOf(defaultTimerMode)
    }
    var displaySeconds by remember(editingEvaluation?.id) {
        mutableIntStateOf(
            if (defaultTimerMode == TimerMode.REGRESSIVO) safeDefaultMinutes * 60 else 0
        )
    }
    var timerRunning by remember(editingEvaluation?.id) { mutableStateOf(false) }
    var hasUserInteractedWithTimer by remember(editingEvaluation?.id) { mutableStateOf(false) }

    LaunchedEffect(defaultTimerMode, safeDefaultMinutes) {
        if (!hasUserInteractedWithTimer && !timerRunning) {
            activeTimerMode = defaultTimerMode
            displaySeconds = if (defaultTimerMode == TimerMode.REGRESSIVO) safeDefaultMinutes * 60 else 0
        }
    }

    LaunchedEffect(timerRunning, activeTimerMode) {
        if (!timerRunning) return@LaunchedEffect
        while (timerRunning) {
            if (activeTimerMode == TimerMode.REGRESSIVO && displaySeconds <= 0) {
                timerRunning = false
                break
            }
            delay(1000L)
            if (activeTimerMode == TimerMode.REGRESSIVO) {
                displaySeconds = (displaySeconds - 1).coerceAtLeast(0)
                if (displaySeconds <= 0) {
                    timerRunning = false
                }
            } else {
                displaySeconds++
            }
        }
    }

    fun drawBalancedQuestions(perCategory: Int) {
        val targetTotal = (perCategory * QuestionCategory.entries.size).coerceIn(4, 40)
        val picked = mutableListOf<EvaluationQuestionRecord>()
        QuestionCategory.entries.forEach { cat ->
            val pool = questions.filter { it.category == cat.name }.shuffled()
            pool.take(perCategory).forEach { q ->
                picked.add(
                    EvaluationQuestionRecord(
                        prompt = q.prompt,
                        answer = q.answer,
                        result = QuestionMark.PENDENTE.name,
                        category = q.category,
                    )
                )
            }
        }
        if (picked.size < targetTotal) {
            val alreadyPrompts = picked.map { it.prompt }.toSet()
            questions.filter { it.prompt !in alreadyPrompts }
                .shuffled()
                .take(targetTotal - picked.size)
                .forEach { q ->
                    picked.add(
                        EvaluationQuestionRecord(
                            prompt = q.prompt,
                            answer = q.answer,
                            result = QuestionMark.PENDENTE.name,
                            category = q.category,
                        )
                    )
                }
        }
        drawnQuestions.clear()
        drawnQuestions.addAll(picked)
    }

    val evaluatorName = activeInstructor?.fullName
        ?: fallbackEvaluatorName.ifBlank { "AVALIADOR INTERNO" }
    val evaluatorQra = activeInstructor?.qra ?: "COMANDO"

    val correctCount = drawnQuestions.count { it.result == QuestionMark.ACERTOU.name }
    val wrongCount = drawnQuestions.count { it.result == QuestionMark.ERROU.name }
    val pendingCount = drawnQuestions.count { it.result == QuestionMark.PENDENTE.name }
    val totalDrawn = drawnQuestions.size
    val scorePercent = if (totalDrawn > 0) (correctCount * 100.0) / totalDrawn else 0.0
    val theoreticalApproved = totalDrawn > 0 && scorePercent >= 70.0
    val targetTotalPreview = questionsPerCategory * QuestionCategory.entries.size
    val activeTotalForGoal = if (totalDrawn > 0) totalDrawn else targetTotalPreview
    val minHitsForGoal = ceil(activeTotalForGoal * 0.70).toInt()

    val occupyingMember = remember(personnel, selectedDivision, selectedRole, candidateName) {
        if (!selectedRole.isUniqueSeat) {
            null
        } else {
            val cleanName = candidateName.trim()
            personnel.firstOrNull { member ->
                member.division.equals(selectedDivision, ignoreCase = true) &&
                    PersonnelRole.fromRaw(member.role) == selectedRole &&
                    !member.fullName.equals(cleanName, ignoreCase = true)
            }
        }
    }

    fun buildCurrentReportData(): EvaluationReportData = EvaluationReportData(
        candidateName = candidateName.trim().uppercase(),
        candidateRank = candidateRank.trim(),
        candidatePassportId = candidatePassportId.trim().uppercase(),
        candidateRole = selectedRole,
        division = selectedDivision,
        evaluatorName = evaluatorName,
        evaluatorQra = evaluatorQra,
        dateText = currentFormattedDatePtBr(),
        scorePercent = scorePercent.toInt().coerceIn(0, 100),
        correctCount = correctCount,
        wrongCount = wrongCount,
        pendingCount = pendingCount,
        theoreticalStatus = if (theoreticalApproved) TheoreticalStatus.APROVADO else TheoreticalStatus.REPROVADO,
        theoreticalNotes = theoreticalNotes,
        operationalStatus = operationalStatus,
        operationalNotes = operationalNotes,
        questionResults = drawnQuestions.toList(),
    )

    TacticalScaffoldContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Fixed header: TopBar + Always-Visible Sticky Timer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TacticalTopBar(onBackClick = onBackHome)
                TacticalTimerHeaderBar(
                    timerMode = activeTimerMode,
                    displaySeconds = displaySeconds,
                    timerRunning = timerRunning,
                    onToggleRunning = {
                        hasUserInteractedWithTimer = true
                        if (activeTimerMode == TimerMode.REGRESSIVO && displaySeconds <= 0) {
                            displaySeconds = safeDefaultMinutes * 60
                        }
                        timerRunning = !timerRunning
                    },
                    onReset = {
                        hasUserInteractedWithTimer = true
                        timerRunning = false
                        displaySeconds = if (activeTimerMode == TimerMode.REGRESSIVO) safeDefaultMinutes * 60 else 0
                    },
                    onToggleMode = {
                        hasUserInteractedWithTimer = true
                        timerRunning = false
                        val nextMode = if (activeTimerMode == TimerMode.REGRESSIVO) {
                            TimerMode.PROGRESSIVO
                        } else {
                            TimerMode.REGRESSIVO
                        }
                        activeTimerMode = nextMode
                        displaySeconds = if (nextMode == TimerMode.REGRESSIVO) safeDefaultMinutes * 60 else 0
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Scrollable Evaluation Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                TacticalSectionHeader(
                    sectorCode = "SETOR OP-01",
                    title = if (editingEvaluation != null) "EDITAR AVALIAÇÃO" else "INICIAR AVALIAÇÃO",
                    subtitle = "Aplicação de prova teórica e avaliação operacional de campo.",
                )

                // Candidate Setup Card
                TacticalCard(redTop = true) {
                    Text(
                        text = "DADOS DO CANDIDATO",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TacticalTextField(
                        label = "NOME DO CANDIDATO",
                        value = candidateName,
                        onValueChange = { candidateName = it; validationError = null },
                        placeholder = "Ex.: Isis Klavamuti",
                        testTag = "eval_candidate_name",
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TacticalTextField(
                        label = "PATENTE OU GRADUAÇÃO",
                        value = candidateRank,
                        onValueChange = { candidateRank = it; validationError = null },
                        placeholder = "Ex.: Soldado, Cabo, Sargento",
                        testTag = "eval_candidate_rank",
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TacticalTextField(
                        label = "ID / PASSAPORTE OU QRA (OPCIONAL)",
                        value = candidatePassportId,
                        onValueChange = { candidatePassportId = it },
                        placeholder = "Ex.: ID 123 ou QRA 01",
                        testTag = "eval_candidate_passport",
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TacticalDropdownField(
                        label = "DIVISÃO OPERACIONAL",
                        selectedValue = selectedDivision,
                        options = divisionOptions,
                        onOptionSelected = { selectedDivision = it },
                        testTag = "eval_division_dropdown",
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TacticalDropdownField(
                        label = "FUNÇÃO NA DIVISÃO",
                        selectedValue = selectedRole.label,
                        options = PersonnelRole.entries.map { it.label },
                        onOptionSelected = { label -> selectedRole = PersonnelRole.fromRaw(label) },
                        testTag = "eval_role_dropdown",
                    )

                    if (occupyingMember != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AmberWarn.copy(alpha = 0.12f))
                                .border(1.dp, AmberWarn)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Cargo já ocupado",
                                tint = AmberWarn,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Atenção: ${occupyingMember.fullName} (${occupyingMember.rank}) já ocupa ${selectedRole.label} em $selectedDivision.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberWarn,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    QuestionQuantityControl(
                        questionsPerCategory = questionsPerCategory,
                        onDecrement = {
                            if (questionsPerCategory > 1) questionsPerCategory--
                        },
                        onIncrement = {
                            if (questionsPerCategory < 10) questionsPerCategory++
                        },
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgInput)
                            .border(1.dp, BorderSubtle)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "AVALIADOR RESPONSÁVEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            Text(
                                text = "$evaluatorName ($evaluatorQra)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMain,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (!evaluationStarted) {
                        Spacer(modifier = Modifier.height(16.dp))
                        TacticalButtonRed(
                            text = "INICIAR AVALIAÇÃO",
                            icon = Icons.Filled.PlayArrow,
                            testTag = "start_evaluation_button",
                            onClick = {
                                if (candidateName.trim().length < 2 || candidateRank.trim().isEmpty()) {
                                    validationError = "Informe nome e patente do candidato antes de iniciar."
                                } else {
                                    validationError = null
                                    evaluationStarted = true
                                    if (drawnQuestions.isEmpty()) {
                                        drawBalancedQuestions(questionsPerCategory)
                                    }
                                    hasUserInteractedWithTimer = true
                                    timerRunning = true
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TacticalButtonOutline(
                            text = "VOLTAR À TELA INICIAL",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onBackHome,
                            testTag = "eval_back_home_top",
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RedPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (evaluationStarted) {
                    // ETAPA 01: AVALIAÇÃO TEÓRICA
                    TacticalCard {
                        Text(
                            text = "ETAPA 01 • CONHECIMENTO",
                            style = MaterialTheme.typography.labelMedium,
                            color = RedPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "AVALIAÇÃO TEÓRICA",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextMain,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$activeTotalForGoal perguntas • $questionsPerCategory por categoria • Aprovação: $minHitsForGoal acertos (mínimo de 70%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        QuestionQuantityControl(
                            questionsPerCategory = questionsPerCategory,
                            onDecrement = {
                                if (questionsPerCategory > 1) questionsPerCategory--
                            },
                            onIncrement = {
                                if (questionsPerCategory < 10) questionsPerCategory++
                            },
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        TacticalButtonRed(
                            text = "SORTEAR $targetTotalPreview PERGUNTAS",
                            icon = Icons.Filled.Shuffle,
                            testTag = "draw_questions_button",
                            onClick = { drawBalancedQuestions(questionsPerCategory) },
                        )

                        if (drawnQuestions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BgInput)
                                    .border(1.dp, BorderSubtle)
                                    .padding(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (theoreticalApproved) "TEÓRICA: APROVADO" else "TEÓRICA: EM PROGRESSO / REPROVADO",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (theoreticalApproved) GreenOk else RedPrimary,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", scorePercent),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextMain,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$correctCount acertos • $wrongCount erros • $pendingCount pendentes",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .background(BgTrack),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((scorePercent / 100.0).toFloat().coerceIn(0f, 1f))
                                            .height(8.dp)
                                            .background(if (theoreticalApproved) GreenOk else RedPrimary),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            drawnQuestions.forEachIndexed { idx, item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                ) {
                                    Text(
                                        text = QuestionCategory.fromRaw(item.category).title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RedPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${idx + 1}. ${item.prompt}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextMain,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "R . ${item.answer}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        QuestionMark.entries.forEach { mark ->
                                            val selected = item.result == mark.name
                                            val activeColor = when (mark) {
                                                QuestionMark.ACERTOU -> GreenOk
                                                QuestionMark.ERROU -> RedPrimary
                                                QuestionMark.PENDENTE -> AmberWarn
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        drawnQuestions[idx] = item.copy(result = mark.name)
                                                    },
                                                color = if (selected) activeColor.copy(alpha = 0.16f) else BgInput,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) activeColor else BorderSubtle,
                                                ),
                                                shape = RoundedCornerShape(2.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 10.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = mark.label.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) activeColor else TextMuted,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (idx < drawnQuestions.lastIndex) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        TacticalTextField(
                            label = "OBSERVAÇÕES",
                            value = theoreticalNotes,
                            onValueChange = { theoreticalNotes = it },
                            placeholder = "Observações sobre a avaliação teórica...",
                            singleLine = false,
                            minLines = 3,
                            testTag = "eval_theoretical_notes",
                        )
                    }

                    // ETAPA 02: AVALIAÇÃO OPERACIONAL
                    TacticalCard(redTop = true) {
                        Text(
                            text = "ETAPA 02 • CAMPO",
                            style = MaterialTheme.typography.labelMedium,
                            color = RedPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "AVALIAÇÃO OPERACIONAL",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextMain,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Registro da conduta tática, postura e execução prática do candidato.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "RESULTADO",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMain,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(
                                Triple(OperationalStatus.APROVADO, Icons.Filled.Check, GreenOk),
                                Triple(OperationalStatus.REPROVADO, Icons.Filled.Close, RedPrimary),
                                Triple(OperationalStatus.EM_AVALIACAO, Icons.Filled.Schedule, AmberWarn),
                            ).forEach { (statusOption, icon, accent) ->
                                val selected = operationalStatus == statusOption
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("op_status_${statusOption.name}")
                                        .clickable { operationalStatus = statusOption },
                                    color = if (selected) accent.copy(alpha = 0.12f) else BgInput,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) RedPrimary else BorderSubtle,
                                    ),
                                    shape = RoundedCornerShape(2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) TextMain else TextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = statusOption.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) TextMain else TextMuted,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        TacticalTextField(
                            label = "OBSERVAÇÕES",
                            value = operationalNotes,
                            onValueChange = { operationalNotes = it },
                            placeholder = "Registre desempenho prático, disciplina tática, tempo de resposta e observações de campo...",
                            singleLine = false,
                            minLines = 4,
                            testTag = "eval_operational_notes",
                        )
                    }

                    // Copy & Share Full Evaluation Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TacticalButtonOutline(
                            text = "COPIAR COMPLETA",
                            icon = Icons.Filled.ContentCopy,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            testTag = "eval_copy_full_button",
                            onClick = {
                                val fullText = buildFullEvaluationText(buildCurrentReportData())
                                copyTextToClipboard(context, "Avaliação Completa TAFF Operacional", fullText)
                                onShowMessage("Avaliação completa copiada para a área de transferência.")
                            },
                        )
                        TacticalButtonOutline(
                            text = "COMPARTILHAR",
                            icon = Icons.Filled.Share,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            testTag = "eval_share_full_button",
                            onClick = {
                                val fullText = buildFullEvaluationText(buildCurrentReportData())
                                sharePlainText(
                                    context = context,
                                    subject = "TAFF Operacional — ${candidateName.ifBlank { "Avaliação" }}",
                                    text = fullText,
                                    chooserTitle = "Compartilhar avaliação completa",
                                )
                            },
                        )
                    }

                    TacticalButtonRed(
                        text = if (editingEvaluation != null) "ATUALIZAR AVALIAÇÃO NO HISTÓRICO" else "REGISTRAR AVALIAÇÃO NO HISTÓRICO",
                        icon = Icons.Filled.Save,
                        testTag = "save_evaluation_button",
                        onClick = {
                            if (candidateName.trim().length < 2 || candidateRank.trim().isEmpty()) {
                                validationError = "Informe nome e patente do candidato."
                            } else {
                                validationError = null
                                onSaveEvaluation(
                                    editingEvaluation?.id,
                                    candidateName,
                                    candidateRank,
                                    candidatePassportId,
                                    selectedRole,
                                    selectedDivision,
                                    evaluatorName,
                                    evaluatorQra,
                                    theoreticalNotes,
                                    operationalStatus,
                                    operationalNotes,
                                    drawnQuestions.toList(),
                                )
                            }
                        },
                    )

                    TacticalButtonOutline(
                        text = "VOLTAR À TELA INICIAL",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBackHome,
                        testTag = "eval_back_home_bottom",
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
