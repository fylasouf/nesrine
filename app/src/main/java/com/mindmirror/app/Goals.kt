package com.mindmirror.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Composable
fun GoalsScreen() {
    val c = LocalContext.current
    var goals by remember {
        val a = JSONArray(settings(c).getString("goals", "[]"))
        mutableStateOf(List(a.length()) { a.getJSONObject(it).toString() })
    }
    var text by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Long?>(null) }

    fun save(list: List<String>) {
        goals = list
        settings(c).edit().putString("goals", JSONArray(list.map { JSONObject(it) }).toString()).apply()
    }
    fun change(id: Long, edit: (JSONObject) -> Unit) = save(goals.map {
        val o = JSONObject(it)
        if (o.getLong("id") == id) edit(o)
        o.toString()
    })

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(tr("أهدافي", "My goals", "Mes objectifs"))
        Panel {
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(tr("هدف (اختياري)", "Goal (optional)", "Objectif (facultatif)")) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!monthly, { monthly = false }, { Text(tr("أسبوعي", "Weekly", "Hebdomadaire")) })
                FilterChip(monthly, { monthly = true }, { Text(tr("شهري", "Monthly", "Mensuel")) })
            }
            Button(onClick = {
                val id = editing
                if (id == null) save(goals + JSONObject().put("id", System.currentTimeMillis())
                    .put("text", text.trim()).put("monthly", monthly).put("days", JSONObject()).toString())
                else change(id) { it.put("text", text.trim()).put("monthly", monthly) }
                text = ""; editing = null
            }, enabled = text.isNotBlank()) { Text(if (editing == null) tr("إضافة", "Add", "Ajouter") else tr("حفظ التعديل", "Save changes", "Enregistrer")) }
        }
        val today = LocalDate.now()
        goals.forEach { raw ->
            val goal = JSONObject(raw)
            val id = goal.getLong("id")
            val days = goal.getJSONObject("days")
            val period = if (goal.getBoolean("monthly")) 30L else 7L
            val done = (0 until period).map { days.optInt(today.minusDays(it).toString(), 0) }.filter { it > 0 }
            Panel {
                Text("${goal.getString("text")} (${if (period == 30L) tr("شهري", "Monthly", "Mensuel") else tr("أسبوعي", "Weekly", "Hebdomadaire")})")
                Text(tr("اليوم: 1 = لم أطبقه، 5 = طبقته كاملاً", "Today: 1 = not done, 5 = fully done", "Aujourd’hui : 1 = pas fait, 5 = fait"))
                Row {
                    (1..5).forEach { n ->
                        FilterChip(days.optInt(today.toString()) == n, {
                            change(id) { it.getJSONObject("days").put(today.toString(), n) }
                        }, { Text("$n") }, Modifier.weight(1f).padding(horizontal = 2.dp))
                    }
                }
                Text(if (done.isEmpty()) tr("لا يوجد تقييم بعد", "No rating yet", "Pas encore de note") else tr("متوسط آخر $period يوماً: %.1f/5", "Last $period days average: %.1f/5", "Moyenne sur $period jours : %.1f/5").format(done.average()))
                Row {
                    TextButton(onClick = {
                        editing = id; text = goal.getString("text"); monthly = period == 30L
                    }) { Text(tr("تعديل", "Edit", "Modifier")) }
                    TextButton(onClick = {
                        save(goals - raw)
                        if (editing == id) { editing = null; text = "" }
                    }) { Text(tr("حذف", "Delete", "Supprimer")) }
                }
            }
        }
    }
}
