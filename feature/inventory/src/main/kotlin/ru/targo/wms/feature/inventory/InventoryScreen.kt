package ru.targo.wms.feature.inventory

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.targo.wms.core.domain.model.DocumentLine
import ru.targo.wms.core.scanner.api.BarcodeScanner
import ru.targo.wms.core.scanner.camerax.CameraXBarcodeScanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    onInventoryComplete: () -> Unit,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Инвентаризация") }) }
    ) { padding ->
        when (val state = uiState) {
            is InventoryUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is InventoryUiState.Loaded -> InventoryContent(
                modifier = Modifier.padding(padding),
                state = state,
                barcodeScanner = viewModel.barcodeScanner,
                onBarcodeSubmitted = viewModel::onBarcodeSubmitted,
                onComplete = {
                    viewModel.onCompleteInventory()
                    onInventoryComplete()
                }
            )
        }
    }
}

@Composable
private fun InventoryContent(
    modifier: Modifier,
    state: InventoryUiState.Loaded,
    barcodeScanner: BarcodeScanner,
    onBarcodeSubmitted: (String) -> Unit,
    onComplete: () -> Unit
) {
    var barcodeInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(text = state.document.title, style = MaterialTheme.typography.titleMedium)

        CameraScannerSection(barcodeScanner)

        // Ручной ввод остаётся рядом с камерой: полезен для теста без камеры и как fallback,
        // если пользователь не дал разрешение. ViewModel обрабатывает оба источника одинаково.
        OutlinedTextField(
            value = barcodeInput,
            onValueChange = { barcodeInput = it },
            label = { Text("Штрихкод (ручной ввод для теста)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (barcodeInput.isNotBlank()) {
                        onBarcodeSubmitted(barcodeInput)
                        barcodeInput = ""
                    }
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        state.scanError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (state.document.lines.isEmpty()) {
            Text(
                text = "Пока ничего не посчитано — отсканируйте первый товар",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(state.document.lines, key = { it.id }) { line ->
                    DocumentLineRow(line)
                }
            }
        }

        Button(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Завершить инвентаризацию")
        }
    }
}

/**
 * Превью камеры и запрос разрешения — только для CameraX-реализации (обычный смартфон без
 * ТСД). На аппаратном сканере ATOL события уже идут через InventoryViewModel без какого-либо
 * UI здесь — курок сам инициирует decode на уровне драйвера (см. core:scanner-hw).
 */
@Composable
private fun CameraScannerSection(barcodeScanner: BarcodeScanner) {
    if (barcodeScanner !is CameraXBarcodeScanner) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    if (!hasCameraPermission) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = "Для сканирования камерой нужно разрешение",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Разрешить камеру")
            }
        }
        return
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .padding(vertical = 8.dp),
        factory = { viewContext ->
            PreviewView(viewContext).also { previewView ->
                barcodeScanner.bind(lifecycleOwner, previewView.surfaceProvider)
            }
        }
    )
}

@Composable
private fun DocumentLineRow(line: DocumentLine) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = line.sku)
            Text(text = "${line.factQty} шт")
        }
    }
}
