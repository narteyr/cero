package com.crunchy.cero.ui.screens.receipt

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.ListRow
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptCapture(
    trigger: Int,
    newPhotoUri: () -> Uri,
    onImage: (Uri) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnImage by rememberUpdatedState(onImage)
    val currentOnCancel by rememberUpdatedState(onCancel)
    var showFallback by rememberSaveable { mutableStateOf(false) }
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }

    val scanner = remember {
        GmsDocumentScanning.getClient(
            GmsDocumentScannerOptions.Builder()
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()
        )
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages?.firstOrNull()?.imageUri
        } else {
            null
        }
        if (uri != null) currentOnImage(uri) else currentOnCancel()
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingPhoto?.let(Uri::parse)
        pendingPhoto = null
        if (saved && uri != null) currentOnImage(uri) else currentOnCancel()
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) currentOnImage(uri) else currentOnCancel()
    }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val activity = context.findActivity()
        val sender = try {
            if (activity == null) null else scanner.getStartScanIntent(activity).await()
        } catch (e: Exception) {
            null
        }
        if (sender != null) {
            scanLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            showFallback = true
        }
    }

    if (showFallback) {
        val colors = CeroTheme.colors
        ModalBottomSheet(
            onDismissRequest = {
                showFallback = false
                currentOnCancel()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.background,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.screenMargin)
                    .padding(bottom = Spacing.lg),
            ) {
                Text(
                    text = stringResource(R.string.receipt_capture_title),
                    style = CeroTheme.type.body,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = Spacing.sm),
                )
                ListRow(
                    height = 56.dp,
                    onClick = {
                        showFallback = false
                        val uri = newPhotoUri()
                        pendingPhoto = uri.toString()
                        photoLauncher.launch(uri)
                    },
                    leading = {},
                ) {
                    Text(text = stringResource(R.string.receipt_take_photo), style = CeroTheme.type.body, color = colors.textPrimary)
                }
                ListRow(
                    height = 56.dp,
                    onClick = {
                        showFallback = false
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    leading = {},
                ) {
                    Text(text = stringResource(R.string.receipt_choose_photo), style = CeroTheme.type.body, color = colors.textPrimary)
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
