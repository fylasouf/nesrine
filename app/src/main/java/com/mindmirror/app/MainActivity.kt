package com.mindmirror.app

import android.content.Context
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

data class Note(val text: String, val mood: Int, val score: Int, val time: Long, val stickers: List<String> = emptyList(), val mood2: Int = -1) {
    val date: LocalDate get() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
}

val accents = listOf(
    "بنفسجي" to Color(0xFF7E57C2), "أزرق" to Color(0xFF2F7FD8),
    "وردي" to Color(0xFFD6548A), "أخضر" to Color(0xFF2E9C7A)
)

fun palette(accent: Color, dark: Boolean): ColorScheme {
    val base = if (dark) Color(0xFF101218) else Color.White
    fun tint(amount: Float) = lerp(base, accent, amount)
    return if (dark) darkColorScheme(
        primary = lerp(accent, Color.White, 0.35f), onPrimary = Color(0xFF15121F),
        background = tint(0.05f), surface = tint(0.05f),
        surfaceContainer = tint(0.12f), surfaceContainerHighest = tint(0.17f),
        secondaryContainer = tint(0.45f), onSecondaryContainer = Color.White
    ) else lightColorScheme(
        primary = accent, onPrimary = Color.White,
        background = tint(0.05f), surface = tint(0.05f),
        surfaceContainer = tint(0.10f), surfaceContainerHighest = Color.White,
        secondaryContainer = tint(0.22f), onSecondaryContainer = Color(0xFF1E1B26)
    )
}

val lalezar = FontFamily(Font(R.font.lalezar))

fun appType(): Typography {
    val t = Typography()
    fun TextStyle.f() = copy(fontFamily = lalezar)
    return Typography(
        headlineLarge = t.headlineLarge.f(), headlineMedium = t.headlineMedium.f(), headlineSmall = t.headlineSmall.f(),
        titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), titleSmall = t.titleSmall.f(),
        bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
        labelLarge = t.labelLarge.f(), labelMedium = t.labelMedium.f(), labelSmall = t.labelSmall.f()
    )
}

class MainActivity : ComponentActivity() {
    override fun onStop() {
        super.onStop()
        Player.pause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.light(TRANSPARENT, TRANSPARENT), SystemBarStyle.light(TRANSPARENT, TRANSPARENT))
        super.onCreate(savedInstanceState)
        lang = settings(this).getInt("lang", 0)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (lang == 0) LayoutDirection.Rtl else LayoutDirection.Ltr) { App() }
        }
    }
}

fun load(json: String): List<Note> {
    val a = JSONArray(json)
    return List(a.length()) { i ->
        val o = a.get(i) as? JSONObject
        if (o == null) Note(a.getString(i), 1, 3, System.currentTimeMillis() - i)
        else Note(o.getString("text"), o.getInt("mood"), o.optInt("score", 3), o.getLong("time"),
            o.optJSONArray("stickers")?.let { s -> List(s.length()) { s.getString(it) } } ?: emptyList(),
            o.optInt("mood2", -1))
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("journal", Context.MODE_PRIVATE) }
    var notes by remember { mutableStateOf(load(prefs.getString("notes", "[]")!!)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val config = remember { settings(context) }
    var name by remember { mutableStateOf(config.getString("name", "")!!) }
    var accent by remember { mutableIntStateOf(config.getInt("accent", 0)) }
    var animation by remember { mutableStateOf(config.getBoolean("animation", true)) }
    var mode by remember { mutableIntStateOf(config.getInt("mode", 0)) }
    val dark = mode == 2 || (mode == 0 && isSystemInDarkTheme())
    LaunchedEffect(dark) {
        val bars = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT) { dark }
        (context as ComponentActivity).enableEdgeToEdge(bars, bars)
    }
    var welcome by rememberSaveable { mutableStateOf(true) }
    var saved by remember { mutableStateOf<Note?>(null) }

    fun save(updated: List<Note>) {
        notes = updated
        val a = JSONArray()
        updated.forEach {
            a.put(JSONObject().put("text", it.text).put("mood", it.mood).put("score", it.score).put("time", it.time).put("stickers", JSONArray(it.stickers)).put("mood2", it.mood2))
        }
        prefs.edit().putString("notes", a.toString()).apply()
    }

    BackHandler(enabled = tab != 0) { tab = 0 }
    MaterialTheme(colorScheme = palette(accents[accent].second, dark), typography = appType()) {
    Scaffold(modifier = Modifier.pointerInput(Unit) {
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = {
                // صفحات اليمين تُغلق بالسحب لليمين، وصفحات اليسار بالسحب لليسار
                val toHome = if (tab == 2 || tab == 5) drag else -drag
                if (toHome > 80.dp.toPx()) tab = 0
            }
        ) { _, amount -> drag += amount }
    }) { padding ->
        AnimatedContent(targetState = tab, label = "page", transitionSpec = {
            val other = if (targetState == 0) initialState else targetState
            val side = if (other == 2 || other == 5) 1 else -1
            val move = tween<androidx.compose.ui.unit.IntOffset>(180, easing = LinearOutSlowInEasing)
            val enter = if (targetState == 0) fadeIn(tween(150))
                else slideInHorizontally(move) { side * it / 12 } + fadeIn(tween(150))
            enter togetherWith fadeOut(tween(90))
        }) { page -> CompositionLocalProvider(LocalTab provides page) {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding)
                    .background(
                        Brush.verticalGradient(
                            if (page == 0) {
                                if (dark) listOf(Color(0xFF4A1F14), Color(0xFF4F1538), Color(0xFF1F2250))
                                else listOf(Color(0xFF8E3B2A), Color(0xFF8F2A5E), Color(0xFF3E3A80))
                            } else {
                                val base = if (dark) Color(0xFF101218) else Color.White
                                listOf(lerp(base, screenColors[page], 0.10f), lerp(base, screenColors[page], 0.38f))
                            }
                        )
                    )
                    .padding(horizontal = if (page == 0) 0.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                when (page) {
                    0 -> item { HomeScreen { tab = it } }
                    1 -> item { WriteScreen { save(listOf(it) + notes); saved = it; tab = 2 } }
                    2 -> item { Journal(notes) { save(notes - it) } }
                    3 -> item { GoalsScreen() }
                    5 -> stats(notes)
                    else -> item {
                        More(name, accent, animation, mode,
                            onMode = { mode = it; config.edit().putInt("mode", it).apply() },
                            onName = { name = it; config.edit().putString("name", it).apply() },
                            onAccent = { accent = it; config.edit().putInt("accent", it).apply() },
                            onAnimation = { animation = it; config.edit().putBoolean("animation", it).apply() },
                            deleteAll = { save(emptyList()) })
                    }
                }
            }
        } }
    }
    saved?.let { AdviceDialog(it, name, animation) { saved = null } }
    if (welcome && name.isNotBlank()) Welcome(name) { welcome = false }
    if (name.isBlank()) NameDialog { name = it; config.edit().putString("name", it).apply() }
    }
}
