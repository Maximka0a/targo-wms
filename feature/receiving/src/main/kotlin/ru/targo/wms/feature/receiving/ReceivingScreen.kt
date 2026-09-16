package ru.targo.wms.feature.receiving

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.targo.wms.core.domain.model.DocumentLine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceivingScreen(
    onReceivingComplete: () -> Unit,
    viewModel: ReceivingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Приёмка") }) }
    ) { padding ->
        when (val state = uiState) {
            is ReceivingUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is ReceivingUiState.Loaded -> ReceivingContent(
                modifier = Modifier.padding(padding),
                state = state,
                onBarcodeSubmitted = viewModel::onBarcodeSubmitted,
                onComplete = {
                    viewModel.onCompleteReceiving()
                    onReceivingComplete()
                }
            )
        }
    }
}

@Composable
private fun ReceivingContent(
    modifier: Modifier,
    state: ReceivingUiState.Loaded,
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

        // Ручной ввод штрихкода — временная замена реального BarcodeScanner (HW/CameraX),
        // пока не подключены разрешение камеры и превью. ViewModel уже готова к обоим
        // источникам одинаково — см. onBarcodeSubmitted.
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

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(state.document.lines, key = { it.id }) { line ->
                DocumentLineRow(line)
            }
        }

        Button(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Завершить приёмку")
        }
    }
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
            Text(text = "${line.factQty} / ${line.planQty ?: "—"}")
        }
    }
}
