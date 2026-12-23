package com.mindmirror.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun Avatar() {
    Image(ImageBitmap.imageResource(R.drawable.raccoon), "raccoon",
        Modifier.size(72.dp).clip(CircleShape).background(Color(0xFFE2D6F4)).padding(4.dp),
        filterQuality = FilterQuality.None)
}

@Composable
fun Welcome(name: String, done: () -> Unit) {
    LaunchedEffect(Unit) { delay(3500); done() }
    val wave by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = -30f, targetValue = 15f,
        animationSpec = infiniteRepeatable(tween(350), RepeatMode.Reverse), label = "paw")
    Column(
        Modifier.fillMaxSize().background(Color(0xFFE2D6F4)).clickable(onClick = done),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.size(260.dp)) {
                Image(ImageBitmap.imageResource(R.drawable.raccoon), null, Modifier.fillMaxSize(),
                    filterQuality = FilterQuality.None)
                Image(ImageBitmap.imageResource(R.drawable.paw), null,
                    Modifier.absoluteOffset(x = 30.dp, y = 122.dp).size(48.dp, 60.dp)
                        .graphicsLayer { rotationZ = wave; transformOrigin = TransformOrigin(0.5f, 1f) },
                    filterQuality = FilterQuality.None)
            }
        }
        Text(tr("أهلاً $name! 👋", "Hi $name! 👋", "Salut $name ! 👋"),
            style = MaterialTheme.typography.headlineLarge, color = Color(0xFF3A2466), textAlign = TextAlign.Center)
    }
}
