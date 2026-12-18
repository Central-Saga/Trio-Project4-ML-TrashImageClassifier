package com.trio.trashlens.ui.scan

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trio.trashlens.domain.model.RejectionReason
import com.trio.trashlens.domain.model.WastePrediction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SCREEN_PADDING = 24
private const val CONTENT_SPACING = 16
private const val TITLE_SIZE = 24
private const val SUBTITLE_SIZE = 18
private const val BODY_SIZE = 16
private const val CAPTION_SIZE = 12

@Composable
fun ScanScreen(
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pendingCameraUri = remember { mutableStateOf<Uri?>(null) }

    val pickMediaLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            uri?.let { selected -> scope.launch { classify(context, selected, viewModel) } }
        }

    val takePictureLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture(),
        ) { success ->
            val uri = pendingCameraUri.value
            pendingCameraUri.value = null
            if (success && uri != null) {
                scope.launch { classify(context, uri, viewModel) }
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(SCREEN_PADDING.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                modifier = Modifier.padding(CONTENT_SPACING.dp),
                verticalArrangement = Arrangement.spacedBy(CONTENT_SPACING.dp),
            ) {
                Text(
                    text = "Pemindaian Sampah",
                    fontSize = TITLE_SIZE.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                when (val state = uiState) {
                    is ScanUiState.Idle ->
                        IdleContent(
                            onPickGallery = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onTakePhoto = {
                                val uri = createCameraUri(context)
                                pendingCameraUri.value = uri
                                takePictureLauncher.launch(uri)
                            },
                        )

                    is ScanUiState.Loading ->
                        Text(
                            text = "Menganalisis gambar...",
                            textAlign = TextAlign.Center,
                            fontSize = BODY_SIZE.sp,
                        )

                    is ScanUiState.Success ->
                        ResultContent(
                            prediction = state.prediction,
                            isLowConfidence = false,
                        )

                    is ScanUiState.LowConfidence ->
                        ResultContent(
                            prediction = state.prediction,
                            isLowConfidence = true,
                        )

                    is ScanUiState.Rejected -> RejectedContent(reason = state.reason)

                    is ScanUiState.Error -> ErrorCard(message = state.message)
                }

                if (uiState is ScanUiState.Success || uiState is ScanUiState.LowConfidence) {
                    Button(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Pindai Lagi")
                    }
                } else if (uiState is ScanUiState.Rejected || uiState is ScanUiState.Error) {
                    Button(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleContent(
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
) {
    Text(
        text = "Pilih foto dari galeri atau ambil dari kamera",
        textAlign = TextAlign.Center,
        fontSize = BODY_SIZE.sp,
    )
    Spacer(modifier = Modifier.height(CONTENT_SPACING.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onPickGallery,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Pilih dari Galeri")
        }
        Button(
            onClick = onTakePhoto,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Ambil Foto")
        }
    }
}

@Composable
private fun ResultContent(
    prediction: WastePrediction,
    isLowConfidence: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = if (isLowConfidence) Color(0xFFFFF3D8) else Color(0xFFEAF3EE),
            ),
    ) {
        Column(
            modifier = Modifier.padding(CONTENT_SPACING.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (isLowConfidence) "Keyakinan Di Bawah Ambang" else "Hasil Klasifikasi",
                fontWeight = FontWeight.Bold,
                fontSize = SUBTITLE_SIZE.sp,
            )
            Text(
                text = "Kategori: ${prediction.label.replaceFirstChar { it.uppercase() }}",
                fontSize = BODY_SIZE.sp,
            )
            Text(
                text = "Keyakinan: ${formatPercent(prediction.confidence)}",
                fontSize = BODY_SIZE.sp,
            )
            prediction.scores.entries
                .sortedByDescending { it.value }
                .take(3)
                .forEach { (label, score) ->
                    Text(
                        text = "$label: ${formatPercent(score)}",
                        fontSize = CAPTION_SIZE.sp,
                        color = Color(0xFF68766F),
                    )
                }
        }
    }
}

@Composable
private fun RejectedContent(reason: RejectionReason) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D8)),
    ) {
        Column(
            modifier = Modifier.padding(CONTENT_SPACING.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Gambar Ditolak",
                fontWeight = FontWeight.Bold,
                fontSize = SUBTITLE_SIZE.sp,
            )
            Text(
                text = reason.toUserMessage(),
                fontSize = BODY_SIZE.sp,
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDECEA)),
    ) {
        Column(
            modifier = Modifier.padding(CONTENT_SPACING.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Terjadi Kesalahan",
                fontWeight = FontWeight.Bold,
                fontSize = SUBTITLE_SIZE.sp,
            )
            Text(
                text = message,
                fontSize = BODY_SIZE.sp,
            )
        }
    }
}

private fun RejectionReason.toUserMessage(): String =
    when (this) {
        RejectionReason.EMPTY_INPUT -> "File kosong."
        RejectionReason.INPUT_TOO_LARGE -> "Ukuran file melebihi batas yang diizinkan."
        RejectionReason.INPUT_UNREADABLE -> "Format gambar tidak dikenali."
        RejectionReason.DIMENSION_OUT_OF_RANGE -> "Dimensi gambar di luar batas yang diizinkan."
    }

private fun formatPercent(value: Float): String = "%.1f%%".format(value * 100)

private fun createCameraUri(context: Context): Uri {
    val file =
        java.io.File(
            context.cacheDir,
            "scan_${System.currentTimeMillis()}.jpg",
        )
    return androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
}

private suspend fun classify(
    context: Context,
    uri: Uri,
    viewModel: ScanViewModel,
) {
    val bytes =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        }
    viewModel.classify(bytes)
}
