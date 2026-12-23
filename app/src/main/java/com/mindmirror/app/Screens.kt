package com.mindmirror.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

val faces = listOf("😿", "😾", "😼", "😺", "😻")
val moods = listOf("kiss me", "kill me", "kill someone", "kiss someone")
val LocalTab = compositionLocalOf { 0 }
val screenColors = listOf(
    Color(0xFFD10868), Color(0xFFD10868), Color(0xFFFFC83D),
    Color(0xFFA507BC), Color(0xFF2E9C7A), Color(0xFF3896F0)
)

@Composable
fun Title(text: String) {
    val tab = LocalTab.current
    val shape: Shape = when (tab) {
        1 -> RoundedCornerShape(bottomStart = 60.dp, topEnd = 8.dp)
        2 -> RoundedCornerShape(50)
        3 -> CutCornerShape(24.dp)
        4 -> RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp)
        else -> RoundedCornerShape(topEnd = 50.dp, bottomStart = 50.dp)
    }
    Box(Modifier.fillMaxWidth().background(screenColors[tab], shape).padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
            color = if (tab == 2) Color(0xFF2B1B00) else Color.White)
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Bar(label: String, fraction: Float, value: String) {
    Text("$label  $value", fontSize = 14.sp)
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(8.dp))
}

fun average(list: List<Note>) = if (list.isEmpty()) "—" else "%.1f/5".format(list.map { it.score }.average())

fun LazyListScope.home(notes: List<Note>, write: () -> Unit) {
    item { Title("مرحباً 👋") }
    item {
        val days = notes.map { it.date }.toSet()
        var day = LocalDate.now()
        if (day !in days) day = day.minusDays(1)
        var streak = 0
        while (day in days) { streak++; day = day.minusDays(1) }
        Panel {
            Text("🔥 أيام متتالية: $streak")
            Text("📖 عدد الملاحظات: ${notes.size}")
            Text("💜 متوسط مزاج آخر 7 أيام: " + average(notes.filter { it.date > LocalDate.now().minusDays(7) }))
            Button(onClick = write, modifier = Modifier.fillMaxWidth()) { Text("اكتب عن يومك") }
        }
    }
}

@Composable
fun WriteScreen(save: (Note) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(3) }
    var mood by rememberSaveable { mutableIntStateOf(0) }
    var mood2 by rememberSaveable { mutableIntStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(tr("كيف كان يومك؟", "How was your day?", "Comment s’est passée ta journée ?"))
        Panel {
            Text(tr("قيّم مزاجك: $score من 5", "Rate your mood: $score of 5", "Note ton humeur : $score sur 5"))
            Row {
                faces.forEachIndexed { i, face ->
                    TextButton(onClick = { score = i + 1 }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
                        Text(face, fontSize = if (score == i + 1) 36.sp else 22.sp)
                    }
                }
            }
            Text(tr("اختر خياراً أو خيارين", "Pick one or two", "Choisis une ou deux options"))
            moods.indices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { i ->
                        FilterChip(mood == i || mood2 == i, {
                            if (mood2 == i) mood2 = -1
                            else if (mood == i) { if (mood2 >= 0) { mood = mood2; mood2 = -1 } }
                            else if (mood2 < 0) mood2 = i
                            else { mood = mood2; mood2 = i }
                        }, { Text(moods[i]) }, Modifier.weight(1f))
                    }
                }
            }
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().height(180.dp),
                placeholder = { Text(tr("اكتب ما حدث معك...", "Write what happened...", "Écris ce qui s’est passé...")) })
            StickerPicker()
            Button(
                onClick = {
                    save(Note(text.trim(), mood, score, System.currentTimeMillis(), pickedStickers.toList(), mood2))
                    pickedStickers.clear()
                },
                enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()
            ) { Text(tr("حفظ", "Save", "Enregistrer")) }
        }
    }
}

@Composable
fun Journal(notes: List<Note>, delete: (Note) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var pending by remember { mutableStateOf<Note?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(tr("يومياتي", "My journal", "Mon journal"))
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(tr("🔍 ابحث في ذكرياتك", "🔍 Search your memories", "🔍 Cherche dans tes souvenirs")) })
        val c = androidx.compose.ui.platform.LocalContext.current
        OutlinedButton(onClick = {
            val now = LocalDate.now()
            android.app.DatePickerDialog(c, { _, y, m, d -> query = "$d/${m + 1}/$y" },
                now.year, now.monthValue - 1, now.dayOfMonth).show()
        }) { Text(tr("📅 ابحث بالتاريخ", "📅 Search by date", "📅 Chercher par date")) }
        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text(tr("عرض الكل", "Show all", "Tout afficher")) }
        // نحول الأرقام العربية إلى أرقام إنجليزية
        val q = query.map { if (it in '٠'..'٩') '0' + (it - '٠') else it }.joinToString("")
        val found = notes.filter {
            val d = it.date
            it.text.contains(query, ignoreCase = true) ||
                "${d.dayOfMonth}/${d.monthValue}/${d.year}".startsWith(q) || d.toString().startsWith(q)
        }
        if (found.isEmpty()) Text(tr("لا توجد ملاحظات", "No notes", "Aucune note"))
        found.forEach { note ->
            Panel {
                Text("${faces[note.score - 1]} ${moods[note.mood]}${if (note.mood2 >= 0) " + " + moods[note.mood2] else ""} · ${note.date}", color = MaterialTheme.colorScheme.primary)
                Text(note.text)
                StickerRow(note.stickers)
                TextButton(onClick = { pending = note }) { Text(tr("حذف", "Delete", "Supprimer")) }
            }
        }
    }
    pending?.let { note ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(tr("حذف الملاحظة؟", "Delete this note?", "Supprimer cette note ?")) },
            confirmButton = { TextButton(onClick = { delete(note); pending = null }) { Text(tr("حذف", "Delete", "Supprimer")) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(tr("إلغاء", "Cancel", "Annuler")) } }
        )
    }
}

val chartColors = listOf(Color(0xFFFFC83D), Color(0xFF2EBFA5), Color(0xFF3896F0), Color(0xFFD10868))

fun LazyListScope.stats(notes: List<Note>) {
    item { Title(tr("إحصاءاتي", "My stats", "Mes statistiques")) }
    item { LineChartPanel(notes) }
    item {
        Panel {
            Text(tr("توزيع المشاعر", "Feelings", "Émotions"), fontWeight = FontWeight.Bold)
            if (notes.isEmpty()) Text(tr("اكتب أول ملاحظة ليظهر الرسم", "Write your first note to see the chart", "Écris ta première note pour voir le graphique"))
            else {
                Canvas(Modifier.padding(20.dp).size(160.dp).align(Alignment.CenterHorizontally)) {
                    var start = -90f
                    val total = notes.size + notes.count { it.mood2 >= 0 }
                    chartColors.forEachIndexed { i, color ->
                        val sweep = 360f * notes.count { it.mood == i || it.mood2 == i } / total
                        drawArc(color, start, sweep, false, style = Stroke(30.dp.toPx()))
                        start += sweep
                    }
                }
                moods.forEachIndexed { i, name ->
                    val percent = 100 * notes.count { it.mood == i || it.mood2 == i } / (notes.size + notes.count { it.mood2 >= 0 })
                    Text("● $name: $percent%", color = chartColors[i])
                }
            }
        }
    }
}
