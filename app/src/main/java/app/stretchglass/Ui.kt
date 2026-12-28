package app.stretchglass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val Cyan = Color(0xFF3DDBD0)
private val Pink = Color(0xFFFF7AA8)
private val Violet = Color(0xFF8B7CFF)

@Composable
fun GlassTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = darkColorScheme(), content = content)

// ---------- Liquid Glass примитивы ----------

@Composable
private fun LiquidBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1026), Color(0xFF160B33), Color(0xFF071A24))
                )
            )
    ) {
        Blob(Violet, Modifier.offset((-90).dp, 40.dp).size(320.dp))
        Blob(Cyan, Modifier.align(Alignment.CenterEnd).offset(110.dp, (-60).dp).size(280.dp))
        Blob(Pink, Modifier.align(Alignment.BottomStart).offset((-70).dp, (-90).dp).size(300.dp))
        content()
    }
}

@Composable
private fun Blob(color: Color, modifier: Modifier) {
    Box(
        modifier
            .blur(90.dp, BlurredEdgeTreatment.Unbounded)
            .background(color.copy(alpha = 0.55f), CircleShape)
    )
}

@Composable
private fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color.White.copy(0.20f), Color.White.copy(0.05f))))
            .drawBehind {
                // блик в левом верхнем углу
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(0.22f), Color.Transparent),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = size.width * 0.8f
                    )
                )
            }
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(0.75f), Color.White.copy(0.08f), Color.White.copy(0.40f))
                ),
                shape
            )
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun GlassButton(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "press"
    )
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .scale(s)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tint.copy(0.36f), tint.copy(0.12f))))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(0.8f), Color.White.copy(0.1f))),
                shape
            )
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Color.White.copy(if (enabled) 1f else 0.4f),
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(Color.White.copy(if (selected) 0.32f else 0.08f))
            .border(1.dp, Color.White.copy(if (selected) 0.8f else 0.2f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(text, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
private fun Title(t: String) =
    Text(t, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)

@Composable
private fun Body(t: String) =
    Text(t, color = Color.White.copy(0.7f), fontSize = 14.sp, lineHeight = 20.sp)

// ---------- экран ----------

@Composable
fun App(c: Controller) {
    LiquidBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                Text("StretchGlass", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                Text("Растяг и сенса для Standoff 2", color = Color.White.copy(0.65f), fontSize = 15.sp)
            }
            StatusCard(c)
            StretchCard(c)
            SensCard(c)
            LaunchCard(c)
            if (c.log.isNotEmpty()) {
                Text(c.log, color = Color.White.copy(0.6f), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusCard(c: Controller) {
    Glass(Modifier.fillMaxWidth()) {
        val (dot, title) = when (c.link) {
            Link.Ready -> Cyan to "Shizuku подключён"
            Link.Connecting -> Violet to "Подключаюсь…"
            Link.NeedPermission -> Pink to "Нужен доступ к Shizuku"
            Link.NotRunning -> Pink to "Shizuku не запущен"
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(dot, CircleShape))
            Spacer(Modifier.width(10.dp))
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(8.dp))
        when (c.link) {
            Link.Ready -> {
                Body("Экран ${c.nativeW}×${c.nativeH}" + (c.current?.let { ", сейчас $it" } ?: ""))
            }
            Link.NotRunning -> {
                Body("Запусти Shizuku через беспроводную отладку и вернись сюда.")
                Spacer(Modifier.height(12.dp))
                GlassButton("Открыть Shizuku", Modifier.fillMaxWidth()) { c.openShizuku() }
            }
            Link.NeedPermission -> {
                Body("Разреши приложению использовать Shizuku.")
                Spacer(Modifier.height(12.dp))
                GlassButton("Дать доступ", Modifier.fillMaxWidth()) { c.requestPermission() }
            }
            Link.Connecting -> Unit
        }
    }
}

@Composable
private fun StretchCard(c: Controller) {
    val ready = c.link == Link.Ready && c.nativeW > 0
    Glass(Modifier.fillMaxWidth()) {
        Title("Растяг")
        val (w, h) = c.targetSize()
        Spacer(Modifier.height(4.dp))
        Body(if (c.nativeW > 0) "${c.nativeW}×${c.nativeH}  →  ${w}×${h}" else "Подключи Shizuku, чтобы узнать размер экрана")
        Spacer(Modifier.height(12.dp))
        val presets = listOf("16:10" to 1.6f, "3:2" to 1.5f, "4:3" to 4f / 3f, "5:4" to 1.25f)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (name, r) ->
                Chip(name, abs(c.ratio - r) < 0.01f) { c.ratio = r }
            }
        }
        Slider(
            value = c.ratio.coerceIn(1.2f, c.sliderMax),
            onValueChange = { c.ratio = it },
            valueRange = 1.2f..c.sliderMax,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(0.85f),
                inactiveTrackColor = Color.White.copy(0.2f)
            )
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton("Применить", Modifier.weight(1f), enabled = ready) { c.apply(false) }
            GlassButton("Сбросить", Modifier.weight(1f), tint = Pink, enabled = ready) { c.reset() }
        }
    }
}

@Composable
private fun SensCard(c: Controller) {
    Glass(Modifier.fillMaxWidth()) {
        Title("Фикс сенсы")
        Spacer(Modifier.height(4.dp))
        Body(
            "Растяг сжимает экран по длинной стороне, поэтому поворот влево-вправо " +
                "становится медленнее, чем вверх-вниз. Android не умеет менять чувствительность тача " +
                "в системе, так что приложение считает поправку, а вводишь ты её в настройках игры."
        )
        Spacer(Modifier.height(14.dp))
        Body("Твоя сенса в игре сейчас")
        Spacer(Modifier.height(6.dp))
        val fieldShape = RoundedCornerShape(16.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(Color.White.copy(0.10f))
                .border(1.dp, Color.White.copy(0.25f), fieldShape)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BasicTextField(
                value = c.sens,
                onValueChange = { c.updateSens(it) },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 22.sp),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        }
        val s = c.sens.replace(',', '.').toFloatOrNull()
        if (s != null && c.nativeW > 0) {
            Spacer(Modifier.height(14.dp))
            SensRow("Горизонталь как раньше", s * c.yawMul, c.yawMul)
            Spacer(Modifier.height(6.dp))
            SensRow("Золотая середина", s * c.balancedMul, c.balancedMul)
            Spacer(Modifier.height(10.dp))
            Body("В первом варианте вертикаль станет быстрее. Расчёт приблизительный: проверь в тренировке и подкрути.")
        }
    }
}

@Composable
private fun SensRow(label: String, value: Float, mul: Float) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, fontSize = 15.sp)
        Text(
            "%.2f  (×%.2f)".format(value, mul),
            color = Cyan,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LaunchCard(c: Controller) {
    val ready = c.link == Link.Ready && c.nativeW > 0
    Glass(Modifier.fillMaxWidth()) {
        Title("Запуск")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Вернуть экран после игры", color = Color.White, fontSize = 15.sp)
                Body("Сброс сработает сам, когда Standoff 2 закроется")
            }
            Switch(
                checked = c.autoRestore,
                onCheckedChange = { c.setAuto(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Cyan.copy(0.7f),
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White.copy(0.8f),
                    uncheckedTrackColor = Color.White.copy(0.15f),
                    uncheckedBorderColor = Color.White.copy(0.3f)
                )
            )
        }
        Spacer(Modifier.height(14.dp))
        GlassButton("Запустить Standoff 2", Modifier.fillMaxWidth(), tint = Cyan, enabled = ready) {
            c.apply(true)
        }
        if (!c.gameInstalled) {
            Spacer(Modifier.height(8.dp))
            Text("Standoff 2 не найден на телефоне", color = Pink, fontSize = 13.sp)
        }
    }
}
