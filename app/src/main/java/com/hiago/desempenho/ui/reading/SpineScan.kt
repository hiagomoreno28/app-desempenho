package com.hiago.desempenho.ui.reading

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.hiago.desempenho.data.SpineText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

/** Moldura da lombada, em fração da tela: estreita e alta, no centro. */
private const val FRAME_W = 0.30f
private const val FRAME_H = 0.62f

/**
 * Câmera em tela cheia com a moldura tracejada: a pessoa alinha uma lombada, tira a foto e o texto
 * (título e autor) é lido no próprio celular. [onResult] recebe a busca pronta ("" = não deu para ler).
 */
@Composable
fun SpineScanner(onResult: (String) -> Unit, onDismiss: () -> Unit) {
    // Barras do sistema medidas na janela do app: dentro do Dialog o Android às vezes informa zero,
    // e o botão de tirar a foto ia parar em cima dos botões de navegação do celular.
    val outerContext = LocalContext.current
    val outerDensity = LocalDensity.current
    val appBars = remember {
        outerContext.findActivity()?.window?.decorView
            ?.let { ViewCompat.getRootWindowInsets(it) }
            ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
    }
    val appTop = with(outerDensity) { (appBars?.top ?: 0).toDp() }
    val appBottom = with(outerDensity) { (appBars?.bottom ?: 0).toDp() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val scope = rememberCoroutineScope()
        var reading by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        val capture = remember {
            ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
        }
        val previewView = remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
        LaunchedEffect(Unit) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    provider = future.get()
                } catch (e: Exception) {
                    message = "Não deu para abrir a câmera. Feche e tente de novo."
                }
            }, ContextCompat.getMainExecutor(context))
        }
        DisposableEffect(provider, lifecycleOwner) {
            val p = provider
            if (p != null) {
                try {
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    p.unbindAll()
                    p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                } catch (e: Exception) {
                    message = "Não deu para abrir a câmera. Feche e tente de novo."
                }
            }
            onDispose { p?.unbindAll() }
        }

        val dialogTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val dialogBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val topPad = maxOf(appTop, dialogTop, 24.dp)
        // Sem informação nenhuma, reserva a altura da barra de 3 botões (48 dp).
        val bottomPad = maxOf(appBottom, dialogBottom).let { if (it > 0.dp) it else 48.dp }

        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val density = LocalDensity.current
            val viewW = with(density) { maxWidth.toPx() }
            val viewH = with(density) { maxHeight.toPx() }
            val frameW = viewW * FRAME_W
            val frameH = viewH * FRAME_H
            val frameX = (viewW - frameW) / 2f
            val frameY = (viewH - frameH) / 2f - viewH * 0.04f

            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            Canvas(Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(frameX, frameY),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dash),
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = topPad).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                }
                Text(
                    "Alinhe uma lombada dentro da moldura",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = bottomPad + 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                message?.let {
                    Text(
                        it,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp)
                            .background(Color.Black.copy(alpha = 0.55f), MaterialTheme.shapes.small)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Box(
                    Modifier.size(76.dp).clip(CircleShape)
                        .clickable(enabled = !reading) {
                            reading = true
                            message = null
                            scope.launch {
                                val query = try {
                                    val photo = capture.takePhotoBitmap(context)
                                    withContext(Dispatchers.Default) {
                                        val r = SpineText.cropRect(
                                            viewW.roundToInt(), viewH.roundToInt(), photo.width, photo.height,
                                            frameX.roundToInt(), frameY.roundToInt(), frameW.roundToInt(), frameH.roundToInt(),
                                        )
                                        Bitmap.createBitmap(photo, r[0], r[1], r[2], r[3])
                                    }.let { readSpine(it) }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    ""
                                }
                                reading = false
                                if (query.isBlank()) {
                                    message = "Não consegui ler a lombada. Chegue mais perto, com boa luz, e deixe só um livro na moldura."
                                } else {
                                    onResult(query)
                                }
                            }
                        }
                        .border(4.dp, Color.White, CircleShape).padding(8.dp)
                        .background(if (reading) Color.White.copy(alpha = 0.5f) else Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (reading) CircularProgressIndicator(Modifier.size(28.dp), color = Color.Black, strokeWidth = 3.dp)
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Tira a foto e devolve o bitmap já de pé (girado como aparece na tela). */
private suspend fun ImageCapture.takePhotoBitmap(context: android.content.Context): Bitmap =
    suspendCancellableCoroutine { cont ->
        takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val bmp = image.toBitmap()
                        val deg = image.imageInfo.rotationDegrees
                        cont.resume(if (deg == 0) bmp else bmp.rotated(deg))
                    } catch (e: Exception) {
                        cont.resumeWithException(e)
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resumeWithException(exception)
                }
            },
        )
    }

private fun Bitmap.rotated(degrees: Int): Bitmap =
    Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)

/**
 * Lê o texto da lombada no celular (ML Kit, sem internet). A lombada pode estar escrita de cima
 * para baixo ou de baixo para cima, então tenta as duas (e de pé) e fica com a que leu palavras.
 */
private suspend fun readSpine(crop: Bitmap): String {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        val readings = mutableListOf<List<SpineText.Line>>()
        for (deg in listOf(90, 270, 0)) {
            val img = withContext(Dispatchers.Default) { if (deg == 0) crop else crop.rotated(deg) }
            val text = suspendCancellableCoroutine { cont ->
                recognizer.process(InputImage.fromBitmap(img, 0))
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
            readings += text.textBlocks.flatMap { b ->
                b.lines.map { l -> SpineText.Line(l.text, l.boundingBox?.height() ?: 0) }
            }
        }
        val best = SpineText.best(readings)
        return if (best < 0) "" else SpineText.query(readings[best])
    } finally {
        recognizer.close()
    }
}
