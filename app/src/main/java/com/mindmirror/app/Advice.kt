package com.mindmirror.app

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer

val danger = listOf("انتحار", "انتحر", "أنتحر", "أؤذي نفسي", "اذي نفسي", "أتمنى الموت", "اتمنى الموت", "أريد أن أموت", "اريد ان اموت",
    "suicide", "kill myself", "want to die", "hurt myself", "me suicider", "envie de mourir", "me tuer", "me faire du mal")

fun advice(note: Note): List<String> {
    fun has(vararg words: String) = words.any { note.text.contains(it, ignoreCase = true) }
    val list = mutableListOf<String>()
    if (has("نوم", "نمت", "سهر", "sleep", "slept", "sommeil", "dormi")) list += tr("😴 حاول أن تنام في وقت ثابت، وابتعد عن الشاشة قبل النوم.", "😴 Keep a regular bedtime and avoid screens before sleep.", "😴 Couche-toi à heure fixe et évite les écrans avant de dormir.")
    if (has("تعب", "متعب", "مرهق", "tired", "fatigu")) list += tr("🔋 خذ استراحة حقيقية، واشرب الماء، ولا تضغط على نفسك الليلة.", "🔋 Take a real break, drink water and go easy on yourself tonight.", "🔋 Fais une vraie pause, bois de l’eau et ménage-toi ce soir.")
    if (has("عمل", "دراس", "امتحان", "work", "exam", "travail")) list += tr("✅ قسّم المهمة إلى خطوات صغيرة، وحدد أول خطوة للغد.", "✅ Split the task into small steps and pick tomorrow’s first one.", "✅ Découpe la tâche et choisis la première étape de demain.")
    if (has("خلاف", "شجار", "زعل", "argument", "fight", "dispute")) list += tr("💬 انتظر حتى تهدأ، ثم عبّر عما شعرت به دون اتهام.", "💬 Once calm, say how you felt without blaming.", "💬 Une fois au calme, dis ton ressenti sans accuser.")
    if (note.mood in 1..2 || note.mood2 in 1..2 || note.score <= 2) {
        list += tr("🌬️ خذ خمسة أنفاس بطيئة، واجعل الزفير أطول من الشهيق.", "🌬️ Take five slow breaths, exhaling longer than inhaling.", "🌬️ Respire lentement cinq fois, en expirant plus longtemps.")
        list += tr("🤝 تحدث مع شخص تثق به.", "🤝 Talk to someone you trust.", "🤝 Parle à une personne de confiance.")
    } else if (note.score >= 4) list += tr("🌟 يوم جميل! اكتب ما الذي جعله كذلك لتكرره.", "🌟 A lovely day! Note what made it so.", "🌟 Belle journée ! Note ce qui l’a rendue belle.")
    if (list.isEmpty()) list += tr("🚶 امشِ عشر دقائق، وفكر في شيء واحد تمتن له.", "🚶 Walk ten minutes and think of one thing you’re grateful for.", "🚶 Marche dix minutes et pense à une chose qui te rend reconnaissant.")
    return list
}

@Composable
fun Kiss() {
    AndroidView(modifier = Modifier.fillMaxWidth().height(130.dp), factory = { c ->
        ImageView(c).apply {
            alpha = 0.45f
            if (Build.VERSION.SDK_INT >= 28) {
                val bytes = c.resources.openRawResource(R.raw.kiss).use { it.readBytes() }
                val image = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
                setImageDrawable(image)
                (image as? AnimatedImageDrawable)?.start()
            } else {
                setImageBitmap(BitmapFactory.decodeStream(c.resources.openRawResource(R.raw.kiss)))
            }
        }
    })
}

@Composable
fun AdviceDialog(note: Note, name: String, animation: Boolean, close: () -> Unit) {
    val risk = danger.any { note.text.replace('’', '\'').contains(it, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (risk) tr("$name، سلامتك أهم", "$name, your safety comes first", "$name, ta sécurité d’abord") else tr("شكراً لمشاركتك يا $name", "Thanks for sharing, $name", "Merci pour ton partage, $name")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (risk) Text(tr("ما تشعر به ثقيل، ولا يلزم أن تواجهه وحدك. اتصل الآن برقم الطوارئ في بلدك، أو بشخص تثق به واطلب منه أن يبقى معك.", "What you feel is heavy, and you don’t have to face it alone. Call your local emergency number now, or someone you trust, and ask them to stay with you.", "Ce que tu ressens est lourd, et tu n’as pas à l’affronter seul. Appelle maintenant les urgences de ton pays ou une personne de confiance, et demande-lui de rester avec toi."))
                else {
                    if (animation) Kiss()
                    advice(note).forEach { Text(it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(tr("حسناً", "OK", "OK")) } }
    )
}

@Composable
fun NameDialog(done: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(tr("ما اسمك؟", "What’s your name?", "Comment t’appelles-tu ?")) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { done(text.trim()) }, enabled = text.isNotBlank()) { Text(tr("ابدأ", "Start", "Commencer")) } }
    )
}
