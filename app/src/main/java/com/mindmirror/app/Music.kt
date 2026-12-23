package com.mindmirror.app

import android.Manifest
import android.content.Context
import android.os.Build
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import kotlinx.coroutines.delay

object Player {
    private var media: MediaPlayer? = null
    var playing by mutableStateOf(false)
        private set
    var index by mutableIntStateOf(0)
        private set

    val session get() = media?.audioSessionId ?: 0
    val position get() = media?.currentPosition ?: 0
    val duration get() = media?.duration ?: 0
    fun seek(ms: Int) { media?.seekTo(ms) }

    fun play(c: Context, songs: List<String>, i: Int) {
        if (songs.isEmpty()) return
        media?.release()
        index = i.mod(songs.size)
        media = try { MediaPlayer.create(c.applicationContext, Uri.fromFile(File(songs[index]))) } catch (e: Exception) { null }
        media?.setOnCompletionListener { play(c, songs, index + 1) }
        media?.start()
        playing = media != null
        if (media == null) Toast.makeText(c, tr("تعذر تشغيل الملف، اضغط ➕ واختره من جديد", "Could not play the file, add it again", "Lecture impossible, ajoute le fichier à nouveau"), Toast.LENGTH_LONG).show()
    }

    fun toggle(c: Context, songs: List<String>) {
        val m = media ?: return play(c, songs, index)
        if (m.isPlaying) m.pause() else m.start()
        playing = m.isPlaying
    }

    fun pause() {
        media?.pause()
        playing = false
    }
}

fun songName(song: String) = File(song).nameWithoutExtension.replace('_', ' ')

// ننسخ الأغنية داخل التطبيق حتى تبقى محفوظة
fun copySong(c: Context, uri: Uri, folder: String = "music"): String? = try {
    var name = "song_${System.currentTimeMillis()}.mp3"
    c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) name = it.getString(0).replace('/', '_')
    }
    val file = File(File(c.filesDir, folder).apply { mkdirs() }, name)
    c.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
    file.absolutePath
} catch (e: Exception) { null }

// الأغاني الافتراضية: أي ملف داخل assets/music
fun defaultSongs(c: Context): List<String> = c.assets.list("music").orEmpty().map { name ->
    val file = File(File(c.filesDir, "music").apply { mkdirs() }, name)
    if (!file.exists()) c.assets.open("music/$name").use { input -> file.outputStream().use { input.copyTo(it) } }
    file.absolutePath
}

@Composable
fun DancingRaccoon() {
    val move by rememberInfiniteTransition(label = "dance").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "step")
    Image(ImageBitmap.imageResource(R.drawable.raccoon), "raccoon",
        Modifier.size(150.dp).graphicsLayer {
            if (Player.playing) {
                rotationZ = move * 10f
                translationY = -kotlin.math.abs(move) * 14.dp.toPx()
            }
        }, filterQuality = FilterQuality.None)
}

// خطوط تتحرك مع النغمة
@Composable
fun SoundLines() {
    val c = LocalContext.current
    var levels by remember { mutableStateOf(FloatArray(32)) }
    var granted by remember {
        mutableStateOf(c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    DisposableEffect(Player.playing, Player.index, granted) {
        var viz: Visualizer? = null
        if (granted && Player.playing) try {
            viz = Visualizer(Player.session).apply {
                captureSize = Visualizer.getCaptureSizeRange()[0]
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, data: ByteArray?, rate: Int) {
                        if (data == null) return
                        val step = data.size / 32
                        levels = FloatArray(32) { i ->
                            (0 until step).maxOf { kotlin.math.abs((data[i * step + it].toInt() and 0xFF) - 128) } / 128f
                        }
                    }
                    override fun onFftDataCapture(v: Visualizer?, data: ByteArray?, rate: Int) {}
                }, Visualizer.getMaxCaptureRate() / 2, true, false)
                enabled = true
            }
        } catch (e: Exception) { }
        onDispose { viz?.release(); levels = FloatArray(32) }
    }
    Canvas(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 24.dp)) {
        val gap = size.width / 32
        levels.forEachIndexed { i, level ->
            val h = 4.dp.toPx() + level * (size.height - 4.dp.toPx())
            val x = gap * i + gap / 2
            drawLine(Color.White, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), gap * 0.5f, StrokeCap.Round)
        }
    }
    if (!granted) TextButton(onClick = { ask.launch(Manifest.permission.RECORD_AUDIO) }) {
        Text(tr("حرّك الخطوط مع النغمة", "Make lines follow the music", "Animer les lignes avec la musique"), color = Color.White)
    }
}

@Composable
fun SeekBar() {
    var position by remember { mutableIntStateOf(0) }
    var duration by remember { mutableIntStateOf(0) }
    LaunchedEffect(Player.playing, Player.index) {
        while (true) { position = Player.position; duration = Player.duration; delay(300) }
    }
    val max = maxOf(duration, 1).toFloat()
    fun time(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Slider(position.toFloat().coerceIn(0f, max), { position = it.toInt(); Player.seek(it.toInt()) }, valueRange = 0f..max,
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(time(position), color = Color.White); Text(time(duration), color = Color.White)
            }
        }
    }
}

@Composable
fun PlayerButton(type: String, label: String, click: () -> Unit) {
    IconButton(onClick = click, modifier = Modifier.padding(6.dp).size(52.dp)
        .background(Color.White.copy(alpha = 0.18f), CircleShape)
        .semantics { contentDescription = label }) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width
            fun box(x: Float, y: Float, width: Float, height: Float) =
                drawRect(Color.White, Offset(x * w, y * w), Size(width * w, height * w))
            fun triangle(from: Float, to: Float) = drawPath(Path().apply {
                moveTo(from * w, 0.12f * w)
                lineTo(to * w, 0.5f * w)
                lineTo(from * w, 0.88f * w)
                close()
            }, Color.White)
            when (type) {
                "play" -> triangle(0.2f, 0.92f)
                "pause" -> { box(0.2f, 0.12f, 0.2f, 0.76f); box(0.6f, 0.12f, 0.2f, 0.76f) }
                "next" -> { triangle(0.12f, 0.7f); box(0.72f, 0.12f, 0.14f, 0.76f) }
                "prev" -> { triangle(0.88f, 0.3f); box(0.14f, 0.12f, 0.14f, 0.76f) }
                else -> { box(0.42f, 0.08f, 0.16f, 0.84f); box(0.08f, 0.42f, 0.84f, 0.16f) }
            }
        }
    }
}

@Composable
fun MusicBox() {
    val c = LocalContext.current
    var songs by remember {
        val added = settings(c).getString("songs", "")!!.lines().filter { it.isNotBlank() && File(it).exists() }
        mutableStateOf((defaultSongs(c) + added).distinct())
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.mapNotNull { copySong(c, it) }
        if (added.isNotEmpty()) {
            songs = (songs + added).distinct()
            settings(c).edit().putString("songs", songs.joinToString("\n")).apply()
            Player.play(c, songs, songs.indexOf(added.first()))
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        picker.launch(arrayOf("audio/*"))
    }
    fun addSongs() = permission.launch(
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    )
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SoundLines()
        Text(
            if (songs.isEmpty()) tr("اضغط زر التشغيل ثم اضغط مطولاً لتحديد الأغاني", "Press play, then long-press to select songs", "Appuie sur lecture puis reste appuyé pour choisir") else songName(songs[Player.index.mod(songs.size)]),
            color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        SeekBar()
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerButton("prev", tr("السابق", "Previous", "Précédent")) { Player.play(c, songs, Player.index - 1) }
                PlayerButton(if (Player.playing) "pause" else "play", tr("تشغيل أو إيقاف", "Play or pause", "Lecture ou pause")) {
                    if (songs.isEmpty()) addSongs() else Player.toggle(c, songs)
                }
                PlayerButton("next", tr("التالي", "Next", "Suivant")) { Player.play(c, songs, Player.index + 1) }
                PlayerButton("add", tr("إضافة أغاني", "Add songs", "Ajouter des chansons")) { addSongs() }
            }
        }
    }
}

@Composable
fun Pill(label: String, color: Color, left: Boolean, textColor: Color = Color.White, click: () -> Unit) {
    val shape = if (left) RoundedCornerShape(topEnd = 60.dp, bottomEnd = 60.dp)
        else RoundedCornerShape(topStart = 60.dp, bottomStart = 60.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (left) Arrangement.Start else Arrangement.End) {
        Box(
            Modifier.fillMaxWidth(0.68f).height(92.dp).background(color, shape).clickable(onClick = click),
            contentAlignment = Alignment.Center
        ) { Text(label, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun HomeScreen(open: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { DancingRaccoon() }
        MusicBox()
        Spacer(Modifier.height(12.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(tr("✍️ اكتب يومك", "✍️ Write your day", "✍️ Écris ta journée"), Color(0xFFD10868), true) { open(1) }
                Pill(tr("📖 يومياتي", "📖 My journal", "📖 Mon journal"), Color(0xFFFFC83D), false, Color(0xFF2B1B00)) { open(2) }
                Pill(tr("🎯 أهدافي", "🎯 My goals", "🎯 Mes objectifs"), Color(0xFFA507BC), true) { open(3) }
                Pill(tr("📊 إحصاءاتي", "📊 My stats", "📊 Mes statistiques"), Color(0xFF3896F0), false) { open(5) }
                Pill(tr("⚙️ المزيد", "⚙️ More", "⚙️ Plus"), Color(0xFF2E9C7A), true) { open(4) }
            }
        }
    }
}
