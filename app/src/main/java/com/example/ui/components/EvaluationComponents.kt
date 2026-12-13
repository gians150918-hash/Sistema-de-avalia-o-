package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TimerMode
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GreenOk
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import java.util.Locale

@Composable
fun TacticalTimerHeaderBar(
    timerMode: TimerMode,
    displaySeconds: Int,
    timerRunning: Boolean,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCountdown = timerMode == TimerMode.REGRESSIVO
    val isTimeUp = isCountdown && displaySeconds <= 0
    val isUrgent = isCountdown && displaySeconds <= 60

    val pulseTransition = rememberInfiniteTransition(label = "sticky_timer_pulse")
    val urgentAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "sticky_urgent_alpha",
    )

    val statusText = when {
        isTimeUp -> "TEMPO ESGOTADO"
        timerRunning -> "EM ANDAMENTO"
        else -> "PAUSADO"
    }
    val statusColor = when {
        isTimeUp -> RedPrimary
        timerRunning -> GreenOk
        else -> AmberWarn
    }

    val safeSeconds = displaySeconds.coerceAtLeast(0)
    val mins = safeSeconds / 60
    val secs = safeSeconds % 60

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(BgCard)
            .border(1.dp, if (isUrgent) RedPrimary else BorderSubtle)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("sticky_timer_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = "Cronômetro da prova",
                tint = if (isUrgent) RedPrimary else TextMuted,
                modifier = Modifier.size(22.dp),
            )
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = timerMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = RedPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "• $statusText",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isUrgent) RedPrimary else TextMain,
                    modifier = if (isUrgent && timerRunning) Modifier.alpha(urgentAlpha) else Modifier,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(
                onClick = onToggleMode,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_mode_toggle_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = if (isCountdown) {
                        "Alternar para modo progressivo"
                    } else {
                        "Alternar para modo regressivo"
                    },
                    tint = TextMain,
                )
            }
            IconButton(
                onClick = onToggleRunning,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_toggle_button"),
            ) {
                Icon(
                    imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (timerRunning) "Pausar cronômetro" else "Iniciar cronômetro",
                    tint = RedPrimary,
                )
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timer_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Reiniciar cronômetro",
                    tint = TextMuted,
                )
            }
        }
    }
}

@Composable
fun QuestionQuantityControl(
    questionsPerCategory: Int,
    categoryCount: Int = 4,
    minPerCategory: Int = 1,
    maxPerCategory: Int = 10,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalQuestions = questionsPerCategory * categoryCount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BgInput)
            .border(1.dp, BorderSubtle)
            .padding(12.dp),
    ) {
        Text(
            text = "QUANTIDADE DE PERGUNTAS (COMANDA AS $categoryCount CATEGORIAS)",
            style = MaterialTheme.typography.labelSmall,
            color = RedPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$questionsPerCategory por categoria",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )
                Text(
                    text = "Total na prova: $totalQuestions questões",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDecrement,
                    enabled = questionsPerCategory > minPerCategory,
                    shape = RoundedCornerShape(2.dp),
                    border = BorderStroke(
                        1.dp,
                        if (questionsPerCategory > minPerCategory) RedPrimary else BorderSubtle,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BgElevated,
                        contentColor = TextMain,
                        disabledContentColor = TextMuted,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qty_per_category_minus"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Diminuir perguntas por categoria",
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(48.dp)
                        .background(BgCard)
                        .border(1.dp, BorderSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$questionsPerCategory",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextMain,
                    )
                }

                OutlinedButton(
                    onClick = onIncrement,
                    enabled = questionsPerCategory < maxPerCategory,
                    shape = RoundedCornerShape(2.dp),
                    border = BorderStroke(
                        1.dp,
                        if (questionsPerCategory < maxPerCategory) RedPrimary else BorderSubtle,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BgElevated,
                        contentColor = TextMain,
                        disabledContentColor = TextMuted,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qty_per_category_plus"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Aumentar perguntas por categoria",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
