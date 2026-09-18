package ru.targo.wms.feature.inventory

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.targo.wms.core.domain.model.DiscrepancyType
import ru.targo.wms.core.domain.model.LineDiscrepancy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryReviewScreen(
    onReviewComplete: () -> Unit,
    viewModel: InventoryReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Согласование акта") }) }
    ) { padding ->
        when (val state = uiState) {
            is InventoryReviewUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is InventoryReviewUiState.Loaded -> InventoryReviewContent(
                modifier = Modifier.padding(padding),
                state = state,
                onApprove = {
                    viewModel.onApprove()
                    onReviewComplete()
                },
                onReject = {
                    viewModel.onReject()
                    onReviewComplete()
                }
            )
        }
    }
}

@Composable
private fun InventoryReviewContent(
    modifier: Modifier,
    state: InventoryReviewUiState.Loaded,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(text = state.document.title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Акт расхождений — требует решения супервайзера",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(state.act.lines, key = { it.sku }) { line ->
                DiscrepancyLineRow(line)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                Text("Отклонить")
            }
            Button(onClick = onApprove, modifier = Modifier.weight(1f)) {
                Text("Утвердить")
            }
        }
    }
}

@Composable
private fun DiscrepancyLineRow(line: LineDiscrepancy) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = line.sku)
                Text(
                    text = classificationLabel(line.type),
                    style = MaterialTheme.typography.bodySmall,
                    color = classificationColor(line.type)
                )
            }
            Text(text = "${line.factQty} / ${line.planQty ?: "—"}")
        }
    }
}

private fun classificationLabel(type: DiscrepancyType): String = when (type) {
    DiscrepancyType.OK -> "Совпадает"
    DiscrepancyType.SHORTAGE -> "Недостача"
    DiscrepancyType.SURPLUS -> "Излишек"
    DiscrepancyType.UNPLANNED -> "Без плана"
    DiscrepancyType.NOT_FOUND -> "Не найдено"
}

@Composable
private fun classificationColor(type: DiscrepancyType): Color = when (type) {
    DiscrepancyType.OK -> MaterialTheme.colorScheme.onSurfaceVariant
    DiscrepancyType.SHORTAGE, DiscrepancyType.NOT_FOUND -> MaterialTheme.colorScheme.error
    DiscrepancyType.SURPLUS, DiscrepancyType.UNPLANNED -> MaterialTheme.colorScheme.tertiary
}
