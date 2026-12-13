package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.InstructorProfile
import com.example.ui.components.TacticalHeroBox
import com.example.ui.components.TacticalMenuCard
import com.example.ui.components.TacticalScaffoldContainer
import com.example.ui.theme.BgCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GreenOk
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun HomeScreen(
    activeInstructor: InstructorProfile?,
    questionCount: Int,
    evaluationCount: Int,
    personnelCount: Int,
    onNavigateToEvaluation: () -> Unit,
    onNavigateToQuestions: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToRoster: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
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
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TacticalHeroBox {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_taff_emblem_1797118533937),
                                contentDescription = "Brasão TAFF Operacional",
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Column {
                                Text(
                                    text = "COMANDO INTERNO • UNIDADE OPERACIONAL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RedPrimary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "TAFF\nOPERACIONAL",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = TextMain,
                                )
                            }
                        }

                        Text(
                            text = "SISTEMA INTERNO DE RECRUTAMENTO E AVALIAÇÃO OPERACIONAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )

                        if (activeInstructor != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BgCard.copy(alpha = 0.85f))
                                    .border(1.dp, BorderSubtle)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${activeInstructor.fullName} • ${activeInstructor.qra}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMain,
                                )
                                Text(
                                    text = activeInstructor.division,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RedPrimary,
                                )
                            }
                        }
                    }
                }

                TacticalMenuCard(
                    code = "OP-01",
                    title = "INICIAR AVALIAÇÃO",
                    description = "Aplicar prova operacional a um candidato",
                    icon = Icons.Filled.Assignment,
                    featured = true,
                    testTag = "menu_op01_evaluation",
                    onClick = onNavigateToEvaluation,
                )

                TacticalMenuCard(
                    code = "OP-02",
                    title = "BANCO DE QUESTÕES",
                    description = "Estruturar e organizar perguntas da prova ($questionCount ativas)",
                    icon = Icons.Filled.MenuBook,
                    testTag = "menu_op02_questions",
                    onClick = onNavigateToQuestions,
                )

                TacticalMenuCard(
                    code = "OP-03",
                    title = "HISTÓRICO DE CANDIDATOS",
                    description = "Consultar avaliações e resultados registrados ($evaluationCount)",
                    icon = Icons.Filled.Groups,
                    testTag = "menu_op03_history",
                    onClick = onNavigateToHistory,
                )

                TacticalMenuCard(
                    code = "OP-04",
                    title = "CONFIGURAÇÕES",
                    description = "Definir parâmetros do sistema e da unidade",
                    icon = Icons.Filled.Settings,
                    testTag = "menu_op04_settings",
                    onClick = onNavigateToSettings,
                )

                TacticalMenuCard(
                    code = "OP-05",
                    title = "LISTA DE EFETIVOS",
                    description = "Consultar efetivos por nome, patente e divisão ($personnelCount)",
                    icon = Icons.Filled.Badge,
                    testTag = "menu_op05_roster",
                    onClick = onNavigateToRoster,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "USO RESTRITO •\nAVALIADORES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "STATUS //",
                            style = MaterialTheme.typography.labelSmall,
                            color = RedPrimary,
                        )
                        Text(
                            text = "OPERACIONAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenOk,
                        )
                    }
                }
            }
        }
    }
}
