package com.nekomi66.veilcall.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nekomi66.veilcall.SimProviderOption
import com.nekomi66.veilcall.ui.components.AnimatedIcon
import com.nekomi66.veilcall.ui.components.ExpressiveSoftShape
import com.nekomi66.veilcall.ui.components.bouncyClick

private val ChineseCarrierPresets = listOf(
    "中国移动",
    "中国联通",
    "中国电信",
    "中国广电",
    "中国移动 5G",
    "中国电信 5G",
    "中国联通 5G"
)

private val InternationalCarrierPresets = listOf(
    "中国移动香港",
    "中华电信",
    "AT&T",
    "T-Mobile",
    "Verizon",
    "NTT DOCOMO",
    "SoftBank",
    "Vodafone"
)

@Composable
fun SimProviderPickerDialog(
    options: List<SimProviderOption>,
    onSelect: (SimProviderOption) -> Unit,
    onKeepCurrent: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "选择来电运营商名称",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (options.isEmpty()) {
                        "未检测到本机 SIM 卡信息，可直接从下方常用运营商预设中选择，或保持当前设置。"
                    } else {
                        "选择要在隐铃通话账户及系统来电界面显示的运营商名称。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (options.isNotEmpty()) {
                    CarrierGroupHeader("本机已识别 SIM 卡")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { option ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClick(onClick = { onSelect(option) }),
                                shape = ExpressiveSoftShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                tonalElevation = 1.dp,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AnimatedIcon(
                                        imageVector = Icons.Outlined.SimCard,
                                        contentDescription = null,
                                        size = 40.dp,
                                        shape = CircleShape,
                                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "SIM 卡槽 ${option.slotIndex + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CarrierGroupHeader("国内常用运营商")
                CarrierPresetGrid(
                    carriers = ChineseCarrierPresets,
                    highlighted = true,
                    onSelectCarrier = { name ->
                        onSelect(
                            SimProviderOption(
                                subscriptionId = -1,
                                displayName = name,
                                carrierName = name,
                                slotIndex = -1
                            )
                        )
                    }
                )

                CarrierGroupHeader("国际及港澳台运营商")
                CarrierPresetGrid(
                    carriers = InternationalCarrierPresets,
                    highlighted = false,
                    onSelectCarrier = { name ->
                        onSelect(
                            SimProviderOption(
                                subscriptionId = -1,
                                displayName = name,
                                carrierName = name,
                                slotIndex = -1
                            )
                        )
                    }
                )
            }
        },
        confirmButton = {
            if (options.size == 1) {
                TextButton(
                    onClick = { onSelect(options.first()) },
                    modifier = Modifier.bouncyClick()
                ) {
                    Text("使用本机 SIM")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepCurrent,
                modifier = Modifier.bouncyClick()
            ) {
                Text("保持当前设置")
            }
        }
    )
}

@Composable
private fun CarrierGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun CarrierPresetGrid(
    carriers: List<String>,
    highlighted: Boolean,
    onSelectCarrier: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        carriers.chunked(2).forEach { rowCarriers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowCarriers.forEach { carrier ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bouncyClick(onClick = { onSelectCarrier(carrier) }),
                        shape = RoundedCornerShape(16.dp),
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        tonalElevation = 1.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedIcon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = null,
                                size = 28.dp,
                                shape = CircleShape,
                                backgroundColor = if (highlighted) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                tint = if (highlighted) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = carrier,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowCarriers.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
