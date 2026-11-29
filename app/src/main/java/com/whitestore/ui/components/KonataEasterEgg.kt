package com.whitestore.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.whitestore.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object KonataEasterEggState {
    val isActive = mutableStateOf(false)
    val phraseIndex = mutableStateOf(0)

    private var tapCount = 0
    private var lastTapTimeMs = 0L

    val phrases = listOf(
        "чего скачать хочешь?",
        "дай мангу почитать >:(",
        "опять в телефоне сидишь вместо аниме?",
        "шоколадный рогалик сам себя не съест!",
        "о, новая APK? надеюсь без багов~",
        "F-Droid, IzzyOnDroid или RuStore? бери всё!",
        "я не низкая, это экран огромный >:(",
        "*бежит от дедлайнов*",
        "пошли уже смотреть Lucky Star~",
        "пасхалка найдена! +100 к удаче отаку"
    )

    fun registerCreatorTap(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastTapTimeMs > 2500L) {
            tapCount = 0
        }
        lastTapTimeMs = now
        tapCount++
        if (tapCount >= 5) {
            tapCount = 0
            val nextActive = !isActive.value
            isActive.value = nextActive
            if (nextActive) {
                phraseIndex.value = 0
            }
            return true
        }
        return false
    }

    fun nextPhrase() {
        if (phrases.size <= 1) return
        var next = Random.nextInt(phrases.size)
        if (next == phraseIndex.value) {
            next = (phraseIndex.value + 1) % phrases.size
        }
        phraseIndex.value = next
    }

    fun hide() {
        isActive.value = false
    }
}

@Composable
fun KonataRunnerOverlay(
    bottomClearance: Dp,
    modifier: Modifier = Modifier
) {
    val isActive by KonataEasterEggState.isActive
    val phraseIndex by KonataEasterEggState.phraseIndex
    val phrases = KonataEasterEggState.phrases

    AnimatedVisibility(
        visible = isActive,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        val density = LocalDensity.current
        val konataSize = 72.dp
        val bubbleMaxWidth = 220.dp

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = bottomClearance)
        ) {
            val maxWidthPx = with(density) { maxWidth.toPx() }
            val konataSizePx = with(density) { konataSize.toPx() }
            val bubbleWidthPx = with(density) { bubbleMaxWidth.toPx() }
            val speedPxPerSec = with(density) { 125.dp.toPx() }
            val bobAmpPx = with(density) { 7.dp.toPx() }

            var posX by remember { mutableFloatStateOf(0f) }
            var movingRight by remember { mutableStateOf(true) }
            var runPhase by remember { mutableFloatStateOf(0f) }

            LaunchedEffect(isActive, maxWidthPx) {
                if (!isActive) return@LaunchedEffect
                var lastNanos = 0L
                val maxTravel = (maxWidthPx - konataSizePx).coerceAtLeast(1f)
                while (true) {
                    withFrameNanos { frameNanos ->
                        if (lastNanos == 0L) {
                            lastNanos = frameNanos
                        } else {
                            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                            lastNanos = frameNanos

                            val delta = speedPxPerSec * dt
                            if (movingRight) {
                                posX += delta
                                if (posX >= maxTravel) {
                                    posX = maxTravel
                                    movingRight = false
                                }
                            } else {
                                posX -= delta
                                if (posX <= 0f) {
                                    posX = 0f
                                    movingRight = true
                                }
                            }
                            runPhase = (runPhase + dt * 11f) % (2f * PI.toFloat())
                        }
                    }
                }
            }

            LaunchedEffect(isActive) {
                if (!isActive) return@LaunchedEffect
                while (true) {
                    delay(3400L)
                    KonataEasterEggState.nextPhrase()
                }
            }

            val bobOffsetPx = abs(sin(runPhase)) * bobAmpPx
            val tiltDeg = sin(runPhase) * 5f
            val currentPhrase = phrases.getOrElse(phraseIndex) { phrases.first() }
            val bubbleOffsetX = (posX + konataSizePx / 2f - bubbleWidthPx / 2f)
                .coerceIn(with(density) { 8.dp.toPx() }, (maxWidthPx - bubbleWidthPx - with(density) { 8.dp.toPx() }).coerceAtLeast(0f))

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(bubbleOffsetX.roundToInt(), -(konataSizePx + bobOffsetPx * 0.4f).roundToInt()) }
                        .width(bubbleMaxWidth),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .widthIn(max = bubbleMaxWidth)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                KonataEasterEggState.nextPhrase()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = currentPhrase,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Убрать Конату",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { KonataEasterEggState.hide() }
                            )
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.konata),
                    contentDescription = "Коната",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset { IntOffset(posX.roundToInt(), 0) }
                        .size(konataSize)
                        .graphicsLayer {
                            translationY = -bobOffsetPx
                            rotationZ = tiltDeg
                            scaleX = if (movingRight) -1f else 1f
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            KonataEasterEggState.nextPhrase()
                        }
                )
            }
        }
    }
}
