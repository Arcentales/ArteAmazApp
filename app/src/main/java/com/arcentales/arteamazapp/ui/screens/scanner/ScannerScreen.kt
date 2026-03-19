package com.arcentales.arteamazapp.ui.screens.scanner

import android.Manifest
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.arcentales.arteamazapp.domain.model.ScanResult
import com.arcentales.arteamazapp.ui.theme.*
import com.arcentales.arteamazapp.ui.viewmodel.TicketViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun ScannerScreen(
    eventId: String,
    onBack: () -> Unit,
    vm: TicketViewModel = hiltViewModel()
) {
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val scanResult  by vm.scanResult.collectAsState()
    val isLoading   by vm.isLoading.collectAsState()
    var lastScanned by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (!cameraPermission.status.isGranted) cameraPermission.launchPermissionRequest()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escanear Ticket", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SuperficieOscura)
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {

            if (!cameraPermission.status.isGranted) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.CameraAlt, null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(12.dp))
                    Text("Se necesita permiso de cámara",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { cameraPermission.launchPermissionRequest() }) {
                        Text("Conceder permiso")
                    }
                }
            } else {
                CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    onQrDetected = { code ->
                        if (code != lastScanned && !isLoading) {
                            lastScanned = code
                            vm.scanTicket(code)
                        }
                    }
                )

                // Marco de escaneo
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ScanFrame()
                }

                Text(
                    text = "Apunta al código QR del ticket",
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 120.dp)
                        .background(Color.Black.copy(alpha = .5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (isLoading) {
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Verde80)
                }
            }
        }
    }

    scanResult?.let { result ->
        ScanResultDialog(result = result, onDismiss = {
            vm.clearScanResult()
            lastScanned = ""
        })
    }
}

// ── Marco decorativo ──────────────────────────────────────────────────────────

@Composable
private fun ScanFrame() {
    Box(Modifier.size(240.dp)) {
        val stroke = 3.dp
        val len    = 36.dp
        val color  = Verde80

        // top-left
        Box(Modifier.align(Alignment.TopStart)) {
            Divider(color = color, thickness = stroke, modifier = Modifier.width(len))
            Divider(color = color, thickness = stroke, modifier = Modifier.height(len).width(stroke))
        }
        // top-right
        Box(Modifier.align(Alignment.TopEnd)) {
            Divider(color = color, thickness = stroke, modifier = Modifier.width(len).align(Alignment.TopEnd))
            Divider(color = color, thickness = stroke, modifier = Modifier.height(len).width(stroke).align(Alignment.TopEnd))
        }
        // bottom-left
        Box(Modifier.align(Alignment.BottomStart)) {
            Divider(color = color, thickness = stroke, modifier = Modifier.width(len).align(Alignment.BottomStart))
            Divider(color = color, thickness = stroke, modifier = Modifier.height(len).width(stroke))
        }
        // bottom-right
        Box(Modifier.align(Alignment.BottomEnd)) {
            Divider(color = color, thickness = stroke, modifier = Modifier.width(len).align(Alignment.BottomEnd))
            Divider(color = color, thickness = stroke, modifier = Modifier.height(len).width(stroke).align(Alignment.BottomEnd))
        }
    }
}

// ── Diálogo de resultado ──────────────────────────────────────────────────────

@Composable
fun ScanResultDialog(result: ScanResult, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (result.success) ColorExito else ColorError,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Text(
                text = if (result.success) "Ticket Válido" else "Ticket Inválido",
                color = if (result.success) ColorExito else ColorError,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (result.attendeeName.isNotBlank()) Text("Asistente: ${result.attendeeName}")
                Text(result.message)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (result.success) ColorExito else ColorError
                )
            ) { Text("OK") }
        },
        containerColor = SuperficieMedia
    )
}

// ── CameraX con coroutines (sin ListenableFuture) ─────────────────────────────

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onQrDetected: (String) -> Unit
) {
    val context        = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope          = rememberCoroutineScope()
    val analyzer       = remember { Dispatchers.Default.asExecutor() }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)

            scope.launch {
                // ✅ .await() de kotlinx-coroutines-guava — sin ListenableFuture manual
                val cameraProvider = withContext(Dispatchers.IO) {
                    ProcessCameraProvider.getInstance(ctx).await()
                }

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val barcodeScanner = BarcodeScanning.getClient()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analyzer) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val image = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                barcodeScanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        barcodes
                                            .firstOrNull { it.format == Barcode.FORMAT_QR_CODE }
                                            ?.rawValue
                                            ?.let { onQrDetected(it) }
                                    }
                                    .addOnCompleteListener { imageProxy.close() }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            previewView
        }
    )
}