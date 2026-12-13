package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgInput
import com.example.ui.theme.BgMain
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.RedDarkBorder
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun TacticalScaffoldContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
            .drawBehind {
                val step = 28.dp.toPx()
                val lineColor = Color(0x09FFFFFF)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HazardStripeBar(modifier = Modifier.statusBarsPadding())
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
fun HazardStripeBar(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFF0A0A0C))
        ) {
            val stripeWidth = 10.dp.toPx()
            val h = size.height
            var x = -h
            var toggle = true
            while (x < size.width + h) {
                if (toggle) {
                    val path = Path().apply {
                        moveTo(x, h)
                        lineTo(x + stripeWidth, h)
                        lineTo(x + stripeWidth + h, 0f)
                        lineTo(x + h, 0f)
                        close()
                    }
                    drawPath(path, color = RedPrimary)
                }
                x += stripeWidth
                toggle = !toggle
            }
        }
        HorizontalDivider(thickness = 1.dp, color = RedDarkBorder)
    }
}

@Composable
fun TacticalTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String = "INÍCIO",
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("topbar_back_button")
                    .clickable(onClick = onBackClick),
                color = BgCard,
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(2.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = RedPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = backLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextMain,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_taff_emblem_1797118533937),
                    contentDescription = "Emblema TAFF Operacional",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(
                    text = "TAFF OPERACIONAL",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextMain,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
    }
}

@Composable
fun TacticalHeroBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RedPrimary.copy(alpha = 0.09f),
                        BgCard.copy(alpha = 0.55f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.06f))
            .drawBehind {
                val len = 14.dp.toPx()
                val stroke = 2.5.dp.toPx()
                // Top-left
                drawLine(RedPrimary, Offset(0f, 0f), Offset(len, 0f), stroke)
                drawLine(RedPrimary, Offset(0f, 0f), Offset(0f, len), stroke)
                // Top-right
                drawLine(RedPrimary, Offset(size.width - len, 0f), Offset(size.width, 0f), stroke)
                drawLine(RedPrimary, Offset(size.width, 0f), Offset(size.width, len), stroke)
                // Bottom-left
                drawLine(RedPrimary, Offset(0f, size.height - len), Offset(0f, size.height), stroke)
                drawLine(RedPrimary, Offset(0f, size.height), Offset(len, size.height), stroke)
                // Bottom-right
                drawLine(RedPrimary, Offset(size.width - len, size.height), Offset(size.width, size.height), stroke)
                drawLine(RedPrimary, Offset(size.width, size.height - len), Offset(size.width, size.height), stroke)
            }
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun TacticalMenuCard(
    code: String,
    title: String,
    description: String,
    icon: ImageVector,
    featured: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CutCornerShape(topEnd = 14.dp)
    val borderColor = if (featured) RedPrimary.copy(alpha = 0.7f) else BorderSubtle
    val backgroundBrush = if (featured) {
        Brush.horizontalGradient(
            colors = listOf(RedPrimary.copy(alpha = 0.22f), BgCard)
        )
    } else {
        Brush.horizontalGradient(colors = listOf(BgCard, BgCard))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(backgroundBrush, shape)
            .border(1.dp, borderColor, shape)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .drawBehind {
                // Small red corner triangle highlight on top-right cut
                val cut = 14.dp.toPx()
                val triangle = Path().apply {
                    moveTo(size.width - cut, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, cut)
                    close()
                }
                drawPath(triangle, color = if (featured) RedPrimary else BorderSubtle)
            }
            .padding(18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(if (featured) RedPrimary else BgElevated)
                    .border(1.dp, if (featured) RedPrimary else BorderSubtle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (featured) TextMain else RedPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.labelMedium,
                    color = RedPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextMain,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextMuted,
            )
        }
    }
}

@Composable
fun TacticalSectionHeader(
    sectorCode: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = sectorCode,
            style = MaterialTheme.typography.labelMedium,
            color = RedPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = TextMain,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
        )
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
    }
}

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    redTop: Boolean = false,
    highlightBorder: Boolean = false,
    content: @Composable () -> Unit,
) {
    val borderColor = if (highlightBorder) RedPrimary else BorderSubtle
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (highlightBorder) RedPrimary.copy(alpha = 0.06f) else BgCard)
            .border(1.dp, borderColor)
            .drawBehind {
                if (redTop) {
                    drawLine(
                        color = RedPrimary,
                        start = Offset(0f, 1.dp.toPx()),
                        end = Offset(size.width, 1.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                    )
                }
            }
            .padding(18.dp),
    ) {
        content()
    }
}

@Composable
fun TacticalButtonRed(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "btn_red",
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CutCornerShape(topEnd = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RedPrimary,
            contentColor = TextMain,
            disabledContainerColor = RedPrimary.copy(alpha = 0.4f),
            disabledContentColor = TextMain.copy(alpha = 0.6f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .testTag(testTag),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun TacticalButtonOutline(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = RedPrimary,
    borderColor: Color = BorderSubtle,
    containerColor: Color = BgElevated,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    testTag: String = "btn_outline",
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = contentPadding,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = TextMain,
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .testTag(testTag),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = TextMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TacticalTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isPassword: Boolean = false,
    testTag: String = "tactical_input",
) {
    val isSecretField = isPassword || visualTransformation is PasswordVisualTransformation
    var passwordVisible by remember { mutableStateOf(false) }
    val effectiveTransformation = when {
        !isSecretField -> visualTransformation
        passwordVisible -> VisualTransformation.None
        else -> PasswordVisualTransformation()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMain,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            },
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = effectiveTransformation,
            keyboardOptions = if (isSecretField) {
                KeyboardOptions(keyboardType = KeyboardType.Password)
            } else {
                KeyboardOptions.Default
            },
            trailingIcon = if (isSecretField) {
                {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTag}_toggle_visibility"),
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar PIN" else "Mostrar PIN",
                            tint = if (passwordVisible) RedPrimary else TextMuted,
                        )
                    }
                }
            } else {
                null
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextMain),
            shape = RoundedCornerShape(2.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = BgInput,
                unfocusedContainerColor = BgInput,
                focusedBorderColor = RedPrimary,
                unfocusedBorderColor = BorderSubtle,
                cursorColor = RedPrimary,
                focusedTextColor = TextMain,
                unfocusedTextColor = TextMain,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

@Composable
fun TacticalDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    placeholder: String = "Selecione...",
    modifier: Modifier = Modifier,
    testTag: String = "tactical_dropdown",
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMain,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .background(BgInput, RoundedCornerShape(2.dp))
                    .border(1.dp, if (expanded) RedPrimary else BorderSubtle, RoundedCornerShape(2.dp))
                    .testTag(testTag)
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedValue.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank()) TextMuted else TextMain,
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Selecionar",
                    tint = TextMuted,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(BgCard),
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (option == selectedValue) RedPrimary else TextMain,
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun AdminActiveBanner(
    onLockAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TacticalCard(
        modifier = modifier,
        highlightBorder = true,
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Administrador Ativo",
                tint = RedPrimary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Column {
                Text(
                    text = "MODO ADMINISTRADOR ATIVO",
                    style = MaterialTheme.typography.labelMedium,
                    color = RedPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Acesso liberado para criar divisões e gerenciar configurações do aplicativo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.height(12.dp))
                TacticalButtonOutline(
                    text = "BLOQUEAR ADMIN",
                    onClick = onLockAdmin,
                    icon = Icons.Filled.Lock,
                    containerColor = BgMain,
                    testTag = "lock_admin_button",
                )
            }
        }
    }
}
