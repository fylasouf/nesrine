package com.mindmirror.app

import android.Manifest
import android.app.*
import android.content.*
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Calendar

fun settings(c: Context): SharedPreferences = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

fun schedule(c: Context) {
    val s = settings(c)
    val alarm = c.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(c, 0, Intent(c, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
    alarm.cancel(intent)
    if (!s.getBoolean("on", false)) return
    val time = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, s.getInt("hour", 20))
        set(Calendar.MINUTE, s.getInt("minute", 0))
        set(Calendar.SECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, time.timeInMillis, AlarmManager.INTERVAL_DAY, intent)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) return schedule(c)
        lang = settings(c).getInt("lang", 0)
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("daily", tr("التذكير اليومي", "Daily reminder", "Rappel quotidien"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(1, Notification.Builder(c, "daily")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(tr("كيف كان يومك يا ${settings(c).getString("name", "")}؟ 💜", "How was your day, ${settings(c).getString("name", "")}? 💜", "Comment s’est passée ta journée, ${settings(c).getString("name", "")} ? 💜"))
            .setContentText(tr("خذ دقيقة واكتب عنه", "Take a minute to write about it", "Prends une minute pour l’écrire"))
            .setContentIntent(open).setAutoCancel(true).build())
    }
}

@Composable
fun More(
    name: String, accent: Int, animation: Boolean, mode: Int,
    onMode: (Int) -> Unit,
    onName: (String) -> Unit, onAccent: (Int) -> Unit, onAnimation: (Boolean) -> Unit,
    deleteAll: () -> Unit
) {
    val c = LocalContext.current
    val s = remember { settings(c) }
    var on by remember { mutableStateOf(s.getBoolean("on", false)) }
    var hour by remember { mutableIntStateOf(s.getInt("hour", 20)) }
    var minute by remember { mutableIntStateOf(s.getInt("minute", 0)) }
    var confirm by remember { mutableStateOf(false) }

    fun apply(value: Boolean) {
        on = value
        s.edit().putBoolean("on", value).putInt("hour", hour).putInt("minute", minute).apply()
        schedule(c)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { apply(it) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(tr("المزيد", "More", "Plus"))
        Panel {
            Text(tr("🔔 التذكير اليومي", "🔔 Daily reminder", "🔔 Rappel quotidien"))
            Switch(checked = on, onCheckedChange = {
                if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else apply(it)
            })
            OutlinedButton(onClick = {
                TimePickerDialog(c, { _, h, m -> hour = h; minute = m; apply(on) }, hour, minute, true).show()
            }) { Text(tr("الوقت: %02d:%02d", "Time: %02d:%02d", "Heure : %02d:%02d").format(hour, minute)) }
        }
        Panel {
            OutlinedTextField(name, onName, label = { Text(tr("اسمك", "Your name", "Ton prénom")) })
            Text(tr("🎨 لون التطبيق", "🎨 App color", "🎨 Couleur"))
            accents.indices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { i ->
                        FilterChip(accent == i, { onAccent(i) }, { Text(tr(accents[i].first, listOf("Purple", "Blue", "Pink", "Green")[i], listOf("Violet", "Bleu", "Rose", "Vert")[i]), color = accents[i].second) }, Modifier.weight(1f))
                    }
                }
            }
            Text("🌐 Language / اللغة")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("العربية", "English", "Français").forEachIndexed { i, label ->
                    FilterChip(lang == i, { lang = i; s.edit().putInt("lang", i).apply() }, { Text(label) }, Modifier.weight(1f))
                }
            }
            Text(tr("🌓 المظهر", "🌓 Theme", "🌓 Thème"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tr("تلقائي", "Auto", "Auto"), tr("فاتح", "Light", "Clair"), tr("داكن", "Dark", "Sombre")).forEachIndexed { i, label ->
                    FilterChip(mode == i, { onMode(i) }, { Text(label) }, Modifier.weight(1f))
                }
            }
            Text(tr("💋 الأنميشن بعد الحفظ", "💋 Animation after saving", "💋 Animation après enregistrement"))
            Switch(checked = animation, onCheckedChange = onAnimation)
        }
        Panel {
            Text(tr("🔒 ملاحظاتك محفوظة على هاتفك فقط. التطبيق للتأمل وليس بديلاً عن المختص.", "🔒 Notes stay on your phone. This app is not a substitute for a professional.", "🔒 Tes notes restent sur ton téléphone. L’appli ne remplace pas un professionnel."))
            TextButton(onClick = { confirm = true }) { Text(tr("حذف كل الملاحظات", "Delete all notes", "Supprimer toutes les notes")) }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(tr("حذف كل الملاحظات نهائياً؟", "Delete all notes permanently?", "Supprimer définitivement toutes les notes ?")) },
        confirmButton = { TextButton(onClick = { deleteAll(); confirm = false }) { Text(tr("حذف", "Delete", "Supprimer")) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(tr("إلغاء", "Cancel", "Annuler")) } }
    )
}
