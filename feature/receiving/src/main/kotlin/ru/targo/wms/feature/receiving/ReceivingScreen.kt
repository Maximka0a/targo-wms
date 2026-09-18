package ru.targo.wms.feature.receiving

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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

private const val HW_KEY_LOG_TAG = "ReceivingHwKeys"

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
                barcodeScanner = viewModel.barcodeScanner,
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
    barcodeScanner: BarcodeScanner,
    onBarcodeSubmitted: (String) -> Unit,
    onComplete: () -> Unit
) {
    var barcodeInput by remember { mutableStateOf("") }
    var isBarcodeFieldFocused by remember { mutableStateOf(false) }
    val barcodeFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun submitBarcodeIfPresent() {
        if (barcodeInput.isBlank()) return
        onBarcodeSubmitted(barcodeInput)
        barcodeInput = ""
    }

    // Фокус на поле ввода сразу при открытии экрана — без него ни физический Enter, ни
    // стрелки D-pad не попадут ни в один composable, так как события клавиш в Compose идут
    // через текущий фокус, а не глобально.
    LaunchedEffect(Unit) {
        barcodeFocusRequester.requestFocus()
    }

    // Пока сфокусировано поле ввода, системный Back сначала должен снять фокус (тем самым
    // погасив логически показанную IME), а не сразу выходить с экрана — иначе Android
    // перехватывает первое нажатие Back на скрытие клавиатуры сам, а до popBackStack оно
    // просто не доходит. Как только фокус снят, этот обработчик выключается, и следующий Back
    // штатно уходит в NavHost.
    BackHandler(enabled = isBarcodeFieldFocused) {
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            // Перехват стоит на корне, а не на конкретном поле: события клавиш в Compose идут
            // "туннелем" сверху вниз к текущему фокусу, поэтому здесь виден любой Enter/D-pad
            // независимо от того, что именно сфокусировано ниже по дереву.
            .onPreviewKeyEvent { event -> handleHardwareKeyEvent(event, isBarcodeFieldFocused, focusManager, ::submitBarcodeIfPresent) }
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
            keyboardActions = KeyboardActions(onDone = { submitBarcodeIfPresent() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .focusRequester(barcodeFocusRequester)
                .onFocusChanged { isBarcodeFieldFocused = it.isFocused }
        )

        state.scanError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        state.scanWarning?.let { warning ->
            Text(
                text = warning,
                color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Text(
            text = "Схема склада",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )
        WarehouseMapCanvas(
            cells = WAREHOUSE_ZONE_A_LAYOUT,
            highlightedCellCode = targetCellCode(state.document.lines),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        )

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

/**
 * Enter/NumPad Enter/D-pad Center подтверждают штрихкод, только пока сфокусировано именно поле
 * ручного ввода — иначе они не перехватываются здесь и доходят до реально сфокусированного
 * элемента (например, кнопки "Завершить приёмку", у которой Compose уже штатно обрабатывает
 * Enter/D-pad Center как клик). Стрелки вверх/вниз всегда двигают фокус между полем, строками
 * документа и кнопкой — это и есть навигация списком без касания экрана.
 *
 * Курок сканирования сюда сознательно не заведён: как задокументировано в TECHNICAL_SPEC.md
 * (§1.2), на большинстве прошивок ТСД АТОЛ его нажатие вообще не порождает KeyEvent — оно
 * перехватывается драйвером сканера и приходит как broadcast (см. core:scanner-hw), поэтому
 * `BarcodeScanner.triggerSoftScan()` у HW-реализации не зря пустой. Любые нераспознанные коды
 * клавиш просто логируются, не потребляясь, — это ровно тот самый Key Logger из спеки,
 * подготовка к сверке реального keymap на физическом устройстве, а не угадывание раскладки.
 */
private fun handleHardwareKeyEvent(
    event: KeyEvent,
    isBarcodeFieldFocused: Boolean,
    focusManager: FocusManager,
    submitBarcodeIfPresent: () -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    return when (event.key) {
        Key.DirectionDown -> {
            focusManager.moveFocus(FocusDirection.Down)
            true
        }
        Key.DirectionUp -> {
            focusManager.moveFocus(FocusDirection.Up)
            true
        }
        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
            if (isBarcodeFieldFocused) {
                submitBarcodeIfPresent()
                true
            } else {
                false
            }
        }
        else -> {
            Log.d(
                HW_KEY_LOG_TAG,
                "Unhandled key: keyCode=${event.nativeKeyEvent.keyCode} " +
                    "scanCode=${event.nativeKeyEvent.scanCode}"
            )
            false
        }
    }
}

/**
 * Превью камеры и запрос разрешения — только для CameraX-реализации (обычный смартфон без
 * ТСД). На аппаратном сканере ATOL события уже идут через ReceivingViewModel без какого-либо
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
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            // Строка сама по себе не кликабельна — фокусируемость нужна только затем, чтобы
            // стрелки вверх/вниз с ТСД могли останавливаться на ней при просмотре списка.
            .focusable(interactionSource = interactionSource),
        border = if (isFocused) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = line.sku)
                line.cellCode?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(text = "${line.factQty} / ${line.planQty ?: "—"}")
        }
    }
}
