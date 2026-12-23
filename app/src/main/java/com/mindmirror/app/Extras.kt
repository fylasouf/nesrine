package com.mindmirror.app

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import java.io.File
import java.time.LocalDate

val pickedStickers = mutableStateListOf<String>()

@Composable
fun Sticker(path: String, modifier: Modifier = Modifier) {
    val image = remember(path) {
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
    }
    if (image != null) Image(image, null, modifier.size(64.dp))
}

@Composable
fun StickerRow(paths: List<String>) {
    Row(Modifier.horizontalScroll(rememberScrollState())) { paths.forEach { Sticker(it) } }
}

@Composable
fun StickerPicker() {
    val c = LocalContext.current
    var all: List<String> by remember {
        mutableStateOf<List<String>>(File(c.filesDir, "stickers").listFiles()?.map { it.absolutePath } ?: emptyList<String>())
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.mapNotNull { copySong(c, it, "stickers") }
        all = (all + added).distinct()
        added.filter { it !in pickedStickers }.forEach { pickedStickers.add(it) }
    }
    OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }) {
        Text(tr("➕ أضف ستيكر", "➕ Add sticker", "➕ Ajouter un autocollant"))
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        all.forEach { path ->
            val on = path in pickedStickers
            Sticker(path, Modifier
                .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                .clickable { if (on) pickedStickers.remove(path) else pickedStickers.add(path) })
        }
    }
}

@Composable
fun LineChartPanel(notes: List<Note>) {
    val c = LocalContext.current
    val days = (6L downTo 0L).map { LocalDate.now().minusDays(it) }
    val goals = remember {
        val a = JSONArray(settings(c).getString("goals", "[]"))
        List(a.length()) { a.getJSONObject(it).getJSONObject("days") }
    }
    val lines = listOf(
        Triple(tr("المزاج", "Mood", "Humeur"), Color(0xFFD0933B), days.map { d ->
            notes.filter { it.date == d }.map { it.score }.average().toFloat()
        }),
        Triple(tr("الأهداف", "Goals", "Objectifs"), Color(0xFF179C8E), days.map { d ->
            goals.map { it.optInt(d.toString()) }.filter { it > 0 }.average().toFloat()
        }),
        Triple(tr("الملاحظات", "Notes", "Notes"), Color(0xFF2F6FE0), days.map { d ->
            notes.count { it.date == d }.toFloat()
        })
    )
    val measurer = rememberTextMeasurer()
    val style = TextStyle(MaterialTheme.colorScheme.onSurface, 11.sp, FontWeight.Bold)
    val top = lines.flatMap { it.third }.filter { !it.isNaN() }.fold(5f) { a, b -> maxOf(a, b) }
    Panel {
        Text(tr("آخر 7 أيام", "Last 7 days", "7 derniers jours"), fontWeight = FontWeight.Bold)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(Modifier.fillMaxWidth().height(240.dp)) {
                val step = size.width / 7
                val base = size.height - 24.dp.toPx()
                fun x(i: Int) = step * i + step / 2
                drawLine(style.color, Offset(0f, base), Offset(size.width, base), 2.dp.toPx())
                days.forEachIndexed { i, d ->
                    drawText(measurer, "${d.dayOfMonth}/${d.monthValue}", Offset(x(i) - 14.dp.toPx(), base + 6.dp.toPx()), style)
                }
                lines.forEach { (_, color, values) ->
                    var last: Offset? = null
                    values.forEachIndexed { i, v ->
                        if (!v.isNaN()) {
                            val point = Offset(x(i), base - 8.dp.toPx() - v / top * (base - 32.dp.toPx()))
                            last?.let { drawLine(color, it, point, 3.dp.toPx()) }
                            drawCircle(color, 6.dp.toPx(), point)
                            val label = if (v % 1f == 0f) "${v.toInt()}" else "%.1f".format(v)
                            drawText(measurer, label, Offset(point.x - 6.dp.toPx(), point.y - 22.dp.toPx()), style)
                            last = point
                        }
                    }
                }
            }
        }
        lines.forEach { (name, color, _) -> Text("● $name", color = color) }
    }
}
