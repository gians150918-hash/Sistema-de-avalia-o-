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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.DefaultOperationalSeeds
import com.example.data.model.Division
import com.example.data.model.InstructorProfile
import com.example.data.model.TimerMode
import com.example.ui.components.AdminActiveBanner
import com.example.ui.components.DeleteDivisionConfirmDialog
import com.example.ui.components.NewDivisionDialog
import com.example.ui.components.TacticalButtonOutline
import com.example.ui.components.TacticalButtonRed
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalDropdownField
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TacticalTextField
import com.example.ui.components.TacticalTopBar
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userEmail: String,
    divisions: List<Division>,
    instructors: List<InstructorProfile>,
    settings: AppSettings,
    activeInstructor: InstructorProfile?,
    adminUnlocked: Boolean,
    onCreateDivision: (String) -> Unit,
    onDeleteDivision: (String) -> Unit,
    onSaveInstructor: (
        instructorId: String?,
        fullName: String,
        qra: String,
        rank: String,
        division: String,
        role: String,
        pinCode: String,
    ) -> Unit,
    onLoginInstructor: (InstructorProfile, String) -> Boolean,
    onLogoutInstructor: () -> Unit,
    onDeleteInstructor: (String) -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onUpdateTimerSettings: (TimerMode, Int) -> Unit,
    onNavigateToHistory: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onBackHome: () -> Unit,
) {
    val divisionOptions = remember(divisions) {
        divisions.map { it.name }.ifEmpty { listOf("OP RAIO", "OP ROTA") }
    }

    var selectedTimerMode by remember(settings.timerMode) {
        mutableStateOf(TimerMode.fromRaw(settings.timerMode))
    }
    var timerDurationMinutes by remember(settings.timerDurationMinutes) {
        mutableIntStateOf(
            settings.timerDurationMinutes.toInt().coerceIn(
                AppSettings.MIN_TIMER_MINUTES,
                AppSettings.MAX_TIMER_MINUTES,
            )
        )
    }

    var createMode by remember { mutableStateOf(true) }
    var editingProfile by remember { mutableStateOf<InstructorProfile?>(null) }

    var fullName by remember(editingProfile?.id) { mutableStateOf(editingProfile?.fullName.orEmpty()) }
    var qra by remember(editingProfile?.id) { mutableStateOf(editingProfile?.qra.orEmpty()) }
    var rank by remember(editingProfile?.id) { mutableStateOf(editingProfile?.rank.orEmpty()) }
    var selectedDiv by remember(editingProfile?.id, divisionOptions) {
        mutableStateOf(editingProfile?.division ?: divisionOptions.first())
    }
    var role by remember(editingProfile?.id) { mutableStateOf(editingProfile?.role.orEmpty()) }
    var pinCode by remember(editingProfile?.id) { mutableStateOf(editingProfile?.pinCode.orEmpty()) }
    var confirmPin by remember(editingProfile?.id) { mutableStateOf(editingProfile?.pinCode.orEmpty()) }
    var profileError by remember { mutableStateOf<String?>(null) }

    var selectedLoginInstructor by remember(instructors) { mutableStateOf(instructors.firstOrNull()) }
    var loginPinInput by remember { mutableStateOf("") }

    var adminPinInput by remember { mutableStateOf("") }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showNewDivisionDialog by remember { mutableStateOf(false) }
    var divisionToDelete by remember { mutableStateOf<Division?>(null) }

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
                    sectorCode = "SETOR OP-04",
                    title = "CONFIGURAÇÕES",
                    subtitle = "Parâmetros gerais da unidade e da aplicação de provas.",
                )

                // System Parameters Card
                TacticalCard(redTop = true) {
                    SystemInfoRow(label = "SISTEMA", value = "TAFF OPERACIONAL")
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemInfoRow(label = "FINALIDADE", value = "Recrutamento e Avaliação Operacional")
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemInfoRow(label = "IDIOMA", value = "Português (Brasil)")
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemInfoRow(
                        label = "ACESSO",
                        value = "Instrutores autenticados • 1 Administrador (PIN mestre)",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemInfoRow(
                        label = "CONTA GOOGLE CONECTADA",
                        value = userEmail.ifBlank { "Sessão autenticada" },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TacticalButtonOutline(
                        text = "ENCERRAR CONTA GOOGLE",
                        icon = Icons.AutoMirrored.Filled.Logout,
                        onClick = onGoogleSignOut,
                        testTag = "google_sign_out_button",
                    )
                }

                // CONFIGURAÇÃO DO CRONÔMETRO
                TacticalCard(redTop = true) {
                    Text(
                        text = "PADRÃO DE APLICAÇÃO DA PROVA",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "CONFIGURAÇÃO DO CRONÔMETRO",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextMain,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Escolha o modo padrão (regressivo ou progressivo) e o tempo inicial para avaliações regressivas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val isRegressivo = selectedTimerMode == TimerMode.REGRESSIVO
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedTimerMode = TimerMode.REGRESSIVO }
                                .testTag("settings_timer_mode_REGRESSIVO"),
                            color = if (isRegressivo) RedPrimary else BgElevated,
                            border = BorderStroke(1.dp, if (isRegressivo) RedPrimary else BorderSubtle),
                            shape = RoundedCornerShape(2.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.HourglassBottom,
                                    contentDescription = "Modo regressivo",
                                    tint = TextMain,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "REGRESSIVO",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextMain,
                                )
                                Text(
                                    text = "Conta até 00:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRegressivo) TextMain.copy(alpha = 0.85f) else TextMuted,
                                )
                            }
                        }

                        val isProgressivo = selectedTimerMode == TimerMode.PROGRESSIVO
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedTimerMode = TimerMode.PROGRESSIVO }
                                .testTag("settings_timer_mode_PROGRESSIVO"),
                            color = if (isProgressivo) RedPrimary else BgElevated,
                            border = BorderStroke(1.dp, if (isProgressivo) RedPrimary else BorderSubtle),
                            shape = RoundedCornerShape(2.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AvTimer,
                                    contentDescription = "Modo progressivo",
                                    tint = TextMain,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "PROGRESSIVO",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextMain,
                                )
                                Text(
                                    text = "Inicia em 00:00",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isProgressivo) TextMain.copy(alpha = 0.85f) else TextMuted,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgInput)
                            .border(1.dp, BorderSubtle)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = if (selectedTimerMode == TimerMode.REGRESSIVO) {
                                "DURAÇÃO DA PROVA (MODO REGRESSIVO)"
                            } else {
                                "TEMPO DE REFERÊNCIA PARA MODO REGRESSIVO"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RedPrimary,
                        )
                        if (selectedTimerMode == TimerMode.PROGRESSIVO) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No modo progressivo o cronômetro parte de 00:00 sem limite fixo. Este valor é usado ao alternar para regressivo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$timerDurationMinutes minutos",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextMain,
                                )
                                Text(
                                    text = "Faixa permitida: 1 a 60 min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (timerDurationMinutes > AppSettings.MIN_TIMER_MINUTES) {
                                            timerDurationMinutes--
                                        }
                                    },
                                    enabled = timerDurationMinutes > AppSettings.MIN_TIMER_MINUTES,
                                    shape = RoundedCornerShape(2.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (timerDurationMinutes > AppSettings.MIN_TIMER_MINUTES) RedPrimary else BorderSubtle,
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = BgElevated,
                                        contentColor = TextMain,
                                        disabledContentColor = TextMuted,
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("settings_timer_duration_minus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Diminuir duração em minutos",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(48.dp)
                                        .background(BgCard)
                                        .border(1.dp, BorderSubtle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${timerDurationMinutes}m",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextMain,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (timerDurationMinutes < AppSettings.MAX_TIMER_MINUTES) {
                                            timerDurationMinutes++
                                        }
                                    },
                                    enabled = timerDurationMinutes < AppSettings.MAX_TIMER_MINUTES,
                                    shape = RoundedCornerShape(2.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (timerDurationMinutes < AppSettings.MAX_TIMER_MINUTES) RedPrimary else BorderSubtle,
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = BgElevated,
                                        contentColor = TextMain,
                                        disabledContentColor = TextMuted,
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("settings_timer_duration_plus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Aumentar duração em minutos",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(5, 10, 15, 20, 30).forEach { preset ->
                                val isSelectedPreset = timerDurationMinutes == preset
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { timerDurationMinutes = preset }
                                        .testTag("settings_timer_preset_$preset"),
                                    color = if (isSelectedPreset) RedPrimary.copy(alpha = 0.16f) else BgElevated,
                                    border = BorderStroke(1.dp, if (isSelectedPreset) RedPrimary else BorderSubtle),
                                    shape = RoundedCornerShape(2.dp),
                                ) {
                                    Text(
                                        text = "$preset MIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelectedPreset) TextMain else TextMuted,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TacticalButtonRed(
                        text = "SALVAR CONFIGURAÇÃO DO CRONÔMETRO",
                        icon = Icons.Filled.Save,
                        onClick = { onUpdateTimerSettings(selectedTimerMode, timerDurationMinutes) },
                        testTag = "save_timer_settings_button",
                    )
                }

                // PERFIL DO INSTRUTOR
                TacticalCard(redTop = true) {
                    Text(
                        text = "PERFIL INDIVIDUAL • ACESSO PROTEGIDO POR SENHA",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PERFIL DO INSTRUTOR",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextMain,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Crie seu perfil com divisão, função e senha própria. Apenas você ou o administrador podem editar ou excluir seu perfil.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeInstructor != null && editingProfile == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BgInput)
                                .border(1.dp, RedPrimary.copy(alpha = 0.65f))
                                .padding(16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Instrutor ativo",
                                    tint = RedPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = activeInstructor.fullName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextMain,
                                    )
                                    Text(
                                        text = "QRA ${activeInstructor.qra} • ${activeInstructor.role}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextMuted,
                                    )
                                    Text(
                                        text = "DIVISÃO: ${activeInstructor.division}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RedPrimary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        TacticalButtonOutline(
                            text = "EDITAR PERFIL",
                            icon = Icons.Filled.Edit,
                            onClick = {
                                editingProfile = activeInstructor
                                createMode = true
                            },
                            testTag = "edit_active_instructor_button",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TacticalButtonOutline(
                                text = "EXCLUIR PERFIL",
                                icon = Icons.Filled.Delete,
                                onClick = { onDeleteInstructor(activeInstructor.id) },
                                modifier = Modifier.weight(1f),
                                testTag = "delete_active_instructor_button",
                            )
                            TacticalButtonOutline(
                                text = "SAIR",
                                icon = Icons.AutoMirrored.Filled.Logout,
                                iconTint = TextMain,
                                onClick = onLogoutInstructor,
                                modifier = Modifier.weight(1f),
                                testTag = "logout_instructor_button",
                            )
                        }
                    } else {
                        // Tabs: CRIAR PERFIL | ACESSAR PERFIL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { createMode = true },
                                color = if (createMode) RedPrimary else BgElevated,
                                border = BorderStroke(1.dp, if (createMode) RedPrimary else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonAdd,
                                        contentDescription = null,
                                        tint = TextMain,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editingProfile != null) "EDITAR PERFIL" else "CRIAR PERFIL",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextMain,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        editingProfile = null
                                        createMode = false
                                    },
                                color = if (!createMode) RedPrimary else BgElevated,
                                border = BorderStroke(1.dp, if (!createMode) RedPrimary else BorderSubtle),
                                shape = RoundedCornerShape(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = TextMain,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ACESSAR PERFIL",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextMain,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (createMode) {
                            TacticalTextField(
                                label = "NOME COMPLETO",
                                value = fullName,
                                onValueChange = { fullName = it; profileError = null },
                                placeholder = "Ex.: Marcos Andrade",
                                testTag = "inst_full_name",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "QRA",
                                value = qra,
                                onValueChange = { qra = it; profileError = null },
                                placeholder = "Ex.: ÁGUIA 01",
                                testTag = "inst_qra",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "PATENTE OU GRADUAÇÃO",
                                value = rank,
                                onValueChange = { rank = it; profileError = null },
                                placeholder = "Ex.: 1º Sargento",
                                testTag = "inst_rank",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalDropdownField(
                                label = "DIVISÃO OPERACIONAL",
                                selectedValue = selectedDiv,
                                options = divisionOptions,
                                onOptionSelected = { selectedDiv = it },
                                testTag = "inst_division_dropdown",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "FUNÇÃO NA DIVISÃO",
                                value = role,
                                onValueChange = { role = it; profileError = null },
                                placeholder = "Ex.: Comando, Subcomando, Auxiliar",
                                testTag = "inst_role",
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DefaultOperationalSeeds.roleChips.forEach { chip ->
                                    val selected = role.equals(chip, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { role = chip },
                                        color = if (selected) RedPrimary.copy(alpha = 0.16f) else BgInput,
                                        border = BorderStroke(1.dp, if (selected) RedPrimary else BorderSubtle),
                                        shape = RoundedCornerShape(2.dp),
                                    ) {
                                        Text(
                                            text = chip,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) TextMain else TextMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "SENHA DO PERFIL",
                                value = pinCode,
                                onValueChange = { pinCode = it; profileError = null },
                                placeholder = "Mínimo 4 caracteres",
                                visualTransformation = PasswordVisualTransformation(),
                                testTag = "inst_pin",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "CONFIRMAR SENHA",
                                value = confirmPin,
                                onValueChange = { confirmPin = it; profileError = null },
                                placeholder = "Repita sua senha",
                                visualTransformation = PasswordVisualTransformation(),
                                testTag = "inst_confirm_pin",
                            )

                            if (profileError != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = profileError!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RedPrimary,
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            TacticalButtonRed(
                                text = if (editingProfile != null) "SALVAR ALTERAÇÕES DO PERFIL" else "CRIAR MEU PERFIL DE INSTRUTOR",
                                testTag = "save_instructor_button",
                                onClick = {
                                    when {
                                        fullName.trim().length < 2 -> profileError = "Informe o nome completo."
                                        qra.trim().isEmpty() -> profileError = "Informe o QRA."
                                        rank.trim().isEmpty() -> profileError = "Informe a patente."
                                        role.trim().isEmpty() -> profileError = "Informe a função na divisão."
                                        pinCode.trim().length < 4 -> profileError = "A senha deve ter no mínimo 4 caracteres."
                                        pinCode != confirmPin -> profileError = "As senhas não conferem."
                                        else -> {
                                            onSaveInstructor(
                                                editingProfile?.id,
                                                fullName,
                                                qra,
                                                rank,
                                                selectedDiv,
                                                role,
                                                pinCode,
                                            )
                                            editingProfile = null
                                        }
                                    }
                                },
                            )
                        } else {
                            if (instructors.isEmpty()) {
                                Text(
                                    text = "Nenhum instrutor cadastrado ainda. Crie um perfil ao lado.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            } else {
                                TacticalDropdownField(
                                    label = "SELECIONE O INSTRUTOR",
                                    selectedValue = selectedLoginInstructor?.let { "${it.fullName} (${it.qra})" } ?: "",
                                    options = instructors.map { "${it.fullName} (${it.qra})" },
                                    onOptionSelected = { label ->
                                        selectedLoginInstructor = instructors.firstOrNull { "${it.fullName} (${it.qra})" == label }
                                    },
                                    testTag = "login_instructor_dropdown",
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                TacticalTextField(
                                    label = "SENHA DO PERFIL",
                                    value = loginPinInput,
                                    onValueChange = { loginPinInput = it },
                                    placeholder = "Digite a senha do perfil",
                                    visualTransformation = PasswordVisualTransformation(),
                                    testTag = "login_instructor_pin",
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                TacticalButtonRed(
                                    text = "ACESSAR PERFIL",
                                    icon = Icons.Filled.Key,
                                    testTag = "login_instructor_submit",
                                    onClick = {
                                        selectedLoginInstructor?.let { inst ->
                                            if (onLoginInstructor(inst, loginPinInput)) {
                                                loginPinInput = ""
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // CONTROLE CENTRAL — ADMINISTRADOR DO APLICATIVO
                TacticalCard(redTop = true) {
                    Text(
                        text = "CONTROLE CENTRAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = RedPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ADMINISTRADOR DO APLICATIVO",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextMain,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Apenas o administrador único controla a criação de divisões e pode editar ou excluir qualquer perfil de instrutor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (!adminUnlocked) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BgInput)
                                .border(1.dp, BorderSubtle)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "ADMINISTRADOR ÚNICO • SENHA MESTRE / PIN TÁTICO",
                                style = MaterialTheme.typography.labelMedium,
                                color = RedPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Apenas o administrador do aplicativo pode acessar esta função. Digite a senha mestre para desbloquear.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalTextField(
                                label = "SENHA MESTRE / PIN TÁTICO",
                                value = adminPinInput,
                                onValueChange = { adminPinInput = it },
                                placeholder = "Digite a senha mestre / PIN tático",
                                visualTransformation = PasswordVisualTransformation(),
                                testTag = "admin_pin_input",
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            TacticalButtonRed(
                                text = "DESBLOQUEAR ADMIN",
                                icon = Icons.Filled.LockOpen,
                                testTag = "unlock_admin_button",
                                onClick = {
                                    if (onUnlockAdmin(adminPinInput)) {
                                        adminPinInput = ""
                                    }
                                },
                            )
                        }
                    } else {
                        AdminActiveBanner(onLockAdmin = onLockAdmin)

                        Spacer(modifier = Modifier.height(12.dp))
                        TacticalButtonOutline(
                            text = "ALTERAR PIN MESTRE",
                            icon = Icons.Filled.Key,
                            onClick = { showChangePinDialog = true },
                            testTag = "change_admin_pin_button",
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = RedPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "DIVISÕES CADASTRADAS (${divisions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextMain,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        TacticalButtonRed(
                            text = "+ NOVA DIVISÃO",
                            icon = Icons.Filled.Add,
                            onClick = { showNewDivisionDialog = true },
                            testTag = "settings_new_division_button",
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (divisions.isEmpty()) {
                            Text(
                                text = "Nenhuma divisão cadastrada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                divisions.forEach { div ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(BgInput)
                                            .border(1.dp, BorderSubtle)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = div.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextMain,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { divisionToDelete = div },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("settings_delete_division_${div.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Excluir divisão ${div.name}",
                                                tint = RedPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TacticalButtonOutline(
                            text = "VER DIVISÕES NO HISTÓRICO",
                            onClick = onNavigateToHistory,
                            testTag = "admin_view_divisions_button",
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "INSTRUTORES REGISTRADOS (${instructors.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextMain,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (instructors.isEmpty()) {
                            Text(
                                text = "Nenhum instrutor registrado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                instructors.forEach { inst ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(BgInput)
                                            .border(1.dp, BorderSubtle)
                                            .padding(14.dp),
                                    ) {
                                        Text(
                                            text = inst.fullName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextMain,
                                        )
                                        Text(
                                            text = "QRA ${inst.qra} • ${inst.role}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextMuted,
                                        )
                                        Text(
                                            text = "DIVISÃO: ${inst.division}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RedPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            TacticalButtonOutline(
                                                text = "EDITAR",
                                                icon = Icons.Filled.Edit,
                                                onClick = {
                                                    editingProfile = inst
                                                    createMode = true
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                            TacticalButtonOutline(
                                                text = "EXCLUIR",
                                                icon = Icons.Filled.Delete,
                                                onClick = { onDeleteInstructor(inst.id) },
                                                modifier = Modifier.weight(1f),
                                            )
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

    if (showChangePinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = BgCard,
            title = {
                Text(
                    text = "ALTERAR PIN MESTRE",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
            },
            text = {
                TacticalTextField(
                    label = "NOVO PIN TÁTICO (MÍN. 4 DÍGITOS)",
                    value = newPin,
                    onValueChange = { newPin = it },
                    placeholder = "Digite o novo PIN",
                    visualTransformation = PasswordVisualTransformation(),
                    testTag = "new_admin_pin_input",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPin.trim().length >= 4) {
                            onUpdateAdminPin(newPin)
                            showChangePinDialog = false
                        }
                    },
                ) {
                    Text("SALVAR", color = RedPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) {
                    Text("CANCELAR", color = TextMuted)
                }
            },
        )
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

    divisionToDelete?.let { div ->
        DeleteDivisionConfirmDialog(
            divisionName = div.name,
            onDismiss = { divisionToDelete = null },
            onConfirm = {
                onDeleteDivision(div.id)
                divisionToDelete = null
            },
        )
    }
}

@Composable
private fun SystemInfoRow(
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgInput)
            .border(1.dp, BorderSubtle)
            .padding(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextMain,
        )
    }
}
