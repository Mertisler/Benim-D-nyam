package com.loc.benimdunyam.feature.character

import android.graphics.Picture
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.loc.benimdunyam.data.character.CharacterPictureCache
import com.loc.benimdunyam.data.character.CharacterSpec
import com.loc.benimdunyam.data.character.OpenPeepsCatalog
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Kişinin sabit karakteri. [animated] açıkken hafifçe nefes alır ve ara sıra göz kırpar.
 * [face] verilirse karakterin dinlenme yüzü yerine o ifade çizilir (sahneler için).
 */
@Composable
fun CharacterAvatar(
    spec: CharacterSpec,
    modifier: Modifier = Modifier,
    face: String? = null,
    animated: Boolean = true,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val pictures by produceState<Pair<Picture, Picture?>?>(initialValue = null, spec, face, animated) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val catalog = OpenPeepsCatalog.get(context)
                val main = CharacterPictureCache.picture(catalog, spec, face)
                val blink = if (animated && face == null) CharacterPictureCache.picture(catalog, spec, OpenPeepsCatalog.BLINK_FACE) else null
                main to blink
            }.getOrNull()
        }
    }

    var blinking by remember { mutableStateOf(false) }
    if (animated && pictures?.second != null) {
        LaunchedEffect(spec) {
            val r = Random(spec.hashCode())
            while (true) {
                delay(2_600L + r.nextLong(2_800L))
                blinking = true
                delay(140L)
                blinking = false
            }
        }
    }

    val breath = if (animated) {
        val t = rememberInfiniteTransition(label = "nefes")
        t.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "nefes"
        ).value
    } else 0f

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription?.let { this.contentDescription = it } }
    ) {
        val current = pictures?.let { (main, blink) -> if (blinking && blink != null) blink else main }
        if (current != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Omuzlar sabit kalsın diye alt kenardan ölçeklenir.
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        val s = 1f + breath * 0.012f
                        scaleX = s
                        scaleY = s
                        translationY = -breath * size.height * 0.008f
                    }
            ) {
                val k = size.minDimension / CharacterPictureCache.PICTURE_SIZE
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.scale(k, k)
                    canvas.nativeCanvas.drawPicture(current)
                    canvas.nativeCanvas.restore()
                }
            }
        }
    }
}
