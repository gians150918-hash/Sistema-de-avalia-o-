package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Division
import com.example.data.model.PersonnelMember
import com.example.data.model.PersonnelRole
import com.example.data.model.PersonnelStatus
import com.example.ui.components.AdminActiveBanner
import com.example.ui.components.AdminUnlockDialog
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalDropdownField
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTopBar
import com.example.ui.components.buildPersonnelRosterText
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.sharePlainText
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GreenOk
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RosterScreen(
    divisions: List<Division>,
    personnel: List<PersonnelMember>,
    departmentName: String,
    adminUnlocked: Boolean,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onSavePersonnel: (
        personnelId: String?,
        fullName: String,
        rank: String,
        passportId: String,
        role: PersonnelRole,
        status: PersonnelStatus,
        division: String,
    ) -> Unit,
    onQuickUpdatePersonnel: (
        personnelId: String,
        rank: String,
        role: PersonnelRole,
        status: PersonnelStatus,
    ) -> Unit,
    onDeletePersonnel: (String) -> Unit,
    onSyncFromEvaluations: () -> Unit,
    onUpdateDepartmentName: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBackHome: () -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedDivisionFilter by remember { mutableStateOf<String?>(null) }
    var selectedRoleFilter by remember { mutableStateOf<PersonnelRole?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<PersonnelStatus?>(null) }
    var includeAwayInExport by remember { mutableStateOf(true) }
    var showPreview by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }
    var showFormDialog by remember { mutableStateOf(false) }
    var showDepartmentDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<PersonnelMember?>(null) }
    var quickEditingMember by remember { mutableStateOf<PersonnelMember?>(null) }
    var memberToDelete by remember { mutableStateOf<PersonnelMember?>(null) }

    val divisionOptions = remember(divisions, personnel) {
        (divisions.map { it.name } + personnel.map { it.division })
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf("OP RAIO", "OP ROTA") }
    }

    val divisionFilteredPersonnel = remember(personnel, selectedDivisionFilter) {
        personnel.filter { member ->
            selectedDivisionFilter == null ||
                member.division.equals(selectedDivisionFilter, ignoreCase = true)
        }
    }

    val filteredPersonnel = remember(
        divisionFilteredPersonnel,
        selectedRoleFilter,
        selectedStatusFilter,
        searchQuery,
    ) {
        divisionFilteredPersonnel
            .filter { member ->
                selectedRoleFilter == null || PersonnelRole.fromRaw(member.role) == selectedRoleFilter
            }
            .filter { member ->
                selectedStatusFilter == null || PersonnelStatus.fromRaw(member.status) == selectedStatusFilter
            }
            .filter { member ->
                searchQuery.isBlank() ||
                    member.fullName.contains(searchQuery, ignoreCase = true) ||
                    member.rank.contains(searchQuery, ignoreCase = true) ||
                    member.passportId.contains(searchQuery, ignoreCase = true) ||
                    member.division.contains(searchQuery, ignoreCase = true) ||
                    PersonnelRole.fromRaw(member.role).label.contains(searchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareBy<PersonnelMember>(
                    { PersonnelRole.fromRaw(it.role).hierarchyOrder },
                    { it.fullName.uppercase() },
                )
            )
    }

    val exportPreviewText = remember(
        selectedDivisionFilter,
        departmentName,
        includeAwayInExport,
        filteredPersonnel,
    ) {
        buildPersonnelRosterText(
            divisionFilter = selectedDivisionFilter,
            departmentName = departmentName,
            includeAwayMembers = includeAwayInExport,
            personnel = filteredPersonnel,
        )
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
                    sectorCode = "SETOR OP-05",
                    title = "LISTA DE EFETIVOS",
                    subtitle = "Quadro hierárquico por comando, auxiliares, efetivo, estagiários e status operacional.",
                )

                if (adminUnlocked) {
                    AdminActiveBanner(onLockAdmin = onLockAdmin)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TacticalButtonRed(
                            text = "+ EFETIVO",
                            icon = Icons.Filled.Add,
                            onClick = {
                                editingMember = null
                                showFormDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "roster_add_button",
                        )
                        TacticalButtonOutline(
                            text = "SINCRONIZAR",
                            icon = Icons.Filled.Sync,
                            onClick = onSyncFromEvaluations,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            testTag = "roster_sync_button",
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgCard)
                            .border(1.dp, BorderSubtle)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Modo consulta",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Modo consulta — desbloqueie o PIN Admin para adicionar, promover, editar ou excluir efetivos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                        TacticalButtonOutline(
                            text = "DESBLOQUEAR ADMIN",
                            icon = Icons.Filled.LockOpen,
                            onClick = { showAdminUnlockDialog = true },
                            testTag = "roster_unlock_admin_button",
                        )
                    }
                }

                TacticalTextField(
                    label = "PESQUISAR POR NOME, PATENTE, ID OU FUNÇÃO",
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Digite nome, patente, ID/QRA, função ou divisão",
                    testTag = "roster_search_input",
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FILTRAR POR DIVISÃO",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allSelected = selectedDivisionFilter == null
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedDivisionFilter = null }
                                .testTag("roster_filter_all"),
                            color = if (allSelected) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                            border = BorderStroke(1.dp, if (allSelected) RedPrimary else BorderSubtle),
                            shape = RoundedCornerShape(2.dp),
                        ) {
                            Text(
                                text = "TODAS (${personnel.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allSelected) TextMain else TextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }

                        divisionOptions.forEach { divName ->
                            val count = personnel.count { it.division.equals(divName, ignoreCase = true) }
                            val selected = selectedDivisionFilter.equals(divName, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedDivisionFilter = divName }
                                    .testTag("roster_filter_$divName"),
                                color = if (selected) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                                border = BorderStroke(1.dp, if (selected) RedPrimary else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Text(
                                    text = "$divName ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TextMain else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FILTRAR POR FUNÇÃO",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allRolesSelected = selectedRoleFilter == null
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedRoleFilter = null }
                                .testTag("roster_role_filter_all"),
                            color = if (allRolesSelected) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                            border = BorderStroke(1.dp, if (allRolesSelected) RedPrimary else BorderSubtle),
                            shape = RoundedCornerShape(2.dp),
                        ) {
                            Text(
                                text = "TODAS (${divisionFilteredPersonnel.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allRolesSelected) TextMain else TextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }

                        PersonnelRole.entries.forEach { roleOption ->
                            val count = divisionFilteredPersonnel.count {
                                PersonnelRole.fromRaw(it.role) == roleOption
                            }
                            val selected = selectedRoleFilter == roleOption
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedRoleFilter = roleOption }
                                    .testTag("roster_role_filter_${roleOption.name}"),
                                color = if (selected) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                                border = BorderStroke(1.dp, if (selected) RedPrimary else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Text(
                                    text = "${roleOption.label} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TextMain else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "STATUS OPERACIONAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allStatusSelected = selectedStatusFilter == null
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedStatusFilter = null }
                                .testTag("roster_status_filter_all"),
                            color = if (allStatusSelected) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                            border = BorderStroke(1.dp, if (allStatusSelected) RedPrimary else BorderSubtle),
                            shape = RoundedCornerShape(2.dp),
                        ) {
                            Text(
                                text = "TODOS (${divisionFilteredPersonnel.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allStatusSelected) TextMain else TextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }

                        PersonnelStatus.entries.forEach { st ->
                            val count = divisionFilteredPersonnel.count {
                                PersonnelStatus.fromRaw(it.status) == st
                            }
                            val selected = selectedStatusFilter == st
                            val accent = if (st == PersonnelStatus.ATIVO) GreenOk else AmberWarn
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedStatusFilter = st }
                                    .testTag("roster_status_filter_${st.name}"),
                                color = if (selected) accent.copy(alpha = 0.18f) else BgElevated,
                                border = BorderStroke(1.dp, if (selected) accent else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Text(
                                    text = "${st.label} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // Editable department footer + export away toggle bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgCard)
                        .border(1.dp, BorderSubtle)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RODAPÉ DA EXPORTAÇÃO",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            Text(
                                text = departmentName.ifBlank { "DEPARTAMENTO REDLAND" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextMain,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(
                            onClick = { showDepartmentDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("roster_edit_department_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar nome do departamento no rodapé",
                                tint = RedPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { includeAwayInExport = !includeAwayInExport }
                            .testTag("roster_toggle_export_away"),
                        color = if (includeAwayInExport) BgElevated else AmberWarn.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (includeAwayInExport) BorderSubtle else AmberWarn),
                        shape = RoundedCornerShape(2.dp),
                    ) {
                        Text(
                            text = if (includeAwayInExport) {
                                "NA CÓPIA/EXPORTAÇÃO: INCLUIR AFASTADOS (COM TAG [AFASTADO])"
                            } else {
                                "NA CÓPIA/EXPORTAÇÃO: OCULTANDO AFASTADOS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (includeAwayInExport) TextMuted else AmberWarn,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }

                if (filteredPersonnel.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TacticalButtonOutline(
                                text = "COPIAR LISTA",
                                icon = Icons.Filled.ContentCopy,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                testTag = "roster_copy_button",
                                onClick = {
                                    copyTextToClipboard(
                                        context,
                                        "Lista Atualizada TAFF Operacional",
                                        exportPreviewText,
                                    )
                                    onShowMessage("Lista atualizada copiada para a área de transferência.")
                                },
                            )
                            TacticalButtonOutline(
                                text = "COMPARTILHAR",
                                icon = Icons.Filled.Share,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                testTag = "roster_share_button",
                                onClick = {
                                    sharePlainText(
                                        context = context,
                                        subject = "LISTA ATUALIZADA — ${selectedDivisionFilter ?: "EFETIVO"}",
                                        text = exportPreviewText,
                                        chooserTitle = "Compartilhar lista atualizada",
                                    )
                                },
                            )
                        }

                        TacticalButtonOutline(
                            text = if (showPreview) "OCULTAR PRÉ-VISUALIZAÇÃO" else "PRÉ-VISUALIZAR LISTA ANTES DE COPIAR",
                            icon = if (showPreview) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            testTag = "roster_preview_toggle_button",
                            onClick = { showPreview = !showPreview },
                        )

                        AnimatedVisibility(visible = showPreview) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BgInput)
                                    .border(1.dp, RedPrimary.copy(alpha = 0.65f))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "PRÉ-VISUALIZAÇÃO DA MENSAGEM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RedPrimary,
                                )
                                Text(
                                    text = exportPreviewText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 18.sp,
                                    ),
                                    color = TextMain,
                                    modifier = Modifier.testTag("roster_preview_text"),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "EFETIVO REGISTRADO (${filteredPersonnel.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )

                if (filteredPersonnel.isEmpty()) {
                    TacticalCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = null,
                                tint = RedPrimary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = if (personnel.isEmpty()) {
                                    "Nenhum efetivo registrado ainda. Salve uma avaliação em OP-01 ou adicione como Administrador."
                                } else {
                                    "Nenhum efetivo encontrado para o filtro selecionado."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredPersonnel.forEach { member ->
                            val role = PersonnelRole.fromRaw(member.role)
                            val status = PersonnelStatus.fromRaw(member.status)
                            val (roleBadgeBg, roleBadgeBorder, roleBadgeText) = when (role) {
                                PersonnelRole.PRIMEIRO_COMANDO,
                                PersonnelRole.SEGUNDO_COMANDO,
                                PersonnelRole.TERCEIRO_COMANDO,
                                -> Triple(RedPrimary.copy(alpha = 0.16f), RedPrimary, RedPrimary)
                                PersonnelRole.PRIMEIRO_AUXILIAR,
                                PersonnelRole.SEGUNDO_AUXILIAR,
                                PersonnelRole.TERCEIRO_AUXILIAR,
                                -> Triple(AmberWarn.copy(alpha = 0.16f), AmberWarn, AmberWarn)
                                PersonnelRole.EFETIVO -> Triple(GreenOk.copy(alpha = 0.14f), GreenOk, GreenOk)
                                PersonnelRole.ESTAGIARIO -> Triple(BgElevated, BorderSubtle, TextMuted)
                            }
                            val statusColor = if (status == PersonnelStatus.ATIVO) GreenOk else AmberWarn

                            TacticalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = member.division,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = RedPrimary,
                                                modifier = Modifier.align(Alignment.CenterVertically),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .background(roleBadgeBg, RoundedCornerShape(2.dp))
                                                    .border(1.dp, roleBadgeBorder, RoundedCornerShape(2.dp))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = role.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = roleBadgeText,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(2.dp))
                                                    .border(1.dp, statusColor, RoundedCornerShape(2.dp))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = status.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statusColor,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                        Text(
                                            text = member.fullName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (status == PersonnelStatus.AFASTADO) TextMuted else TextMain,
                                        )
                                        val passportSuffix = member.passportId.trim()
                                            .takeIf { it.isNotEmpty() }
                                            ?.let { " • ID: $it" }
                                            .orEmpty()
                                        Text(
                                            text = "PATENTE: ${member.rank}$passportSuffix",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextMuted,
                                        )
                                    }

                                    if (adminUnlocked) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                            IconButton(
                                                onClick = { quickEditingMember = member },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("roster_quick_update_${member.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.MilitaryTech,
                                                    contentDescription = "Alteração rápida de patente, função ou status de ${member.fullName}",
                                                    tint = AmberWarn,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingMember = member
                                                    showFormDialog = true
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("roster_edit_${member.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Editar efetivo ${member.fullName}",
                                                    tint = TextMain,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { memberToDelete = member },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("roster_delete_${member.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Excluir efetivo ${member.fullName}",
                                                    tint = RedPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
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

    if (showAdminUnlockDialog) {
        AdminUnlockDialog(
            onDismiss = { showAdminUnlockDialog = false },
            onUnlockAdmin = onUnlockAdmin,
            subtitle = "Apenas o administrador com PIN pode adicionar, promover, editar ou excluir efetivos da lista.",
        )
    }

    if (showFormDialog) {
        PersonnelFormDialog(
            initial = editingMember,
            divisionOptions = divisionOptions,
            existingPersonnel = personnel,
            defaultDivision = selectedDivisionFilter,
            onDismiss = { showFormDialog = false },
            onConfirm = { fullName, rank, passportId, role, status, division, keepOpenForNext ->
                onSavePersonnel(editingMember?.id, fullName, rank, passportId, role, status, division)
                if (!keepOpenForNext) {
                    showFormDialog = false
                }
            },
        )
    }

    quickEditingMember?.let { member ->
        QuickPromoteRoleDialog(
            member = member,
            existingPersonnel = personnel,
            onDismiss = { quickEditingMember = null },
            onConfirm = { newRank, newRole, newStatus ->
                onQuickUpdatePersonnel(member.id, newRank, newRole, newStatus)
                quickEditingMember = null
            },
        )
    }

    if (showDepartmentDialog) {
        DepartmentFooterDialog(
            currentDepartment = departmentName,
            onDismiss = { showDepartmentDialog = false },
            onConfirm = { updated ->
                onUpdateDepartmentName(updated)
                showDepartmentDialog = false
            },
        )
    }

    memberToDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            containerColor = BgCard,
            title = {
                Text(
                    text = "EXCLUIR EFETIVO",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tem certeza que deseja remover \"[${PersonnelRole.fromRaw(member.role).label}] ${member.rank} — ${member.fullName}\" da lista de efetivos?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMain,
                    )
                    Text(
                        text = "Os registros históricos de provas em OP-03 não serão apagados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePersonnel(member.id)
                        memberToDelete = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("EXCLUIR", color = RedPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { memberToDelete = null },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("CANCELAR", color = TextMuted)
                }
            },
        )
    }
}

@Composable
private fun PersonnelFormDialog(
    initial: PersonnelMember?,
    divisionOptions: List<String>,
    existingPersonnel: List<PersonnelMember>,
    defaultDivision: String?,
    onDismiss: () -> Unit,
    onConfirm: (
        fullName: String,
        rank: String,
        passportId: String,
        role: PersonnelRole,
        status: PersonnelStatus,
        division: String,
        keepOpenForNext: Boolean,
    ) -> Unit,
) {
    var fullName by remember(initial?.id) { mutableStateOf(initial?.fullName.orEmpty()) }
    var rank by remember(initial?.id) { mutableStateOf(initial?.rank.orEmpty()) }
    var passportId by remember(initial?.id) { mutableStateOf(initial?.passportId.orEmpty()) }
    var division by remember(initial?.id, divisionOptions, defaultDivision) {
        mutableStateOf(
            initial?.division?.takeIf { it.isNotBlank() }
                ?: defaultDivision?.takeIf { it.isNotBlank() }
                ?: divisionOptions.first()
        )
    }
    var role by remember(initial?.id) {
        mutableStateOf(
            initial?.let { PersonnelRole.fromRaw(it.role) } ?: PersonnelRole.EFETIVO
        )
    }
    var status by remember(initial?.id) {
        mutableStateOf(
            initial?.let { PersonnelStatus.fromRaw(it.status) } ?: PersonnelStatus.ATIVO
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val occupyingMember = remember(existingPersonnel, division, role, fullName, initial?.id) {
        if (!role.isUniqueSeat) {
            null
        } else {
            val cleanName = fullName.trim()
            existingPersonnel.firstOrNull { member ->
                member.id != initial?.id &&
                    member.division.equals(division, ignoreCase = true) &&
                    PersonnelRole.fromRaw(member.role) == role &&
                    !member.fullName.equals(cleanName, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = if (initial == null) "ADICIONAR EFETIVO" else "EDITAR EFETIVO",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TacticalTextField(
                    label = "NOME COMPLETO",
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    placeholder = "Ex.: HICHAN FALCON",
                    testTag = "personnel_dialog_name",
                )
                TacticalTextField(
                    label = "PATENTE OU GRADUAÇÃO",
                    value = rank,
                    onValueChange = { rank = it; errorMsg = null },
                    placeholder = "Ex.: CORONEL, 1º SGT, SD",
                    testTag = "personnel_dialog_rank",
                )
                TacticalTextField(
                    label = "ID / PASSAPORTE OU QRA (OPCIONAL)",
                    value = passportId,
                    onValueChange = { passportId = it },
                    placeholder = "Ex.: ID 123 ou QRA 01",
                    testTag = "personnel_dialog_passport",
                )
                TacticalDropdownField(
                    label = "DIVISÃO OPERACIONAL",
                    selectedValue = division,
                    options = divisionOptions,
                    onOptionSelected = { division = it },
                    testTag = "personnel_dialog_division",
                )
                TacticalDropdownField(
                    label = "FUNÇÃO NA DIVISÃO",
                    selectedValue = role.label,
                    options = PersonnelRole.entries.map { it.label },
                    onOptionSelected = { label -> role = PersonnelRole.fromRaw(label) },
                    testTag = "personnel_dialog_role",
                )
                PersonnelStatusSelector(
                    selectedStatus = status,
                    onStatusSelected = { status = it },
                    testTagPrefix = "personnel_dialog_status",
                )
                if (occupyingMember != null) {
                    UniqueSeatWarningBanner(
                        occupyingMember = occupyingMember,
                        roleLabel = role.label,
                        division = division,
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = RedPrimary,
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initial == null) {
                    TextButton(
                        onClick = {
                            when {
                                fullName.trim().length < 2 -> errorMsg = "Informe o nome completo (mín. 2 letras)."
                                rank.trim().isEmpty() -> errorMsg = "Informe a patente ou graduação."
                                division.trim().isEmpty() -> errorMsg = "Selecione a divisão operacional."
                                else -> {
                                    onConfirm(fullName, rank, passportId, role, status, division, true)
                                    fullName = ""
                                    rank = ""
                                    passportId = ""
                                    role = PersonnelRole.EFETIVO
                                    status = PersonnelStatus.ATIVO
                                    errorMsg = null
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("personnel_dialog_save_next"),
                    ) {
                        Text("SALVAR E PRÓXIMO", color = TextMain, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = {
                        when {
                            fullName.trim().length < 2 -> errorMsg = "Informe o nome completo (mín. 2 letras)."
                            rank.trim().isEmpty() -> errorMsg = "Informe a patente ou graduação."
                            division.trim().isEmpty() -> errorMsg = "Selecione a divisão operacional."
                            else -> onConfirm(fullName, rank, passportId, role, status, division, false)
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("personnel_dialog_save"),
                ) {
                    Text("SALVAR", color = RedPrimary, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}

@Composable
private fun QuickPromoteRoleDialog(
    member: PersonnelMember,
    existingPersonnel: List<PersonnelMember>,
    onDismiss: () -> Unit,
    onConfirm: (rank: String, role: PersonnelRole, status: PersonnelStatus) -> Unit,
) {
    var rank by remember(member.id) { mutableStateOf(member.rank) }
    var role by remember(member.id) { mutableStateOf(PersonnelRole.fromRaw(member.role)) }
    var status by remember(member.id) { mutableStateOf(PersonnelStatus.fromRaw(member.status)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val occupyingMember = remember(existingPersonnel, member.id, member.division, role) {
        if (!role.isUniqueSeat) {
            null
        } else {
            existingPersonnel.firstOrNull { other ->
                other.id != member.id &&
                    other.division.equals(member.division, ignoreCase = true) &&
                    PersonnelRole.fromRaw(other.role) == role
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "PROMOVER / ALTERAR CARGO",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
                Text(
                    text = "${member.fullName} • ${member.division}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RedPrimary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TacticalTextField(
                    label = "PATENTE OU GRADUAÇÃO",
                    value = rank,
                    onValueChange = { rank = it; errorMsg = null },
                    placeholder = "Ex.: CAPITÃO, CORONEL",
                    testTag = "quick_update_rank",
                )
                TacticalDropdownField(
                    label = "FUNÇÃO NA DIVISÃO",
                    selectedValue = role.label,
                    options = PersonnelRole.entries.map { it.label },
                    onOptionSelected = { label -> role = PersonnelRole.fromRaw(label) },
                    testTag = "quick_update_role",
                )
                PersonnelStatusSelector(
                    selectedStatus = status,
                    onStatusSelected = { status = it },
                    testTagPrefix = "quick_update_status",
                )
                if (occupyingMember != null) {
                    UniqueSeatWarningBanner(
                        occupyingMember = occupyingMember,
                        roleLabel = role.label,
                        division = member.division,
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = RedPrimary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (rank.trim().isEmpty()) {
                        errorMsg = "Informe a patente ou graduação."
                    } else {
                        onConfirm(rank, role, status)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_update_confirm"),
            ) {
                Text("APLICAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}

@Composable
private fun PersonnelStatusSelector(
    selectedStatus: PersonnelStatus,
    onStatusSelected: (PersonnelStatus) -> Unit,
    testTagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "STATUS NA DIVISÃO",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PersonnelStatus.entries.forEach { option ->
                val selected = selectedStatus == option
                val accent = if (option == PersonnelStatus.ATIVO) GreenOk else AmberWarn
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onStatusSelected(option) }
                        .testTag("${testTagPrefix}_${option.name}"),
                    color = if (selected) accent.copy(alpha = 0.18f) else BgElevated,
                    border = BorderStroke(1.dp, if (selected) accent else BorderSubtle),
                    shape = RoundedCornerShape(2.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) accent else TextMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UniqueSeatWarningBanner(
    occupyingMember: PersonnelMember,
    roleLabel: String,
    division: String,
) {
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
            text = "Atenção: ${occupyingMember.fullName} (${occupyingMember.rank}) já ocupa $roleLabel em $division.",
            style = MaterialTheme.typography.bodySmall,
            color = AmberWarn,
        )
    }
}

@Composable
private fun DepartmentFooterDialog(
    currentDepartment: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var deptInput by remember(currentDepartment) {
        mutableStateOf(currentDepartment.ifBlank { "DEPARTAMENTO REDLAND" })
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = "EDITAR DEPARTAMENTO",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Esse nome aparece no rodapé da lista ao copiar ou compartilhar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                TacticalTextField(
                    label = "NOME DO DEPARTAMENTO",
                    value = deptInput,
                    onValueChange = { deptInput = it; errorMsg = null },
                    placeholder = "Ex.: DEPARTAMENTO REDLAND",
                    testTag = "roster_department_input",
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = RedPrimary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = deptInput.trim()
                    if (trimmed.length < 2 || trimmed.length > 60) {
                        errorMsg = "Informe entre 2 e 60 caracteres."
                    } else {
                        onConfirm(trimmed)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("roster_department_save"),
            ) {
                Text("SALVAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}
