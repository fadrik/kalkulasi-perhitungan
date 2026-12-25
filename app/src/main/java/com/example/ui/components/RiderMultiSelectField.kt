package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CreditCalculator
import com.example.model.InsuranceRider
import com.example.model.MAX_INSURANCE_RIDERS
import com.example.model.Wilayah
import com.example.ui.i18n.appStrings
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiderMultiSelectField(
    selectedRiders: Set<InsuranceRider>,
    wilayah: Wilayah,
    onToggleRider: (InsuranceRider) -> Unit,
    onClearRiders: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "ins_dropdown_riders"
) {
    val s = appStrings()
    var showSheet by remember { mutableStateOf(false) }
    val count = selectedRiders.size
    val displayText = if (selectedRiders.isEmpty()) {
        s.riderNoneSelected
    } else {
        val names = selectedRiders.joinToString(", ") { s.riderShortLabel(it) }
        "$names ($count/$MAX_INSURANCE_RIDERS)"
    }
    val helperText = if (count >= MAX_INSURANCE_RIDERS) {
        s.riderMaxReachedHelper(MAX_INSURANCE_RIDERS)
    } else {
        s.riderRegionHelper(MAX_INSURANCE_RIDERS, wilayah.shortLabel)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = {
                Text(
                    text = s.riderFieldLabel(MAX_INSURANCE_RIDERS),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            supportingText = {
                Text(
                    text = helperText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        // Transparent click overlay so the read-only field reliably opens the sheet on first tap
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = 20.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = { showSheet = true }
                )
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val atLimit = selectedRiders.size >= MAX_INSURANCE_RIDERS

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.riderSheetTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.riderSheetSubtitle(s.wilayahLabel(wilayah)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = if (atLimit) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${selectedRiders.size}/$MAX_INSURANCE_RIDERS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (atLimit) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    InsuranceRider.entries.forEach { rider ->
                        val checked = rider in selectedRiders
                        val enabled = checked || !atLimit
                        val rateDetail = if (rider.isRateBased) {
                            val arPct = formatRiderRate(rider.rateAllRisk(wilayah) * 100.0)
                            val tloPct = formatRiderRate(rider.rateTlo(wilayah) * 100.0)
                            "AR $arPct  •  TLO $tloPct"
                        } else {
                            "${CreditCalculator.formatRupiah(rider.fixedAnnualNominal)}/${s.yearShort}"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .alpha(if (enabled) 1f else 0.45f)
                                .clickable(enabled = enabled) { onToggleRider(rider) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("rider_option_${rider.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = if (enabled) { _ -> onToggleRider(rider) } else null,
                                enabled = enabled,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = s.riderLabel(rider),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = rider.code,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = rateDetail,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onClearRiders,
                        enabled = selectedRiders.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rider_clear_button")
                    ) {
                        Text(
                            text = s.riderClearBtn,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { showSheet = false },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rider_done_button")
                    ) {
                        Text(
                            text = s.apply,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

fun formatRiderRate(percentValue: Double): String {
    val formatted = when {
        kotlin.math.abs(percentValue * 1000.0 - kotlin.math.round(percentValue * 1000.0)) < 1e-6 &&
            kotlin.math.abs(percentValue * 100.0 - kotlin.math.round(percentValue * 100.0)) > 1e-6 ->
            String.format(java.util.Locale.US, "%.3f%%", percentValue)
        else -> String.format(java.util.Locale.US, "%.2f%%", percentValue)
    }
    return formatted.replace('.', ',')
}
