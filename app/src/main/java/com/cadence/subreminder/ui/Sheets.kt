package com.cadence.subreminder.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.subreminder.data.BillingCycle
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.CurrencyUnit
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.RenewType
import com.cadence.subreminder.data.ServicePresets
import com.cadence.subreminder.data.SubscriptionEntity
import com.cadence.subreminder.ui.theme.LocalCadencePalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailSheet(
    sub: EnrichedSubscription,
    onDismiss: () -> Unit,
    onToggleManualRenew: () -> Unit,
    onAdvanceCycle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalCadencePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ServiceBadge(
                presetKey = sub.entity.presetKey,
                colorHex = sub.entity.colorHex,
                size = 56.dp,
                cornerRadius = 17.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = sub.entity.name,
                color = palette.inkPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            FormattedPriceText(
                amount = sub.entity.price,
                currency = sub.currency,
                unitSuffix = sub.cycle.shortUnit,
                fontSize = 28.sp
            )
            if (sub.currency != CurrencyUnit.CNY) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "约合人民币 ${CadenceFormat.formatRmb(sub.priceCny, sub.cycle.shortUnit)}（参考汇率 ${sub.currency.rateToCny}）",
                    color = palette.inkSecondary,
                    style = TextStyle(fontSize = 11.5.sp, fontFeatureSettings = "tnum")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            UrgencyPill(
                text = "${sub.remainText} · ${CadenceFormat.formatMonthDayWeekday(sub.effectiveDueDate)}",
                urgency = sub.urgency,
                showDot = true
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 2x2 Metadata Grid
            Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    DetailKvCard("扣费周期", sub.cycle.label, Modifier.weight(1f))
                    DetailKvCard(
                        "续费方式",
                        if (sub.isManual) {
                            if (sub.isManualRenewed) "手动续费 · 已续费" else "手动续费"
                        } else "自动续费",
                        Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    DetailKvCard("折算月均 (RMB)", CadenceFormat.formatRmb(sub.monthlyNormCny, "/月"), Modifier.weight(1f))
                    DetailKvCard("提醒策略", "提前 ${sub.entity.remindDays} 天推送", Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action
            if (sub.isManual) {
                SheetActionButton(
                    text = if (sub.isManualRenewed) "✓ 已续费（点击可恢复待续费）" else "续费（标记本期为已续费）",
                    bg = if (sub.isManualRenewed) palette.calmBg else palette.accent,
                    fg = if (sub.isManualRenewed) palette.calm else Color.White,
                    border = if (sub.isManualRenewed) BorderStroke(1.dp, palette.calmRing) else null,
                    onClick = onToggleManualRenew
                )
            } else {
                SheetActionButton(
                    text = "顺延至下个周期",
                    bg = palette.accent,
                    fg = Color.White,
                    onClick = onAdvanceCycle
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            SheetActionButton(
                text = "编辑订阅信息",
                bg = palette.card,
                fg = palette.inkPrimary,
                border = BorderStroke(1.dp, palette.hairline),
                onClick = onEdit
            )
            Spacer(modifier = Modifier.height(8.dp))
            SheetActionButton(
                text = "取消并移除此订阅",
                bg = palette.urgentBg,
                fg = palette.urgent,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun DetailKvCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalCadencePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = palette.inkTertiary, fontSize = 11.sp)
            Text(
                text = value,
                color = palette.inkPrimary,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun SheetActionButton(
    text: String,
    bg: Color,
    fg: Color,
    border: BorderStroke? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = border
    ) {
        Box(
            modifier = Modifier.padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = fg, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionEditorSheet(
    editing: SubscriptionEntity?,
    onDismiss: () -> Unit,
    onSave: (SubscriptionEntity) -> Unit
) {
    val palette = LocalCadencePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPresetKey by remember(editing) { mutableStateOf(editing?.presetKey ?: "ai") }
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var priceText by remember(editing) {
        mutableStateOf(editing?.let { CadenceFormat.formatPriceNumber(it.price) } ?: "")
    }
    var currency by remember(editing) {
        mutableStateOf(CurrencyUnit.fromCode(editing?.currencyCode))
    }
    var cycle by remember(editing) {
        mutableStateOf(BillingCycle.fromKey(editing?.cycleKey))
    }
    var dueDate by remember(editing) {
        mutableStateOf(
            editing?.dueDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now().plusDays(5)
        )
    }
    var category by remember(editing) { mutableStateOf(editing?.category ?: "效率与AI") }
    var remindDays by remember(editing) { mutableIntStateOf(editing?.remindDays ?: 3) }
    var renewType by remember(editing) {
        mutableStateOf(RenewType.fromKey(editing?.renewTypeKey))
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showCurrencyMenu by remember { mutableStateOf(false) }
    var showCycleMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showRemindMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            // Sheet Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("取消", color = palette.inkSecondary, fontSize = 14.5.sp)
                }
                Text(
                    text = if (editing == null) "新增订阅" else "编辑订阅",
                    color = palette.inkPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = {
                        val parsedPrice = priceText.trim().toDoubleOrNull()
                        if (name.trim().isEmpty() || parsedPrice == null || parsedPrice < 0.0) {
                            errorMsg = "请填写完整的订阅名称与有效价格"
                            return@TextButton
                        }
                        val preset = ServicePresets.byKey(selectedPresetKey)
                        val resetManual = renewType == RenewType.AUTO ||
                            (editing != null && editing.dueDateIso != dueDate.toString())
                        val entity = SubscriptionEntity(
                            id = editing?.id ?: 0L,
                            name = name.trim(),
                            price = parsedPrice,
                            currencyCode = currency.code,
                            cycleKey = cycle.key,
                            dueDateIso = dueDate.toString(),
                            category = category,
                            presetKey = preset.key,
                            colorHex = preset.colorHex,
                            remindDays = remindDays,
                            renewTypeKey = renewType.key,
                            manualRenewed = if (resetManual) false else (editing?.manualRenewed ?: false)
                        )
                        onSave(entity)
                    }
                ) {
                    Text("保存", color = palette.accent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Preset Service Picker (2 rows x 4 cols)
            Text(
                text = "选择常见服务或自定义图标",
                color = palette.inkSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ServicePresets.ALL.chunked(4).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = selectedPresetKey == preset.key
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable {
                                        selectedPresetKey = preset.key
                                        if (editing == null) {
                                            if (name.isBlank() || ServicePresets.ALL.any { it.defaultName == name }) {
                                                name = preset.defaultName
                                            }
                                            if (priceText.isBlank() || ServicePresets.ALL.any { CadenceFormat.formatPriceNumber(it.defaultPrice) == priceText }) {
                                                priceText = CadenceFormat.formatPriceNumber(preset.defaultPrice)
                                            }
                                            currency = preset.defaultCurrency
                                            cycle = preset.defaultCycle
                                            category = preset.defaultCategory
                                        }
                                    },
                                shape = RoundedCornerShape(13.dp),
                                color = if (selected) palette.accentSoft else palette.card,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.hairline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ServiceBadge(preset.key, preset.colorHex, size = 28.dp, cornerRadius = 8.dp)
                                    Text(
                                        text = preset.shortLabel,
                                        color = if (selected) palette.accent else palette.inkSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Grouped Warm Paper Form Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Name
                    FormRowContainer(label = "订阅名称") {
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it; errorMsg = null },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.inkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) {
                                    if (name.isEmpty()) {
                                        Text("如：Apple One 家庭版", color = palette.inkTertiary, fontSize = 14.sp)
                                    }
                                    inner()
                                }
                            }
                        )
                    }

                    HorizontalDivider(color = palette.hairline)

                    // Row 2: Price + Inline Currency Pill Selector (Guaranteed zero clipping!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "价格",
                            color = palette.inkSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(8.dp))

                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showCurrencyMenu = true },
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accentSoft,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = currency.displayPill,
                                        color = palette.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "选择货币单位",
                                        tint = palette.accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showCurrencyMenu,
                                onDismissRequest = { showCurrencyMenu = false }
                            ) {
                                CurrencyUnit.entries.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text("${item.displayPill} · ${item.cnName}") },
                                        onClick = {
                                            currency = item
                                            showCurrencyMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        BasicTextField(
                            value = priceText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() || it == '.' }) {
                                    priceText = input
                                    errorMsg = null
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                color = palette.inkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) {
                                    if (priceText.isEmpty()) {
                                        Text("68", color = palette.inkTertiary, fontSize = 14.5.sp)
                                    }
                                    inner()
                                }
                            }
                        )
                    }

                    HorizontalDivider(color = palette.hairline)

                    // Row 3: Billing Cycle
                    Box {
                        FormRowSelectable(
                            label = "续费周期",
                            value = cycle.fullLabel,
                            onClick = { showCycleMenu = true }
                        )
                        DropdownMenu(expanded = showCycleMenu, onDismissRequest = { showCycleMenu = false }) {
                            BillingCycle.entries.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.fullLabel) },
                                    onClick = { cycle = c; showCycleMenu = false }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    // Row 4: Due Date
                    FormRowSelectable(
                        label = "下次到期日",
                        value = "${dueDate.year}/${dueDate.monthValue.toString().padStart(2, '0')}/${dueDate.dayOfMonth.toString().padStart(2, '0')}",
                        onClick = { showDatePicker = true }
                    )

                    HorizontalDivider(color = palette.hairline)

                    // Row 5: Category
                    Box {
                        FormRowSelectable(
                            label = "分类",
                            value = category,
                            onClick = { showCategoryMenu = true }
                        )
                        DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                            ServicePresets.CATEGORIES.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = { category = cat; showCategoryMenu = false }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    // Row 6: Reminder Lead Time
                    Box {
                        FormRowSelectable(
                            label = "提醒时机",
                            value = "提前 $remindDays 天提醒",
                            onClick = { showRemindMenu = true }
                        )
                        DropdownMenu(expanded = showRemindMenu, onDismissRequest = { showRemindMenu = false }) {
                            listOf(1, 3, 7).forEach { days ->
                                DropdownMenuItem(
                                    text = { Text("提前 $days 天提醒") },
                                    onClick = { remindDays = days; showRemindMenu = false }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    // Row 7: Renew Type (Default AUTO | MANUAL) directly beneath Reminder!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "续费方式",
                            color = palette.inkSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.canvas)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RenewType.entries.forEach { type ->
                                val active = renewType == type
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.5.dp))
                                        .clickable { renewType = type },
                                    shape = RoundedCornerShape(7.5.dp),
                                    color = if (active) palette.elevated else Color.Transparent,
                                    shadowElevation = if (active) 1.dp else 0.dp
                                ) {
                                    Text(
                                        text = type.label,
                                        color = if (active) palette.inkPrimary else palette.inkSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMsg!!,
                    color = palette.urgent,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }

    if (showDatePicker) {
        val initMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FormRowContainer(
    label: String,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val palette = LocalCadencePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, color = palette.inkSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        content()
    }
}

@Composable
private fun FormRowSelectable(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val palette = LocalCadencePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.inkSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                color = palette.inkPrimary,
                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.inkTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
