# SmartWMS — Инженерное ТЗ v1.0

Мобильный WMS-клиент для ТСД АТОЛ (Smart.Lite / Smart.Slim / Smart.Prime / Smart.Droid) на Android, с fallback-режимом на обычный смартфон.

---

## 1. Ресерч: интеграция со сканером АТОЛ

### 1.1 Broadcast-интерфейс сканирующего модуля

ТСД серии Smart.Lite (SE4710) / Smart.Prime / Smart.Slim(+) и более старые Smart.Droid (LPT-8x) используют не собственный SDK АТОЛ, а переклеенный OEM-сканирующий движок **Xcheng** (типовой китайский сканирующий модуль, который АТОЛ и ряд других брендов ставят под своей маркировкой). Это ключевой факт: **у АТОЛ нет единого проприетарного intent-контракта** — есть настраиваемый сервис "Barcode Utility" / "Scan Service", предустановленный на прошивке, который транслирует результат сканирования как обычный Android broadcast.

Подтверждённые (через документацию интеграторов Saby/СБИС и практику 1С-разработчиков) параметры:

| Параметр | Значение |
|---|---|
| Action | `com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST` |
| Extra (данные) | `EXTRA_BARCODE_DECODING_DATA` (String) |
| Extra (символика) | `EXTRA_BARCODE_DECODING_SYMBOLE` |
| Режим приёма | В системном приложении "Barcode Utility" / "Scan Setting" нужно выставить **Data Receive Method = Broadcast_Event** (а не Keyboard/Clipboard — иначе штрихкод придёт как эмуляция ввода с клавиатуры в EditText, а не как intent) |
| Дополнительно | Явно включить нужные символики (Data Matrix — обязательно для GS1/"Честного знака"), включить все физические клавиши сканирования (Left/Right/Front trigger) |

Есть и более старый общий вариант прошивки: `android.intent.ACTION_DECODE_DATA` с ключом вида `barcode_string` — используется на части бюджетных сборок. **Важно**: точное имя action/extra не гарантированно одинаково между ревизиями Smart.Lite / Slim / Prime / Droid — в системном приложении настроек сканера эти три поля (action, extra data, extra symbology) видны и редактируемы на самом устройстве. Это следует трактовать как конфигурацию, а не хардкодить.

**Архитектурное следствие**: имя action/extra должно быть вынесено в `BuildConfig`/удалённый конфиг (Firestore remote config или локальный settings-экран), а не зашито константой в коде — так как один и тот же APK может попасть на ТСД другой ревизии с иным action.

### 1.2 Аппаратные клавиши и KeyEvent

Официальной документации по кодам клавиш конкретно для АТОЛ в открытом доступе нет (это ожидаемо — на рынке ТСД производители почти никогда не публикуют keymap, он специфичен для прошивки и может отличаться даже между партиями одной модели). Даю честную картину вместо угадывания:

- **Физический курок сканирования (SCAN trigger)**: в большинстве Xcheng-based ТСД нажатие триггера **не порождает KeyEvent для приложения вообще** — оно перехватывается драйвером сканера на уровне ОС/сервиса и сразу инициирует decode, результат которого приходит вашему приложению как broadcast из §1.1. То есть в норме отдельно перехватывать "нажатие курка" не нужно — обрабатывать нужно сам broadcast.
- **Функциональные клавиши на клавиатуре ТСД (F1/F2 и т.п.)** и **Enter** обычно приходят как штатные Android `KeyEvent`:
  - `KeyEvent.KEYCODE_ENTER` (66) или `KEYCODE_NUMPAD_ENTER` (160)
  - `KeyEvent.KEYCODE_F1` (131) / `KEYCODE_F2` (132)
  - D-pad: `KEYCODE_DPAD_UP/DOWN/LEFT/RIGHT` (19/20/21/22), `KEYCODE_DPAD_CENTER` (23)
- Часть моделей мапит боковые программируемые кнопки на **нестандартные scancode**, которые в Android приходят как `KEYCODE_UNKNOWN` — реальный код нужно читать через `KeyEvent.getScanCode()`, а не `getKeyCode()`.

**Рекомендация по риску**: первым шагом bring-up на реальном железе — экран-диагностика "Key Logger", который перехватывает `dispatchKeyEvent` на уровне Activity/Compose и логирует `keyCode + scanCode + action` на любое непойманное нажатие. Без этого шага комплект "F1/F2 = такие-то действия" — предположение, а не факт, и в ТЗ он зафиксирован именно как допущение, подлежащее верификации на конкретной физической единице устройства перед реализацией фичи привязки клавиш.

---

## 2. Аудит стека и узких мест

Стек (Compose + Clean/MVI + Room + Firestore + WorkManager + CameraX fallback) в целом адекватен уровню Middle+/Senior портфолио-проекта. Ниже — конкретные риски из ТЗ и как их закрыть архитектурно, а не патчами.

### 2.1 Утечка `BroadcastReceiver`

Проблема: если receiver регистрируется в `onResume`/singleton без парного `unregister`, либо DI-синглтон держит `Activity Context`, — получаем классическую утечку Activity и дублирующиеся подписки после пересоздания экрана.

**Решение**: не управлять lifecycle receiver'а вручную. Обернуть регистрацию в `callbackFlow`, где `awaitClose { context.unregisterReceiver(receiver) }` вызывается автоматически при отмене подписки:

```kotlin
private fun scanBroadcastFlow(context: Context): Flow<ScanResult> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            intent.getStringExtra(EXTRA_BARCODE_DECODING_DATA)?.let {
                trySend(ScanResult(it, resolveSymbology(intent), Instant.now(), ScanSource.HARDWARE_ENGINE))
            }
        }
    }
    val filter = IntentFilter(ACTION_BARCODE_DECODING_BROADCAST)
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    awaitClose { context.unregisterReceiver(receiver) }
}
```

Время жизни receiver'а становится равным времени жизни подписчика (`ViewModel.viewModelScope`), а не требует ручной бухгалтерии `onStart/onStop`. Использовать **Application Context**, никогда Activity Context, в самом сканер-модуле; `RECEIVER_NOT_EXPORTED` обязателен на API 33+/targetSdk 34.

### 2.2 `MapView` (визуализация склада/ячеек)

Если под "MapView" имеется в виду визуализация схемы склада/ячеек (а не гео-карта) — рекомендация: **не использовать реальный MapView вообще**. Складская схема — это статичная/интерактивная сетка ячеек, для неё избыточен полный жизненный цикл `MapView` (`onCreate/onStart/onResume/onPause/onStop/onDestroy/onLowMemory/onSaveInstanceState`), который в Compose легко забыть прокинуть через `AndroidView` и получить утечку GL-контекста. Вместо этого — кастомная схема на `Canvas` в Compose (ячейки как прямоугольники/сетка, hit-testing через `pointerInput`) — нет чужого lifecycle, нет утечки, лучше производительность на слабом ТСД.

Если геокарта всё же нужна (маловероятно для WMS) — обязательный паттерн: `DisposableEffect(Unit) { onDispose { mapView.onDestroy() } }` и полный проброс остальных колбэков через `LifecycleEventObserver`.

### 2.3 Рекомпозиции при потоковом сканировании

Пикер может сканировать 1–2 позиции в секунду — при наивной реализации (весь список строк в одном `mutableStateOf<List<Line>>`, пересоздаваемом целиком) это гарантированный джанк на слабом ТСД.

Меры:
- Стабильные модели: `@Immutable data class ReceivingLine(...)`, обязательный `key = { it.id }` в `LazyColumn`.
- В ViewModel — `StateFlow`, собираемый через `collectAsStateWithLifecycle()` (не `collectAsState()` — иначе сбор продолжается в фоне и жрёт CPU на выключенном экране).
- Room DAO с `Flow`-запросами уже эмитит на IO — добавить `distinctUntilChanged()`, чтобы одинаковые эмиссии (например, повторный такой же снапшот после локальной транзакции) не триггерили recomposition вхолостую.
- Дедупликация дребезга триггера: если курок ТСД удерживается, декодер может отдать один и тот же штрихкод несколько раз подряд за миллисекунды — гейт на уровне domain-слоя ("тот же код за < N мс — игнорировать"), а не на UI.
- Тяжёлую работу (запись в Room, разрешение SKU) — не в UI-потоке; UI обновляется оптимистично по `StateFlow`, а не синхронным пере-запросом всей таблицы на каждый скан.

### 2.4 Гонки данных в оффлайн-очереди

Это самое опасное место в оффлайн-first WMS — если не сделать правильно, будет "потерянный товар" на реальном складе.

Проблемы и решения:

1. **Конкурентная правка одной и той же строки документа локально и воркером синхронизации** → не мутировать "текущее состояние" строки напрямую из двух мест. Использовать **outbox-таблицу** (event log мутаций: `SyncOperationEntity(id, entityType, entityId, payload, createdAt, status)`), обрабатываемую строго FIFO **на документ** через `WorkManager.enqueueUniqueWork(documentId, APPEND_OR_REPLACE, ...)` — операции над одним документом никогда не уходят параллельно или не по порядку.
2. **Дубликат записи при ретрае WorkManager** (Firestore принял запись, но ack до приложения не дошёл из-за обрыва/смерти процесса) → каждая операция в outbox несёт `operationId` (UUID), запись в Firestore идёт идемпотентно: `set(..., merge = true)` с детерминированным document id (`"${docId}_${lineId}"`), либо явная проверка `syncedOperations/{operationId}` в той же транзакции. Не использовать `FieldValue.increment()` для количеств без гарантии идемпотентности повтора — хранить итоговый факт + id мутации для дедупликации, а не дельту с "надеждой", что ретрая не будет.
3. **Единый экземпляр Room** (`@Singleton` через Hilt), доступ только через `suspend`/`Flow` DAO — никакого `runBlocking` на главном потоке из receiver-коллбэка.
4. **Рассинхронизация времени между устройствами** — при записи мутации использовать `FieldValue.serverTimestamp()` как источник истины для итогового порядка, локальный `createdAtLocal` — только для оффлайн-сортировки до момента подтверждения записи. Актуально, если два ТСД одновременно работают по одной накладной: последняя абсолютная запись "победителем" — опасный паттерн, лучше — аддитивные операции (дельты факта, а не перезапись общего factQty), сверяемые на сервере.

---

## 3. Многомодульная архитектура

```
:app
 ├─ depends on: все :feature:*, :core:navigation, :core:designsystem
 │
:feature:receiving        (Приемка План/Факт)
:feature:inventory        (Свободная инвентаризация)
:feature:documents        (список задач/документов)
:feature:settings
 ├─ each depends on: :core:domain, :core:ui, :core:designsystem,
 │                    :core:scanner-api, :core:feedback-api, :core:navigation-api
 │  (features НЕ зависят друг от друга и НЕ знают о core:data/core:database напрямую)
 │
:core:domain               (use cases, repository-интерфейсы, доменные модели — чистый Kotlin/JVM, без Android SDK)
:core:data                 (реализации репозиториев, offline-outbox, маппинг) — depends on :core:domain, :core:database, :core:network
:core:database              (Room: Entities, DAO, миграции)
:core:network               (Firestore DTO + источники данных)
:core:sync                  (WorkManager Workers) — depends on :core:data, :core:domain
:core:scanner-api           (interface BarcodeScanner, модели ScanResult/ScannerEvent — без деталей реализации)
:core:scanner-hw            (impl: BroadcastReceiver / Xcheng intent) — depends on :core:scanner-api
:core:scanner-camerax       (impl: CameraX + ML Kit) — depends on :core:scanner-api
:core:feedback-api          (interface FeedbackPlayer)
:core:feedback-impl         (SoundPool + Vibrator) — depends on :core:feedback-api
:core:designsystem          (Compose Material3 тема, D-pad focus-утилиты)
:core:ui                    (общие composable, без бизнес-логики)
:core:common                (Result/Either-обёртки, Dispatchers, extensions)
```

Правила, исключающие цикличность:
- Стрелки зависимостей идут только "вниз" — `feature → core:domain/scanner-api/feedback-api`, никогда `core:domain → feature`.
- `:core:domain` не знает о Room/Firestore/Android — только интерфейсы репозиториев и use cases; конкретную связку выбирает DI-граф в `:app`.
- `:core:data` не знает о `:core:scanner-*` — сканер отдаёт «сырые» коды через feature/ViewModel, который вызывает use case из `:core:domain`; данные остаются агностичны к источнику штрихкода.
- Выбор HW vs CameraX реализации — **не через build-flavor**, а через рантайм-детект (проверка наличия сервиса Xcheng через `PackageManager`, либо allowlist `Build.MANUFACTURER/MODEL`), так как один и тот же APK ставится и на ТСД, и на обычный смартфон. DI-модуль в `:app` биндит нужную реализацию `BarcodeScanner` по результату этой проверки на старте процесса.

---

## 4. Бизнес-логика ключевых сценариев

### 4.1 Приемка по накладной (План/Факт)

1. Синхронизация накладной из Firestore в Room: шапка документа + плановые строки (SKU, ожидаемое количество, ед. измерения). Один SKU может иметь несколько штрихкодов (штука/короб/паллета) — таблица `BarcodeMapping(barcode, sku, uom, multiplier)`, поддержка GS1-128 (парсинг AI: партия, срок годности, вес).
2. Сканирование → резолв SKU → инкремент `factQty` соответствующей строки локальной транзакцией Room, feedback "успех" (короткая вибро + звук).
3. Нераспознанный штрихкод (нет ни в плане, ни в справочнике) → отдельный feedback "ошибка", предложение: отложить / зарегистрировать как незапланированный излишек (уходит в акт расхождений автоматически).
4. Превышение плана сверх настраиваемого допуска → предупреждение (soft-warn или hard-stop — политика склада), строка помечается `SURPLUS`.
5. Документ переживает перезапуск приложения (Room — источник истины), статус `IN_PROGRESS` до явного завершения.
6. Завершение → расчёт диффа по каждой строке: `OK / SHORTAGE (факт < план) / SURPLUS (факт > план) / UNPLANNED (факт без плана) / NOT_FOUND (план без факта)`.
7. Если расхождения есть — генерируется **Акт расхождений** (неизменяемый снапшот: шапка + список диффов), пишется в Room и ставится в outbox на синхронизацию. Если расхождений нет — документ закрывается статусом `COMPLETED_MATCH`.
8. Синхронизация в Firestore — асинхронно через WorkManager, UI никогда не блокируется на сети.

### 4.2 Свободная инвентаризация

Отличие от приёмки: нет заранее заданного "плана" — пользователь выбирает область (зона/диапазон ячеек/произвольно) и сканирует всё физически присутствующее.

1. Старт сессии инвентаризации: `sessionId`, область подсчёта, `startedAt`, статус `OPEN`.
2. Каждый скан → резолв SKU → ввод количества (по умолчанию 1, либо ручной ввод с физической клавиатуры для крупных партий) → строка `CountedLine(sku, cellCode, qty, scannedAt, deviceId)`, ключ — пара `(sku, cellCode)`, а не только SKU (одна позиция легитимно может быть в нескольких ячейках).
3. Опциональный режим "слепого счёта" (не показывать текущий системный остаток во время подсчёта) — включаемый флаг для честности пересчёта.
4. Завершение сессии → сравнение агрегатов `CountedLine` с текущим снапшотом системного остатка (SKU × ячейка) на момент закрытия → тот же классификатор диффа, что и в приёмке.
5. **Архитектурно важно**: генерация акта расхождений — это одна и та же чистая функция в `:core:domain`, переиспользуемая обоими фичами:
   ```kotlin
   fun interface GenerateDiscrepancyActUseCase {
       operator fun invoke(planned: List<StockLine>, actual: List<StockLine>): DiscrepancyAct
   }
   ```
   Для приёмки `planned` — строки накладной, для инвентаризации — снапшот системных остатков. Сама логика диффа не должна знать, из какого сценария она вызвана.
6. Акт инвентаризации требует явного подтверждения супервайзером перед применением корректировок к официальным остаткам (`PENDING_REVIEW → APPROVED | REJECTED`) — в отличие от приёмки, где акт носит фиксирующий, а не корректирующий характер.

---

## 5. Контракт ядра сканирования

```kotlin
// :core:scanner-api

data class ScanResult(
    val rawValue: String,
    val symbology: BarcodeSymbology,
    val scannedAt: Instant,
    val source: ScanSource
)

enum class BarcodeSymbology { EAN13, EAN8, CODE128, CODE39, QR, DATAMATRIX, GS1_128, UNKNOWN }
enum class ScanSource { HARDWARE_ENGINE, CAMERA_ML_KIT }

enum class ScanErrorReason { DECODE_FAILED, TIMEOUT, PERMISSION_DENIED, HARDWARE_NOT_FOUND }

sealed interface ScannerEvent {
    data class Success(val result: ScanResult) : ScannerEvent
    data class Error(val reason: ScanErrorReason) : ScannerEvent
    data object EngineUnavailable : ScannerEvent
}

sealed interface ScannerState {
    data object Idle : ScannerState
    data object Scanning : ScannerState
    data object Disabled : ScannerState
}

interface BarcodeScanner {
    /** replay = 0, extraBufferCapacity — чтобы не блокировать поток BroadcastReceiver/Analyzer при backpressure. */
    val events: SharedFlow<ScannerEvent>
    val state: StateFlow<ScannerState>

    fun startScanning()
    fun stopScanning()
    /** Программный триггер — например, экранная кнопка "Сканировать" в fallback-режиме CameraX. */
    fun triggerSoftScan()
    fun release()
}
```

Ключевые решения контракта:
- `events` — `SharedFlow`, а не `StateFlow`: каждый скан — это дискретное событие, а не состояние (повторный такой же штрихкод не должен "схлопываться" как неизменившееся состояние).
- `state` — отдельный `StateFlow`, чтобы UI мог показать индикатор "сканер недоступен" независимо от потока событий.
- Обе реализации (`:core:scanner-hw`, `:core:scanner-camerax`) регистрируют свои ресурсы (`BroadcastReceiver` / `ImageAnalysis.Analyzer`) внутри `callbackFlow`, привязывая их время жизни к подписке — см. §2.1.
- Выбор реализации — через Hilt `@Binds` в модуле `:app`, определяется рантайм-проверкой устройства при старте процесса (см. §3).

---

## 6. План разработки по спринтам

| Спринт | Содержание | Результат |
|---|---|---|
| **0. Bootstrap** | Version catalog (`libs.versions.toml`), convention-plugins (`build-logic`), пустой граф модулей из §3, Hilt-wiring, Compose-тема, CI (lint/detekt) | Пустой навигируемый каркас собирается и ставится на ТСД + эмулятор |
| **1. Данные** | Room-схема (товары, документы, строки, outbox), доменные модели, Firestore data source, offline-first репозитории (Room — SSOT), скрипт сидирования тестовых данных | Локальная БД + синхронизация "снизу вверх" без UI |
| **2. Сканер и Feedback** | `:core:scanner-api`, HW-реализация (`callbackFlow` + `BroadcastReceiver`, §1.1/§2.1), CameraX+ML Kit реализация, рантайм-детект устройства, `:core:feedback` (SoundPool+Vibrator), экран-диагностика KeyEvent logger (§1.2) | На реальном ТСД подтверждён рабочий intent-контракт и keymap |
| **3. Приемка** | Экран План/Факт, D-pad + аппаратные клавиши (Enter — подтвердить, F1/F2 — быстрые действия), интеграция сканера, генерация акта расхождений, запись в outbox | Первый полный бизнес-сценарий end-to-end (оффлайн) |
| **4. Инвентаризация + синхронизация** | Сессии подсчёта, режим слепого счёта, переиспользование `GenerateDiscrepancyActUseCase`, поток подтверждения супервайзером, `WorkManager` sync-worker (unique work на документ, идемпотентные записи, backoff) | Оба сценария работают оффлайн и синхронизируются в Firestore |
| **5. Устойчивость и полировка** | Тесты на гонки в outbox, перф-проход по Compose (стабильные ключи, лишние recomposition), безопасная схема склада на Canvas (§2.2), инструментальные тесты на реальном ТСД, README/демо для портфолио | Готовый релизный кандидат |

---

## Открытые риски / допущения, требующие проверки на железе

1. Точное имя `action`/`extra` intent'а сканера должно быть подтверждено на конкретной физической единице ТСД перед хардкодом дефолтного значения (см. §1.1) — закладывать конфигурируемость с первого спринта.
2. Keymap функциональных/программируемых клавиш не документирован производителем публично — обязателен экран-диагностика перед реализацией фич, завязанных на F1/F2/боковые кнопки (см. §1.2).
