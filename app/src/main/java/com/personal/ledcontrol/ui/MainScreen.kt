package com.personal.ledcontrol.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.ledcontrol.ble.*
import kotlinx.coroutines.delay

private val PRESET_COLORS = listOf(
    "Тёплый" to 0xFFFFB570.toInt(),
    "Закат" to 0xFFFF7B54.toInt(),
    "Неон" to 0xFFB388FF.toInt(),
    "Лёд" to 0xFF7DD3FC.toInt(),
    "Мята" to 0xFF6EE7B7.toInt(),
    "Вишня" to 0xFFFF6B8B.toInt()
)

private val BG_EFFECTS = listOf(
    "none" to "Выкл",
    "embers" to "Угольки",
    "snow" to "Снег",
    "rain" to "Дождь",
    "constellation" to "Созвездия"
)

@Composable
fun MainScreen(
    ble: BleManager,
    prefs: LedPrefs,
    btEnabled: Boolean,
    onRequestBtEnable: () -> Unit,
    onStateChanged: () -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var isOn by remember { mutableStateOf(prefs.isOn) }
    var brightness by remember { mutableStateOf(prefs.brightness) }
    var colorHex by remember { mutableStateOf(prefs.colorHex) }
    var selectedName by remember { mutableStateOf(prefs.selectedName) }
    var mode by remember { mutableStateOf("static") }
    var autoConnect by remember { mutableStateOf(prefs.autoConnect) }
    var colorOrder by remember { mutableStateOf(prefs.colorOrder) }
    var isAsync by remember { mutableStateOf(prefs.isAsync) }
    var useDynamic by remember { mutableStateOf(prefs.useDynamicColor) }
    var bgEffect by remember { mutableStateOf(prefs.bgEffect) }
    var activeProtoId by remember { mutableStateOf(prefs.protocolId) }

    LaunchedEffect(ble) {
        ble.onProtocolDetected = { detected ->
            activeProtoId = detected.id
            isAsync = detected.supportsAsyncEffects
        }
    }
    var showAllBle by remember { mutableStateOf(true) }
    var paletteSubTab by remember { mutableStateOf(0) } // 0=Цвет, 1=Режимы
    var speed by remember { mutableStateOf(65) }

    // Subtle in-app pill message
    var notice by remember { mutableStateOf<String?>(null) }
    var noticeKey by remember { mutableStateOf(0) }

    fun showNotice(msg: String) {
        notice = msg
        noticeKey++
    }

    LaunchedEffect(noticeKey) {
        if (notice != null) {
            delay(2800)
            notice = null
        }
    }

    fun requireStripAndRun(action: () -> Unit) {
        if (prefs.selectedAddress == null) {
            showNotice("Сначала подключи ленту во вкладке «Ленты»")
            return
        }
        if (!btEnabled) {
            showNotice("Включи Bluetooth для управления")
            onRequestBtEnable()
            return
        }
        action()
    }

    val connected by ble.connected.collectAsState()
    val scanning by ble.scanning.collectAsState()
    val scanStatus by ble.scanStatus.collectAsState()
    val devices by ble.devices.collectAsState()

    val cs = MaterialTheme.colorScheme
    val titles = listOf("Панель", "Палитра", "Ленты", "Настройки")
    val gradientAlpha by animateFloatAsState(
        targetValue = if (isOn) 0.30f else 0f,
        animationSpec = tween(420),
        label = "statusGrad"
    )
    val lineAlpha by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = tween(320),
        label = "statusLine"
    )

    Box(modifier = Modifier.fillMaxSize().background(cs.background)) {
        // Minimalist optional ambient background effect
        AmbientBackgroundEffect(
            effect = bgEffect,
            accentColor = cs.primary,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(titles[tab], fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = cs.onBackground)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surface.copy(alpha = 0.9f))
                            .border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(7.dp).clip(CircleShape)
                                .background(if (connected || (btEnabled && prefs.selectedAddress != null)) Color(0xFF4ADE80) else cs.onSurfaceVariant)
                        )
                        Text(
                            if (!btEnabled) "BT выкл" else if (prefs.selectedAddress == null) "Не выбрана" else "Готова",
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                if (!btEnabled) {
                    TextButton(onClick = onRequestBtEnable) {
                        Text("Включить BT", fontSize = 12.sp)
                    }
                }
            }

            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    (fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 28 })
                        .togetherWith(fadeOut(tween(60)))
                },
                label = "tabTransition",
                modifier = Modifier.weight(1f)
            ) { currentTab ->
                when (currentTab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // STATUS CARD: crisp bottom color line + upward dissolving gradient (no circle dot!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(cs.surface.copy(alpha = 0.94f))
                                .border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                        ) {
                            // Vertical dissolving gradient from bottom edge upward
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(colorHex).copy(alpha = gradientAlpha * 0.12f),
                                                Color(colorHex).copy(alpha = gradientAlpha * 0.34f),
                                                Color(colorHex).copy(alpha = gradientAlpha * 0.65f),
                                                Color(colorHex).copy(alpha = gradientAlpha)
                                            )
                                        )
                                    )
                            )

                            // Soft translucent rotating shape behind button
                            SoftBackdropShape(
                                isOn = isOn,
                                color = if (isOn) Color(colorHex) else cs.primary,
                                modifier = Modifier
                                    .size(210.dp)
                                    .align(Alignment.CenterEnd)
                                    .offset(x = 42.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Статус", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                    Spacer(Modifier.height(8.dp))
                                    Text(selectedName, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (prefs.selectedAddress == null) "Устройство не подключено"
                                        else if (isOn) "Включена · $brightness%"
                                        else "Выключена",
                                        fontSize = 12.sp,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                SoftMorphPowerButton(isOn = isOn, size = 78.dp) {
                                    requireStripAndRun {
                                        val next = !isOn
                                        isOn = next
                                        ble.sendPower(next) { ok ->
                                            if (!ok) showNotice("Нет ответа от ленты — проверь питание и закрой родное приложение")
                                        }
                                        onStateChanged()
                                    }
                                }
                            }

                            // Crisp glowing bottom strip line (only visible when ON)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Color(colorHex).copy(alpha = lineAlpha))
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Яркость", fontSize = 13.sp, color = cs.onSurfaceVariant)
                                Text("$brightness%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                            }
                            Slider(
                                value = brightness.toFloat(),
                                onValueChange = { brightness = it.toInt() },
                                onValueChangeFinished = {
                                    requireStripAndRun {
                                        ble.sendBrightness(brightness) { ok ->
                                            if (!ok) showNotice("Не удалось изменить яркость")
                                        }
                                        onStateChanged()
                                    }
                                },
                                valueRange = 1f..100f
                            )
                        }

                        val activeProto = LedProtocol.byId(activeProtoId)
                        val quickEffects = activeProto.basicEffects()
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Базовые режимы", fontSize = 13.sp, color = cs.onSurfaceVariant)
                                Text(
                                    "Все режимы →",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.primary,
                                    modifier = Modifier.clickable {
                                        paletteSubTab = 1
                                        tab = 1
                                    }
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickEffects.forEach { eff ->
                                    val active = mode == eff.id
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) cs.primaryContainer else cs.background)
                                            .clickable {
                                                requireStripAndRun {
                                                    mode = eff.id
                                                    isOn = true
                                                    ble.sendEffect(eff.code) { ok ->
                                                        if (!ok) showNotice("Не удалось включить режим")
                                                    }
                                                }
                                            }
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(Brush.horizontalGradient(eff.previewColors.map { Color(it) }))
                                        )
                                        Text(
                                            eff.title,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            color = if (active) cs.primary else cs.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Любимые цвета", fontSize = 13.sp, color = cs.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PRESET_COLORS.forEach { (_, hex) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(hex))
                                            .clickable {
                                                colorHex = hex
                                                requireStripAndRun {
                                                    isOn = true
                                                    ble.sendColor(hex) { ok ->
                                                        if (!ok) showNotice("Не удалось отправить цвет")
                                                    }
                                                    onStateChanged()
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Segmented switcher: Цвет | Режимы
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), CircleShape).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Цвет", "Режимы").forEachIndexed { idx, label ->
                                val active = paletteSubTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (active) cs.primary else Color.Transparent)
                                        .clickable { paletteSubTab = idx }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (active) cs.onPrimary else cs.onSurfaceVariant)
                                }
                            }
                        }

                        if (paletteSubTab == 0) {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ColorWheel(
                                    selectedColor = Color(colorHex),
                                    onColorChange = {
                                        colorHex = it
                                        requireStripAndRun {
                                            isOn = true
                                            ble.sendColor(it)
                                            onStateChanged()
                                        }
                                    }
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Яркость тона", fontSize = 13.sp, color = cs.onSurfaceVariant)
                                    Text("$brightness%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                }
                                Slider(
                                    value = brightness.toFloat(),
                                    onValueChange = { brightness = it.toInt() },
                                    onValueChangeFinished = {
                                        requireStripAndRun {
                                            ble.sendBrightness(brightness)
                                            onStateChanged()
                                        }
                                    },
                                    valueRange = 1f..100f
                                )
                            }
                        } else {
                            val activeProto = LedProtocol.byId(activeProtoId)
                            val grouped = activeProto.availableEffects().groupBy { it.category }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 96.dp)
                            ) {
                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(24.dp)).padding(14.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Скорость эффектов", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                            Text("$speed%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                        }
                                        Slider(
                                            value = speed.toFloat(),
                                            onValueChange = { speed = it.toInt() },
                                            onValueChangeFinished = { requireStripAndRun { ble.sendSpeed(speed) } },
                                            valueRange = 0f..100f
                                        )
                                    }
                                }
                                grouped.forEach { (category, list) ->
                                    item {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(category, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                            list.chunked(3).forEach { row ->
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    row.forEach { eff ->
                                                        val active = mode == eff.id
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .background(if (active) cs.primaryContainer else cs.background)
                                                                .clickable {
                                                                    requireStripAndRun {
                                                                        mode = eff.id
                                                                        isOn = true
                                                                        ble.sendEffect(eff.code) { ok ->
                                                                            if (!ok) showNotice("Не удалось включить режим")
                                                                        }
                                                                    }
                                                                }
                                                                .padding(8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(10.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Brush.horizontalGradient(eff.previewColors.map { Color(it) }))
                                                            )
                                                            Text(
                                                                eff.title,
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                color = if (active) cs.primary else cs.onSurface
                                                            )
                                                        }
                                                    }
                                                    if (row.size < 3) {
                                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (btEnabled) ble.startScan() else onRequestBtEnable() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Text(if (scanning) "Поиск устройств…" else "Найти ленты по Bluetooth")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Показывать все BLE-устройства", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Switch(checked = showAllBle, onCheckedChange = { showAllBle = it })
                        }

                        if (scanStatus.isNotBlank()) {
                            Text(scanStatus, fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                        }

                        val visible = if (showAllBle) devices else devices.filter { it.isLikelyLed }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            items(visible, key = { it.address }) { d ->
                                val active = prefs.selectedAddress == d.address
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(cs.surface.copy(alpha = 0.94f))
                                        .border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                                        .clickable {
                                            val savedProto = prefs.getProtocolFor(d.address)
                                            val chosenProto = if (savedProto != null && prefs.isManualProtocol(d.address)) {
                                                LedProtocol.byId(savedProto)
                                            } else {
                                                d.protocol
                                            }
                                            val savedOrder = prefs.getColorOrderFor(d.address)
                                            prefs.selectedAddress = d.address
                                            prefs.selectedName = d.name
                                            prefs.protocolId = chosenProto.id
                                            prefs.setProtocolFor(d.address, chosenProto.id, manual = prefs.isManualProtocol(d.address))
                                            prefs.isAsync = chosenProto.supportsAsyncEffects
                                            prefs.colorOrder = savedOrder
                                            selectedName = d.name
                                            activeProtoId = chosenProto.id
                                            isAsync = chosenProto.supportsAsyncEffects
                                            colorOrder = savedOrder
                                            ble.disconnect()
                                            ble.connectCurrent()
                                            showNotice("Подключена: ${d.name} (${chosenProto.title})")
                                            onStateChanged()
                                            tab = 0
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(d.name, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                        Text(
                                            "${d.protocol.title} · ${d.address} · ${d.rssi} дБм",
                                            fontSize = 11.sp,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Text(if (active) "Выбрана" else "Выбрать", fontSize = 12.sp, color = cs.primary)
                                }
                            }
                        }
                    }

                    else -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Цвета системы", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                    Text("Подстраивать под обои Android", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = useDynamic, onCheckedChange = {
                                    useDynamic = it
                                    prefs.useDynamicColor = it
                                    onDynamicColorChanged(it)
                                })
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Автоподключение", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                    Text("Без уведомлений при открытии", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                }
                                Switch(checked = autoConnect, onCheckedChange = {
                                    autoConnect = it
                                    prefs.autoConnect = it
                                })
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Эффект фона", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                BG_EFFECTS.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { (id, label) ->
                                            val active = bgEffect == id
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(if (active) cs.primary else cs.surfaceVariant)
                                                    .clickable {
                                                        bgEffect = id
                                                        prefs.bgEffect = id
                                                    }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (active) cs.onPrimary else cs.onSurface)
                                            }
                                        }
                                        if (row.size < 3) {
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Тип контроллера", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                Text("Запоминается отдельно для каждой ленты", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                LedProtocol.entries.chunked(2).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { proto ->
                                            val active = activeProtoId == proto.id
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (active) cs.primary else cs.surfaceVariant)
                                                    .clickable {
                                                        activeProtoId = proto.id
                                                        prefs.protocolId = proto.id
                                                        prefs.selectedAddress?.let { addr ->
                                                            prefs.setProtocolFor(addr, proto.id, manual = true)
                                                        }
                                                        prefs.isAsync = proto.supportsAsyncEffects
                                                        isAsync = proto.supportsAsyncEffects
                                                        showNotice("Для этой ленты: ${proto.title}")
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(proto.title, fontSize = 10.sp, maxLines = 1, color = if (active) cs.onPrimary else cs.onSurface)
                                            }
                                        }
                                        if (row.size < 2) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        val addr = prefs.selectedAddress
                                        if (addr != null) {
                                            prefs.clearManualProtocol(addr)
                                            ble.disconnect()
                                            ble.connectCurrent()
                                            showNotice("Автоопределение включено")
                                        } else {
                                            showNotice("Сначала выбери ленту")
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Определить автоматически", fontSize = 12.sp, color = cs.primary)
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surface.copy(alpha = 0.94f)).border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), RoundedCornerShape(26.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Порядок цветов", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                Text("Если перепутаны красный, зелёный и синий", fontSize = 12.sp, color = cs.onSurfaceVariant)
                                ColorOrder.entries.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { ord ->
                                            val active = colorOrder == ord
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(if (active) cs.primary else cs.surfaceVariant)
                                                    .clickable {
                                                        colorOrder = ord
                                                        prefs.colorOrder = ord
                                                        prefs.selectedAddress?.let { addr ->
                                                            prefs.setColorOrderFor(addr, ord)
                                                        }
                                                    }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(ord.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (active) cs.onPrimary else cs.onSurface)
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = { requireStripAndRun { ble.runColorCalibration() } },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer)
                                ) {
                                    Text("Проверить цвета (К → З → С)")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle in-app micro-notification pill
        AnimatedVisibility(
            visible = notice != null,
            enter = fadeIn(tween(200)) + slideInVertically { -it },
            exit = fadeOut(tween(180)) + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cs.surfaceVariant)
                    .border(1.dp, cs.outlineVariant, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(notice.orEmpty(), fontSize = 12.sp, color = cs.onSurface)
            }
        }

        // Floating Bottom Pill Navigation
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(cs.surface.copy(alpha = 0.96f))
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.9f), CircleShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val items = listOf(
                Icons.Rounded.GridView to "Панель",
                Icons.Rounded.Palette to "Палитра",
                Icons.Rounded.Lightbulb to "Ленты",
                Icons.Rounded.Settings to "Настройки"
            )
            items.forEachIndexed { idx, (icon, label) ->
                val active = tab == idx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (active) cs.primaryContainer else Color.Transparent)
                        .clickable { tab = idx }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = if (active) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Text(label, fontSize = 10.sp, color = if (active) cs.primary else cs.onSurfaceVariant)
                }
            }
        }
    }
}
