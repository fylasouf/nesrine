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

val danger = listOf("انتحار", "انتحر", "أنتحر", "أؤذي نفسي", "اذي نفسي", "أتمنى الموت", "اتمنى الموت", "أريد أن أموت", "اريد ان اموت")

fun advice(note: Note): List<String> {
    fun has(vararg words: String) = words.any { note.text.contains(it) }
    val list = mutableListOf<String>()
    if (has("نوم", "نمت", "سهر")) list += " حاول أن تنام في وقت ثابت، وابتعد عن الشاشة قبل النوم."
    if (has("تعب", "متعب", "مرهق")) list += " خذ استراحة حقيقية، واشرب الماء، ولا تضغط على نفسك الليلة."
    if (has("عمل", "دراس", "امتحان")) list += " قسّم المهمة إلى خطوات صغيرة، وحدد أول خطوة للغد."
    if (has("خلاف", "شجار", "زعل")) list += " انتظر حتى تهدأ، ثم عبّر عما شعرت به دون اتهام."
    if (note.mood == 3 || note.score <= 2) {
        list += " خذ خمسة أنفاس بطيئة، واجعل الزفير أطول من الشهيق."
        list += " تحدث مع شخص تثق به."
    } else if (note.score >= 4) list += "🌟 يوم جميل! اكتب ما الذي جعله كذلك لتكرره."
    if (list.isEmpty()) list += "🚶 امشِ عشر دقائق، وفكر في شيء واحد تمتن له."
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
    val risk = danger.any { note.text.contains(it) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (risk) "$name، سلامتك أهم" else "شكراً لمشاركتك يا $name") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (risk) Text("ما تشعر به ثقيل، ولا يلزم أن تواجهه وحدك. اتصل الآن برقم الطوارئ في بلدك، أو بشخص تثق به واطلب منه أن يبقى معك.")
                else {
                    if (animation) Kiss()
                    advice(note).forEach { Text(it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("حسناً") } }
    )
}

@Composable
fun NameDialog(done: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("ما اسمك؟") },
        text = { OutlinedTextField(text, { text = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { done(text.trim()) }, enabled = text.isNotBlank()) { Text("ابدأ") } }
    )
}
