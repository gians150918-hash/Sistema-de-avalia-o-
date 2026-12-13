package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.BankQuestion
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionDuplicateDetector
import com.example.ui.components.AdminActiveBanner
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTopBar
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionBankScreen(
    questions: List<BankQuestion>,
    adminUnlocked: Boolean,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onSaveQuestion: (questionId: String?, category: QuestionCategory, prompt: String, answer: String) -> Unit,
    onImportText: (category: QuestionCategory, rawText: String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onRemoveDuplicateQuestions: (List<String>) -> Unit,
    onBackHome: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(QuestionCategory.REGRAS_RP) }
    var searchQuery by remember { mutableStateOf("") }
    var filterOnlyDuplicates by remember { mutableStateOf(false) }

    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<BankQuestion?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }
    var showCleanDuplicatesDialog by remember { mutableStateOf(false) }

    val audit = remember(questions) { QuestionDuplicateDetector.audit(questions) }

    val categoryQuestions = remember(questions, selectedCategory, searchQuery, filterOnlyDuplicates, audit) {
        questions
            .filter { it.category == selectedCategory.name }
            .filter { q ->
                !filterOnlyDuplicates ||
                    q.id in audit.duplicatePromptIds ||
                    q.id in audit.duplicateAnswerIds
            }
            .filter { q ->
                searchQuery.isBlank() ||
                    q.prompt.contains(searchQuery, ignoreCase = true) ||
                    q.answer.contains(searchQuery, ignoreCase = true)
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
                    sectorCode = "SETOR OP-02",
                    title = "BANCO DE QUESTÕES",
                    subtitle = "Banco global sincronizado • Verificação automática de repetições.",
                )

                if (adminUnlocked) {
                    AdminActiveBanner(onLockAdmin = onLockAdmin)
                } else {
                    TacticalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MODO LEITURA • DESBLOQUEIE PARA EDITAR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RedPrimary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Você pode consultar o banco compartilhado livremente ou autenticar como administrador para adicionar, importar ou limpar questões.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        TacticalButtonOutline(
                            text = "DESBLOQUEAR ADMIN",
                            icon = Icons.Filled.LockOpen,
                            onClick = { showAdminUnlockDialog = true },
                            testTag = "questions_unlock_admin_button",
                        )
                    }
                }

                if (audit.hasAnyDuplicates) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgCard)
                            .border(1.dp, AmberWarn)
                            .padding(16.dp)
                            .testTag("duplicate_audit_banner"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Alerta de duplicidade",
                                tint = AmberWarn,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "AUDITORIA • REPETIÇÕES DETECTADAS",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWarn,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        val summaryParts = buildList {
                            if (audit.redundantPromptCopyIds.isNotEmpty()) {
                                add("${audit.redundantPromptCopyIds.size} cópia(s) de pergunta repetida")
                            }
                            if (audit.answerOnlyConflictCount > 0) {
                                add("${audit.answerOnlyConflictCount} questão(ões) com resposta idêntica")
                            }
                        }
                        Text(
                            text = summaryParts.joinToString(" • ").ifEmpty { "Foram detectados itens repetidos." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMain,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { filterOnlyDuplicates = !filterOnlyDuplicates }
                                    .testTag("filter_duplicates_toggle"),
                                color = if (filterOnlyDuplicates) AmberWarn.copy(alpha = 0.20f) else BgElevated,
                                border = BorderStroke(1.dp, if (filterOnlyDuplicates) AmberWarn else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Text(
                                    text = if (filterOnlyDuplicates) "MOSTRAR TODAS" else "FILTRAR REPETIDAS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (filterOnlyDuplicates) AmberWarn else TextMain,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        if (audit.redundantPromptCopyIds.isNotEmpty()) {
                            if (adminUnlocked) {
                                TacticalButtonOutline(
                                    text = "LIMPAR REPETIDAS (${audit.redundantPromptCopyIds.size})",
                                    icon = Icons.Filled.DeleteSweep,
                                    iconTint = AmberWarn,
                                    borderColor = AmberWarn,
                                    onClick = { showCleanDuplicatesDialog = true },
                                    testTag = "clean_duplicates_button",
                                )
                            } else {
                                Text(
                                    text = "Desbloqueie o modo Admin para remover cópias duplicadas automaticamente.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                )
                            }
                        }
                    }
                }

                // 4 Category Cards (CAT-01..CAT-04)
                QuestionCategory.entries.forEach { category ->
                    val catList = questions.filter { it.category == category.name }
                    val count = catList.size
                    val catDuplicateCount = catList.count {
                        it.id in audit.duplicatePromptIds || it.id in audit.duplicateAnswerIds
                    }
                    val isSelected = selectedCategory == category
                    val shape = CutCornerShape(topEnd = 14.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(shape)
                            .background(BgCard, shape)
                            .border(
                                1.dp,
                                if (isSelected) RedPrimary else BorderSubtle,
                                shape,
                            )
                            .testTag("category_card_${category.name}")
                            .clickable { selectedCategory = category }
                            .drawBehind {
                                val cut = 14.dp.toPx()
                                val triangle = Path().apply {
                                    moveTo(size.width - cut, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width, cut)
                                    close()
                                }
                                drawPath(triangle, color = if (isSelected) RedPrimary else BorderSubtle)
                            }
                            .padding(18.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${category.code.take(3)} - ${category.code.takeLast(2)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RedPrimary,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (catDuplicateCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .background(AmberWarn.copy(alpha = 0.16f))
                                                .border(1.dp, AmberWarn)
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = "$catDuplicateCount REP.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarn,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(if (isSelected) TextMain else BgElevated)
                                            .border(1.dp, if (isSelected) TextMain else BorderSubtle)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "$count PERGUNTAS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) BgCard else TextMain,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextMain,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = category.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                    }
                }

                // Active Category Management Box
                val activeCount = questions.count { it.category == selectedCategory.name }
                TacticalCard(redTop = true) {
                    Text(
                        text = "${selectedCategory.code} • $activeCount PERGUNTAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedCategory.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextMain,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedCategory.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (adminUnlocked) {
                        TacticalButtonOutline(
                            text = "IMPORTAR TEXTO",
                            icon = Icons.Filled.ContentPaste,
                            testTag = "import_text_button",
                            onClick = { showImportDialog = true },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TacticalButtonRed(
                            text = "+ ADICIONAR PERGUNTA",
                            icon = Icons.Filled.Add,
                            testTag = "add_question_button",
                            onClick = {
                                editingQuestion = null
                                showQuestionDialog = true
                            },
                        )
                    } else {
                        TacticalButtonOutline(
                            text = "DESBLOQUEAR ADMIN PARA EDITAR",
                            icon = Icons.Filled.LockOpen,
                            testTag = "category_unlock_admin_button",
                            onClick = { showAdminUnlockDialog = true },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TacticalTextField(
                        label = "FILTRAR NESTA CATEGORIA",
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Buscar pergunta ou resposta...",
                        testTag = "question_search_input",
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                    if (categoryQuestions.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (filterOnlyDuplicates) {
                                    "Nenhuma pergunta ou resposta repetida nesta categoria."
                                } else {
                                    "Nenhuma pergunta encontrada nesta categoria."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                    } else {
                        categoryQuestions.forEachIndexed { idx, q ->
                            val isDupPrompt = q.id in audit.duplicatePromptIds
                            val isDupAnswer = q.id in audit.duplicateAnswerIds

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                            ) {
                                if (isDupPrompt || isDupAnswer) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(bottom = 6.dp),
                                    ) {
                                        if (isDupPrompt) {
                                            DuplicateBadge(text = "PERGUNTA REPETIDA")
                                        }
                                        if (isDupAnswer) {
                                            DuplicateBadge(text = "RESPOSTA REPETIDA")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${q.prompt}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextMain,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "R . ${q.answer}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }
                                    if (adminUnlocked) {
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingQuestion = q
                                                    showQuestionDialog = true
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Editar pergunta",
                                                    tint = TextMain,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteQuestion(q.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Excluir pergunta",
                                                    tint = RedPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < categoryQuestions.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showQuestionDialog) {
        QuestionEditorDialog(
            category = selectedCategory,
            initial = editingQuestion,
            allQuestions = questions,
            onDismiss = { showQuestionDialog = false },
            onConfirm = { prompt, answer ->
                onSaveQuestion(editingQuestion?.id, selectedCategory, prompt, answer)
                showQuestionDialog = false
            },
        )
    }

    if (showImportDialog) {
        ImportTextDialog(
            category = selectedCategory,
            allQuestions = questions,
            onDismiss = { showImportDialog = false },
            onConfirm = { raw ->
                onImportText(selectedCategory, raw)
                showImportDialog = false
            },
        )
    }

    if (showCleanDuplicatesDialog) {
        val countToRemove = audit.redundantPromptCopyIds.size
        AlertDialog(
            onDismissRequest = { showCleanDuplicatesDialog = false },
            containerColor = BgCard,
            title = {
                Text(
                    text = "LIMPAR PERGUNTAS REPETIDAS",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
            },
            text = {
                Text(
                    text = "Serão removidas $countToRemove cópia(s) repetida(s) do banco global, preservando automaticamente o registro mais antigo de cada pergunta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveDuplicateQuestions(audit.redundantPromptCopyIds)
                        showCleanDuplicatesDialog = false
                        filterOnlyDuplicates = false
                    },
                ) {
                    Text(
                        text = "REMOVER ($countToRemove)",
                        color = AmberWarn,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanDuplicatesDialog = false }) {
                    Text("CANCELAR", color = TextMuted)
                }
            },
        )
    }

    if (showAdminUnlockDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdminUnlockDialog = false },
            containerColor = BgCard,
            title = {
                Text(
                    text = "DESBLOQUEAR ADMIN",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Digite o PIN tático do administrador para liberar a edição.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    TacticalTextField(
                        label = "PIN TÁTICO",
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        placeholder = "Digite o PIN",
                        visualTransformation = PasswordVisualTransformation(),
                        testTag = "unlock_pin_dialog_input",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onUnlockAdmin(pinInput)) {
                            showAdminUnlockDialog = false
                        }
                    },
                ) {
                    Text("DESBLOQUEAR", color = RedPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminUnlockDialog = false }) {
                    Text("CANCELAR", color = TextMuted)
                }
            },
        )
    }
}

@Composable
private fun DuplicateBadge(text: String) {
    Box(
        modifier = Modifier
            .background(AmberWarn.copy(alpha = 0.14f))
            .border(1.dp, AmberWarn)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = AmberWarn,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun QuestionEditorDialog(
    category: QuestionCategory,
    initial: BankQuestion?,
    allQuestions: List<BankQuestion>,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var prompt by remember(initial?.id) { mutableStateOf(initial?.prompt.orEmpty()) }
    var answer by remember(initial?.id) { mutableStateOf(initial?.answer.orEmpty()) }

    val matchingPrompt = remember(prompt, allQuestions, initial?.id) {
        QuestionDuplicateDetector.findPromptMatch(prompt, allQuestions, initial?.id)
    }
    val matchingAnswer = remember(answer, allQuestions, initial?.id) {
        QuestionDuplicateDetector.findAnswerMatch(answer, allQuestions, initial?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = if (initial == null) "NOVA PERGUNTA • ${category.code}" else "EDITAR PERGUNTA",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TacticalTextField(
                    label = "PERGUNTA",
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = "Ex.: Qual a infração 1.12?",
                    singleLine = false,
                    minLines = 2,
                    testTag = "dialog_question_prompt",
                )
                if (matchingPrompt != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmberWarn.copy(alpha = 0.12f))
                            .border(1.dp, AmberWarn)
                            .padding(10.dp)
                            .testTag("duplicate_prompt_warning"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Pergunta repetida",
                            tint = AmberWarn,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Pergunta já cadastrada em ${QuestionCategory.fromRaw(matchingPrompt.category).title}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarn,
                        )
                    }
                }

                TacticalTextField(
                    label = "RESPOSTA ESPERADA",
                    value = answer,
                    onValueChange = { answer = it },
                    placeholder = "Ex.: Ataque a policial.",
                    singleLine = false,
                    minLines = 3,
                    testTag = "dialog_question_answer",
                )
                if (matchingAnswer != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmberWarn.copy(alpha = 0.12f))
                            .border(1.dp, AmberWarn)
                            .padding(10.dp)
                            .testTag("duplicate_answer_warning"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Resposta repetida",
                            tint = AmberWarn,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Resposta idêntica já existe em ${QuestionCategory.fromRaw(matchingAnswer.category).title} (\"${matchingAnswer.prompt.take(55)}\").",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarn,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (prompt.trim().length >= 3 && answer.trim().isNotEmpty()) {
                        onConfirm(prompt, answer)
                    }
                },
            ) {
                Text("SALVAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}

@Composable
private fun ImportTextDialog(
    category: QuestionCategory,
    allQuestions: List<BankQuestion>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var rawText by remember { mutableStateOf("") }
    val preview = remember(rawText, allQuestions) {
        QuestionDuplicateDetector.previewBulkImport(rawText, allQuestions)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = "IMPORTAR TEXTO • ${category.title}",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cole perguntas no formato 'Pergunta | Resposta' (uma por linha) ou blocos 'P: ...' / 'R: ...'. Repetidas serão ignoradas automaticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                TacticalTextField(
                    label = "CONTEÚDO",
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = "O que significa Código 04? | Alta intensidade.",
                    singleLine = false,
                    minLines = 6,
                    testTag = "dialog_import_raw_text",
                )
                if (rawText.isNotBlank() && preview.totalParsed > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgInput)
                            .border(1.dp, if (preview.duplicateCount > 0) AmberWarn else BorderSubtle)
                            .padding(10.dp)
                            .testTag("import_duplicate_preview"),
                    ) {
                        Text(
                            text = "Detectadas: ${preview.totalParsed} • Novas: ${preview.uniqueNewCount} • Repetidas (puladas): ${preview.duplicateCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (preview.duplicateCount > 0) AmberWarn else TextMain,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (rawText.isNotBlank()) onConfirm(rawText)
                },
            ) {
                Text("IMPORTAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}
