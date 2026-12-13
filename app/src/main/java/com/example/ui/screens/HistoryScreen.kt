package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CandidateEvaluation
import com.example.data.model.Division
import com.example.data.model.OperationalStatus
import com.example.data.model.PersonnelRole
import com.example.data.model.QuestionMark
import com.example.data.model.TheoreticalStatus
import com.example.ui.components.AdminActiveBanner
import com.example.ui.components.AdminUnlockDialog
import com.example.ui.components.DeleteDivisionConfirmDialog
import com.example.ui.components.NewDivisionDialog
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.buildEvaluationSummaryText
import com.example.ui.components.buildFullEvaluationText
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.sharePlainText
import com.example.ui.components.toReportData
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GreenOk
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HistoryScreen(
    divisions: List<Division>,
    evaluations: List<CandidateEvaluation>,
    adminUnlocked: Boolean,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onCreateDivision: (String) -> Unit,
    onDeleteDivision: (String) -> Unit,
    onEditEvaluation: (CandidateEvaluation) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreEvaluation: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onBackHome: () -> Unit,
) {
    val context = LocalContext.current
    var selectedDivisionFilter by remember { mutableStateOf<String?>(null) }
    var showTrash by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showNewDivisionDialog by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }
    var pendingNewDivisionAfterUnlock by remember { mutableStateOf(false) }
    var divisionToDelete by remember { mutableStateOf<Division?>(null) }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }

    val activeEvaluations = remember(evaluations) { evaluations.filter { !it.trashed } }
    val trashedEvaluations = remember(evaluations) { evaluations.filter { it.trashed } }

    val filteredList = remember(evaluations, showTrash, selectedDivisionFilter, searchQuery) {
        val base = if (showTrash) trashedEvaluations else activeEvaluations
        base.filter { eval ->
            selectedDivisionFilter == null || eval.division.equals(selectedDivisionFilter, ignoreCase = true)
        }.filter { eval ->
            searchQuery.isBlank() ||
                eval.candidateName.contains(searchQuery, ignoreCase = true) ||
                eval.candidateRank.contains(searchQuery, ignoreCase = true)
        }
    }

    TacticalScaffoldContainer {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TacticalTopBar(onBackClick = onBackHome)

                TacticalSectionHeader(
                    sectorCode = "SETOR OP-03",
                    title = "HISTÓRICO DE CANDIDATOS",
                    subtitle = "Registros de prova por divisão operacional.",
                )

                if (adminUnlocked) {
                    AdminActiveBanner(onLockAdmin = onLockAdmin)
                }

                // Admin & New Division Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TacticalButtonOutline(
                        text = if (adminUnlocked) "Configurações" else "Desbloquear Admin",
                        icon = if (adminUnlocked) Icons.Filled.Shield else Icons.Filled.LockOpen,
                        onClick = {
                            if (adminUnlocked) {
                                onNavigateToSettings()
                            } else {
                                pendingNewDivisionAfterUnlock = false
                                showAdminUnlockDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        testTag = "history_admin_button",
                    )
                    TacticalButtonRed(
                        text = "+ Nova Divisão",
                        onClick = {
                            if (adminUnlocked) {
                                showNewDivisionDialog = true
                            } else {
                                pendingNewDivisionAfterUnlock = true
                                showAdminUnlockDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "history_new_division_button",
                    )
                }

                // DIVISÕES OPERACIONAIS
                Text(
                    text = "DIVISÕES OPERACIONAIS",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DivisionFilterCard(
                        name = "TODAS AS DIVISÕES",
                        count = activeEvaluations.size,
                        selected = selectedDivisionFilter == null,
                        onClick = { selectedDivisionFilter = null },
                    )
                    divisions.forEach { div ->
                        val count = activeEvaluations.count { it.division.equals(div.name, ignoreCase = true) }
                        DivisionFilterCard(
                            name = div.name,
                            count = count,
                            selected = selectedDivisionFilter.equals(div.name, ignoreCase = true),
                            onClick = { selectedDivisionFilter = div.name },
                            onDeleteClick = if (adminUnlocked) {
                                { divisionToDelete = div }
                            } else {
                                null
                            },
                            deleteTestTag = "history_delete_division_${div.id}",
                        )
                    }
                }

                // Avaliações | Lixeira Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tab_evaluations")
                            .clickable { showTrash = false },
                        color = if (!showTrash) RedPrimary else BgElevated,
                        border = BorderStroke(1.dp, if (!showTrash) RedPrimary else BorderSubtle),
                        shape = RoundedCornerShape(2.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Avaliações (${activeEvaluations.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextMain,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tab_trash")
                            .clickable { showTrash = true },
                        color = if (showTrash) RedPrimary else BgElevated,
                        border = BorderStroke(1.dp, if (showTrash) RedPrimary else BorderSubtle),
                        shape = RoundedCornerShape(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = TextMain,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lixeira (${trashedEvaluations.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextMain,
                            )
                        }
                    }
                }

                TacticalTextField(
                    label = "PESQUISAR POR NOME OU PATENTE",
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Nome ou patente do efetivo",
                    testTag = "history_search_input",
                )

                Text(
                    text = if (showTrash) "LIXEIRA (${filteredList.size})" else "REGISTROS DE PROVA (${filteredList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )

                if (filteredList.isEmpty()) {
                    TacticalCard {
                        Text(
                            text = if (showTrash) "Nenhum registro na lixeira." else "Nenhuma avaliação registrada para este filtro.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                } else {
                    filteredList.forEach { eval ->
                        val isExpanded = expandedId == eval.id
                        val dateText = eval.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Hoje"
                        val theoStatus = TheoreticalStatus.fromRaw(eval.theoreticalStatus)
                        val opStatus = OperationalStatus.fromRaw(eval.operationalStatus)

                        TacticalCard(
                            highlightBorder = isExpanded,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        expandedId = if (isExpanded) null else eval.id
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = eval.division,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RedPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = eval.candidateName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextMain,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${eval.candidateRank} • $dateText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted,
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Recolher" else "Expandir",
                                    tint = TextMuted,
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                                    val passportLine = eval.candidatePassportId.trim()
                                        .takeIf { it.isNotEmpty() }
                                        ?.let { " • ID: $it" }
                                        .orEmpty()
                                    Text(
                                        text = "Avaliador: ${eval.evaluatorName} (${eval.evaluatorQra})\n" +
                                            "Unidade: ${eval.division} • Função: ${PersonnelRole.fromRaw(eval.candidateRole).label}$passportLine",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted,
                                    )

                                    Column {
                                        Text(
                                            text = "TEÓRICA",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RedPrimary,
                                        )
                                        Text(
                                            text = theoStatus.label,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (theoStatus == TheoreticalStatus.APROVADO) GreenOk else RedPrimary,
                                        )
                                        Text(
                                            text = "${eval.correctCount} acertos • ${eval.wrongCount} erros • ${eval.pendingCount} pendentes • ${eval.theoreticalScorePercent}.0%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "OPERACIONAL",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RedPrimary,
                                        )
                                        Text(
                                            text = opStatus.label,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = when (opStatus) {
                                                OperationalStatus.APROVADO -> GreenOk
                                                OperationalStatus.REPROVADO -> RedPrimary
                                                OperationalStatus.EM_AVALIACAO -> AmberWarn
                                            },
                                        )
                                    }

                                    if (!eval.theoreticalNotes.isNullOrBlank()) {
                                        Text(
                                            text = "Obs. Teórica: ${eval.theoreticalNotes}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }
                                    if (!eval.operationalNotes.isNullOrBlank()) {
                                        Text(
                                            text = "Obs. Operacional: ${eval.operationalNotes}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }

                                    if (eval.questionResults.isNotEmpty()) {
                                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                                        eval.questionResults.forEachIndexed { idx, qr ->
                                            val mark = QuestionMark.fromRaw(qr.result)
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = "${idx + 1}. ${qr.prompt}",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextMain,
                                                )
                                                Text(
                                                    text = "R . ${qr.answer}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextMuted,
                                                )
                                                Text(
                                                    text = mark.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = when (mark) {
                                                        QuestionMark.ACERTOU -> GreenOk
                                                        QuestionMark.ERROU -> RedPrimary
                                                        QuestionMark.PENDENTE -> AmberWarn
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        TacticalButtonOutline(
                                            text = "COPIAR RESUMO",
                                            icon = Icons.Filled.ContentCopy,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            testTag = "copy_summary_${eval.id}",
                                            onClick = {
                                                val summary = buildEvaluationSummaryText(eval.toReportData(dateText))
                                                copyTextToClipboard(context, "Resumo TAFF Operacional", summary)
                                                onShowMessage("Resumo da avaliação copiado para a área de transferência.")
                                            },
                                        )
                                        TacticalButtonOutline(
                                            text = "COPIAR COMPLETA",
                                            icon = Icons.Filled.ContentCopy,
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            testTag = "copy_full_${eval.id}",
                                            onClick = {
                                                val fullText = buildFullEvaluationText(eval.toReportData(dateText))
                                                copyTextToClipboard(context, "Avaliação Completa TAFF Operacional", fullText)
                                                onShowMessage("Avaliação completa copiada para a área de transferência.")
                                            },
                                        )
                                    }

                                    TacticalButtonOutline(
                                        text = "COMPARTILHAR AVALIAÇÃO COMPLETA",
                                        icon = Icons.Filled.Share,
                                        testTag = "share_full_${eval.id}",
                                        onClick = {
                                            val fullText = buildFullEvaluationText(eval.toReportData(dateText))
                                            sharePlainText(
                                                context = context,
                                                subject = "TAFF Operacional — ${eval.candidateName}",
                                                text = fullText,
                                                chooserTitle = "Compartilhar avaliação completa",
                                            )
                                        },
                                    )

                                    if (!eval.trashed) {
                                        TacticalButtonOutline(
                                            text = "EDITAR AVALIAÇÃO",
                                            icon = Icons.Filled.Edit,
                                            onClick = { onEditEvaluation(eval) },
                                        )
                                        TacticalButtonRed(
                                            text = "Mover para Lixeira",
                                            icon = Icons.Filled.Delete,
                                            onClick = { onMoveToTrash(eval.id) },
                                        )
                                    } else {
                                        TacticalButtonOutline(
                                            text = "RESTAURAR REGISTRO",
                                            icon = Icons.Filled.Restore,
                                            iconTint = GreenOk,
                                            onClick = { onRestoreEvaluation(eval.id) },
                                        )
                                        TacticalButtonRed(
                                            text = "EXCLUIR PERMANENTEMENTE",
                                            icon = Icons.Filled.Delete,
                                            onClick = { onDeletePermanently(eval.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showNewDivisionDialog) {
        NewDivisionDialog(
            onDismiss = { showNewDivisionDialog = false },
            onConfirm = { name ->
                onCreateDivision(name)
                showNewDivisionDialog = false
            },
        )
    }

    if (showAdminUnlockDialog) {
        AdminUnlockDialog(
            onDismiss = {
                showAdminUnlockDialog = false
                pendingNewDivisionAfterUnlock = false
            },
            onUnlockAdmin = { pin ->
                val unlocked = onUnlockAdmin(pin)
                if (unlocked && pendingNewDivisionAfterUnlock) {
                    pendingNewDivisionAfterUnlock = false
                    showNewDivisionDialog = true
                }
                unlocked
            },
            subtitle = "Apenas o administrador pode adicionar ou excluir divisões operacionais.",
        )
    }

    divisionToDelete?.let { div ->
        DeleteDivisionConfirmDialog(
            divisionName = div.name,
            onDismiss = { divisionToDelete = null },
            onConfirm = {
                if (selectedDivisionFilter.equals(div.name, ignoreCase = true)) {
                    selectedDivisionFilter = null
                }
                onDeleteDivision(div.id)
                divisionToDelete = null
            },
        )
    }
}

@Composable
private fun DivisionFilterCard(
    name: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    deleteTestTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .background(BgCard)
            .border(1.dp, if (selected) RedPrimary else BorderSubtle)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = if (onDeleteClick != null) 6.dp else 16.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = TextMain,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                color = RedPrimary,
            )
            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .then(if (deleteTestTag != null) Modifier.testTag(deleteTestTag) else Modifier),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Excluir divisão $name",
                        tint = RedPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
