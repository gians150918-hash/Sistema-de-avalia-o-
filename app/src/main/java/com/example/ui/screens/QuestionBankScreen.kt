package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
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
import com.example.ui.components.AdminActiveBanner
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTopBar
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun QuestionBankScreen(
    questions: List<BankQuestion>,
    adminUnlocked: Boolean,
    currentAdminPin: String,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onSaveQuestion: (questionId: String?, category: QuestionCategory, prompt: String, answer: String) -> Unit,
    onImportText: (category: QuestionCategory, rawText: String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onBackHome: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(QuestionCategory.REGRAS_RP) }
    var searchQuery by remember { mutableStateOf("") }

    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<BankQuestion?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }

    val categoryQuestions = remember(questions, selectedCategory, searchQuery) {
        questions.filter { it.category == selectedCategory.name }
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
                    subtitle = "Administração de perguntas e respostas.",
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
                                    text = "Você pode consultar livremente ou autenticar como administrador para adicionar, importar ou editar perguntas.",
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

                // 4 Category Cards (CAT-01..CAT-04)
                QuestionCategory.entries.forEach { category ->
                    val count = questions.count { it.category == category.name }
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
                                text = "Nenhuma pergunta encontrada nesta categoria.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                    } else {
                        categoryQuestions.forEachIndexed { idx, q ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                            ) {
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
            onDismiss = { showImportDialog = false },
            onConfirm = { raw ->
                onImportText(selectedCategory, raw)
                showImportDialog = false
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
private fun QuestionEditorDialog(
    category: QuestionCategory,
    initial: BankQuestion?,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var prompt by remember(initial?.id) { mutableStateOf(initial?.prompt.orEmpty()) }
    var answer by remember(initial?.id) { mutableStateOf(initial?.answer.orEmpty()) }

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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TacticalTextField(
                    label = "PERGUNTA",
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = "Ex.: Qual a infração 1.12?",
                    singleLine = false,
                    minLines = 2,
                    testTag = "dialog_question_prompt",
                )
                TacticalTextField(
                    label = "RESPOSTA ESPERADA",
                    value = answer,
                    onValueChange = { answer = it },
                    placeholder = "Ex.: Ataque a policial.",
                    singleLine = false,
                    minLines = 3,
                    testTag = "dialog_question_answer",
                )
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
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var rawText by remember { mutableStateOf("") }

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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cole perguntas no formato 'Pergunta | Resposta' (uma por linha) ou blocos 'P: ...' / 'R: ...'.",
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
