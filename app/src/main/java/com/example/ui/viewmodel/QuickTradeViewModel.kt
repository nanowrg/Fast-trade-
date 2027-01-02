package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.BitgetSigner
import com.example.data.network.BitunixSigner
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.BitgetRepository
import com.example.data.repository.BitunixRepository
import com.example.data.repository.ExchangeApiException
import com.example.data.repository.ExchangeGateway
import com.example.data.sync.EquitySyncScheduler
import com.example.domain.math.EquityHistoryTracker
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.AppIconStyle
import com.example.domain.model.CalculationOutcome
import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ClosedTradeDelta
import com.example.domain.model.ContractSpec
import com.example.domain.model.EquityPoint
import com.example.domain.model.EquityRange
import com.example.domain.model.ExchangeId
import com.example.domain.model.ExposedRiskSummary
import com.example.domain.model.LogEntry
import com.example.domain.model.LogLevel
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrderCalculationRequest
import com.example.domain.model.OrderCalculationResult
import com.example.domain.model.PendingOrder
import com.example.domain.model.PositionPricePoint
import com.example.domain.model.RiskTier
import com.example.domain.model.TradeDirection
import com.example.launcher.LauncherIconManager
import com.example.notifications.TradeAlertNotifier
import com.example.ui.theme.TerminalThemePreset
import com.example.ui.theme.TerminalThemes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TickerStatus {
  CONNECTING,
  LIVE,
  RATE_LIMITED,
  ERROR,
}

enum class MainTab {
  TRADE,
  OPERATIONS,
}

data class TradeAlertBanner(
  val id: Long,
  val title: String,
  val message: String,
  val isStopLoss: Boolean,
  val timestamp: String,
)

data class InlineTradeStatus(
  val level: LogLevel,
  val message: String,
)

data class QuickTradeUiState(
  val activeTab: MainTab = MainTab.TRADE,
  val selectedExchange: ExchangeId = ExchangeId.BITGET,
  val selectedTheme: TerminalThemePreset = TerminalThemes.byId("obsidian_pulse"),
  val selectedIconStyle: AppIconStyle = AppIconStyle.DEFAULT,
  val iconStyleStatusMessage: String? = null,
  val alertsEnabled: Boolean = true,
  val backgroundSyncEnabled: Boolean = true,
  val activeAlertBanner: TradeAlertBanner? = null,
  val availableBalanceUsdt: Double? = null,
  val accountSyncError: String? = null,
  val accountLiveEquityUsdt: Double? = null,
  val accountUnrealizedPnl: Double = 0.0,
  val posMode: String = "one_way_mode",
  val isBalanceLoading: Boolean = false,
  val equityHistory: List<EquityPoint> = emptyList(),
  val equityRange: EquityRange = EquityRange.SESSION,
  val isEquityCurveExpanded: Boolean = false,
  val openPositions: List<OpenPosition> = emptyList(),
  val positionPriceHistory: Map<String, List<PositionPricePoint>> = emptyMap(),
  val positionCandles: Map<String, List<CandlePoint>> = emptyMap(),
  val positionChartTimeframes: Map<String, ChartTimeframe> = emptyMap(),
  val loadingCandlePositionIds: Set<String> = emptySet(),
  val pendingOrders: List<PendingOrder> = emptyList(),
  val pendingSymbolPrices: Map<String, Double> = emptyMap(),
  val closingPositionIds: Set<String> = emptySet(),
  val cancelingOrderIds: Set<String> = emptySet(),
  val positionToConfirmClose: OpenPosition? = null,
  val contracts: List<ContractSpec> = emptyList(),
  val selectedPair: String = "BTCUSDT",
  val favoritePairs: Set<String> = UserPreferencesRepository.DEFAULT_BITGET_FAVORITES,
  val livePrice: Double? = null,
  val liveBestBid: Double? = null,
  val liveBestAsk: Double? = null,
  val change24hPct: Double? = null,
  val tickerStatus: TickerStatus = TickerStatus.CONNECTING,
  val entryPriceInput: String = "",
  val stopLossInput: String = "",
  val riskPctInput: String = "2",
  val riskPresets: List<String> = UserPreferencesRepository.DEFAULT_RISK_PRESETS,
  val riskPresetInputs: List<String> = UserPreferencesRepository.DEFAULT_RISK_PRESETS,
  val riskPresetsStatusMessage: String? = null,
  val safetyBufferOffsetPct: Double = 0.0,
  val safetyBufferStatusMessage: String? = null,
  val btcReferencePrice: Double? = null,
  val calculationResult: OrderCalculationResult? = null,
  val executionWarning: String? = null,
  val lastInlineStatus: InlineTradeStatus? = null,
  val isCalculating: Boolean = false,
  val isConfirmModalVisible: Boolean = false,
  val isExecuting: Boolean = false,
  val isPairSheetVisible: Boolean = false,
  val isSettingsOpen: Boolean = false,
  // Bitget credential inputs
  val apiKeyInput: String = "",
  val secretKeyInput: String = "",
  val passphraseInput: String = "",
  val credentialsStatusMessage: String? = null,
  val hasBitgetCredentials: Boolean = BitgetSigner.hasValidCredentials(),
  // Bitunix credential inputs
  val bitunixApiKeyInput: String = "",
  val bitunixSecretKeyInput: String = "",
  val bitunixStatusMessage: String? = null,
  val hasBitunixCredentials: Boolean = BitunixSigner.hasValidCredentials(),
  val logs: List<LogEntry> = emptyList(),
) {
  val selectedContract: ContractSpec?
    get() = contracts.firstOrNull { it.symbol == selectedPair }

  val hasActiveCredentials: Boolean
    get() =
      when (selectedExchange) {
        ExchangeId.BITGET -> hasBitgetCredentials
        ExchangeId.BITUNIX -> hasBitunixCredentials
      }

  val totalUnrealizedPnl: Double
    get() =
      if (openPositions.isNotEmpty()) openPositions.sumOf { it.unrealizedPnl }
      else accountUnrealizedPnl

  val latestOpenPosition: OpenPosition?
    get() = openPositions.maxByOrNull { it.openedAtMillis } ?: openPositions.lastOrNull()

  /**
   * Real-time displayed available balance: reflects live unrealized PnL fluctuations
   * continuously while preserving raw [availableBalanceUsdt] for order margin math.
   */
  val displayedBalanceUsdt: Double?
    get() =
      availableBalanceUsdt?.let { base ->
        val pnl = totalUnrealizedPnl
        if (openPositions.isNotEmpty() || abs(pnl) > 0.0) base + pnl else base
      }

  val totalAccountEquityUsdt: Double?
    get() =
      accountLiveEquityUsdt
        ?: availableBalanceUsdt?.let { base ->
          base + openPositions.sumOf { it.marginUsed + it.unrealizedPnl }
        }

  val exposedRiskSummary: ExposedRiskSummary?
    get() =
      EquityHistoryTracker.computeExposedRisk(
        positions = openPositions,
        referenceBalanceUsdt = totalAccountEquityUsdt ?: availableBalanceUsdt,
      )
}

class QuickTradeViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val bitgetRepo = BitgetRepository()
  private val bitunixRepo = BitunixRepository()
  private val preferences = UserPreferencesRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(QuickTradeUiState())
  val uiState: StateFlow<QuickTradeUiState> = _uiState.asStateFlow()

  private val riskTierCache = mutableMapOf<String, List<RiskTier>>()
  private val contractsMapCache = mutableMapOf<ExchangeId, Map<String, ContractSpec>>()
  private val closedDeltasByExchange = mutableMapOf<ExchangeId, List<ClosedTradeDelta>>()
  private val sessionEquityByExchange = mutableMapOf<ExchangeId, MutableList<EquityPoint>>()
  private val lastPersistedEquityAtByExchange = mutableMapOf<ExchangeId, Long>()
  private val lastPersistedEquityValByExchange = mutableMapOf<ExchangeId, Double>()
  private val lastHistoryFetchAtByExchange = mutableMapOf<ExchangeId, Long>()

  private val logIdGen = AtomicLong(1L)
  private val alertIdGen = AtomicLong(1L)
  private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

  private val positionsBaselineInitialized = mutableSetOf<ExchangeId>()
  private val previousPositionsByExchange = mutableMapOf<ExchangeId, Map<String, OpenPosition>>()
  private val trackedStopLossByKey = mutableMapOf<String, Double>()
  private val manuallyClosedKeys = mutableSetOf<String>()
  private val firstSeenPositionTimeByKey = mutableMapOf<String, Long>()
  private val positionPriceHistoryByExchange =
    mutableMapOf<ExchangeId, MutableMap<String, MutableList<PositionPricePoint>>>()
  private val positionPriceHistorySnapshotByExchange =
    mutableMapOf<ExchangeId, Map<String, List<PositionPricePoint>>>()
  private val candleCacheByKey = mutableMapOf<String, List<CandlePoint>>()
  private val candleFetchedAtByKey = mutableMapOf<String, Long>()
  private val positionTimeframesByExchange = mutableMapOf<ExchangeId, MutableMap<String, ChartTimeframe>>()

  private var isAppInForeground: Boolean = true

  private var tickerJob: Job? = null
  private var accountAndPositionsJob: Job? = null
  private var favoritesJob: Job? = null
  private var equityHistoryObserverJob: Job? = null
  private var alertDismissJob: Job? = null
  private var historyFetchJob: Job? = null
  private var candlesFetchJob: Job? = null

  init {
    TradeAlertNotifier.ensureChannel(application.applicationContext)
    bootstrap()
  }

  private fun activeGateway(exchange: ExchangeId = _uiState.value.selectedExchange): ExchangeGateway =
    when (exchange) {
      ExchangeId.BITGET -> bitgetRepo
      ExchangeId.BITUNIX -> bitunixRepo
    }

  private fun syncBackgroundWorkerSchedule() {
    val state = _uiState.value
    val hasAny = state.hasBitgetCredentials || state.hasBitunixCredentials
    EquitySyncScheduler.updateSchedule(
      context = getApplication<Application>().applicationContext,
      hasAnyCredentials = hasAny,
      enabled = state.backgroundSyncEnabled,
    )
  }

  private fun bootstrap() {
    viewModelScope.launch {
      val boot = preferences.loadBootstrapPreferences()
      val exchange = boot.selectedExchange
      val savedPair = boot.selectedPair
      val savedEquity = boot.equityHistory.toMutableList()
      sessionEquityByExchange[exchange] = savedEquity
      val bitgetCreds = boot.bitgetCredentials
      val bitunixCreds = boot.bitunixCredentials

      BitgetSigner.updateManualCredentials(
        apiKey = bitgetCreds.apiKey,
        secretKey = bitgetCreds.secretKey,
        passphrase = bitgetCreds.passphrase,
      )
      BitunixSigner.updateCredentials(
        apiKey = bitunixCreds.apiKey,
        secretKey = bitunixCreds.secretKey,
      )

      val iconStyle = AppIconStyle.fromId(boot.selectedIconStyleId)
      LauncherIconManager.syncIfNeeded(getApplication<Application>().applicationContext, iconStyle)

      _uiState.update {
        it.copy(
          selectedExchange = exchange,
          selectedTheme = TerminalThemes.byId(boot.selectedThemeId),
          selectedIconStyle = iconStyle,
          alertsEnabled = boot.tradeAlertsEnabled,
          backgroundSyncEnabled = boot.backgroundEquitySyncEnabled,
          riskPresets = boot.riskPresets,
          riskPresetInputs = boot.riskPresets,
          safetyBufferOffsetPct = boot.safetyBufferOffsetPct,
          favoritePairs = boot.favoritePairs,
          selectedPair = savedPair,
          equityHistory = savedEquity,
          apiKeyInput = bitgetCreds.apiKey,
          secretKeyInput = bitgetCreds.secretKey,
          passphraseInput = bitgetCreds.passphrase,
          hasBitgetCredentials = BitgetSigner.hasValidCredentials(),
          bitunixApiKeyInput = bitunixCreds.apiKey,
          bitunixSecretKeyInput = bitunixCreds.secretKey,
          hasBitunixCredentials = BitunixSigner.hasValidCredentials(),
        )
      }

      syncBackgroundWorkerSchedule()

      val hasCreds = activeGateway(exchange).hasValidCredentials()
      if (!hasCreds) {
        appendLog(
          LogLevel.WARN,
          "Credenciales ${exchange.displayName} no configuradas. Abre Configuración (⚙) para ingresarlas.",
        )
      } else {
        appendLog(LogLevel.INFO, "${exchange.displayName} listo (USDT-FUTURES · isolated).")
      }

      launch {
        preferences.selectedThemeId.collect { id ->
          _uiState.update { it.copy(selectedTheme = TerminalThemes.byId(id)) }
        }
      }
      launch {
        preferences.selectedIconStyle.collect { style ->
          _uiState.update { it.copy(selectedIconStyle = style) }
        }
      }
      launch {
        preferences.tradeAlertsEnabled.collect { enabled ->
          _uiState.update { it.copy(alertsEnabled = enabled) }
        }
      }
      launch {
        preferences.backgroundEquitySyncEnabled.collect { enabled ->
          _uiState.update { it.copy(backgroundSyncEnabled = enabled) }
          syncBackgroundWorkerSchedule()
        }
      }
      launch {
        preferences.riskPresets.collect { presets ->
          _uiState.update { it.copy(riskPresets = presets) }
        }
      }
      launch {
        preferences.safetyBufferOffsetPct.collect { offsetPct ->
          _uiState.update { it.copy(safetyBufferOffsetPct = offsetPct) }
        }
      }
      observeFavoritesFor(exchange)
      observeEquityHistoryFor(exchange)
      startExchangeSession(exchange, savedPair)
    }
  }

  private fun observeFavoritesFor(exchange: ExchangeId) {
    favoritesJob?.cancel()
    favoritesJob =
      viewModelScope.launch {
        preferences.favoritePairsFor(exchange).collect { favs ->
          if (_uiState.value.selectedExchange == exchange) {
            _uiState.update { it.copy(favoritePairs = favs) }
          }
        }
      }
  }

  private fun observeEquityHistoryFor(exchange: ExchangeId) {
    equityHistoryObserverJob?.cancel()
    equityHistoryObserverJob =
      viewModelScope.launch {
        preferences.equityHistoryFor(exchange).collect { storedPoints ->
          if (storedPoints.isEmpty()) return@collect
          val currentList = sessionEquityByExchange.getOrPut(exchange) { mutableListOf() }
          val latestStoredTs = storedPoints.lastOrNull()?.timestampMillis ?: 0L
          val latestMemoryTs = currentList.lastOrNull()?.timestampMillis ?: 0L
          if (latestStoredTs > latestMemoryTs || currentList.isEmpty()) {
            val merged = EquityHistoryTracker.compactSnapshots(currentList + storedPoints)
            sessionEquityByExchange[exchange] = merged.toMutableList()
            val state = _uiState.value
            if (state.selectedExchange == exchange) {
              val rebuilt =
                EquityHistoryTracker.buildCurve(
                  currentEquityUsdt = state.totalAccountEquityUsdt,
                  closedDeltas = closedDeltasByExchange[exchange].orEmpty(),
                  sessionPoints = merged,
                  range = state.equityRange,
                )
              _uiState.update { it.copy(equityHistory = rebuilt) }
            }
          }
        }
      }
  }

  fun onAppForegroundChanged(inForeground: Boolean) {
    if (isAppInForeground == inForeground) return
    isAppInForeground = inForeground
    val state = _uiState.value
    val exchange = state.selectedExchange
    if (inForeground) {
      if (contractsMapCache[exchange].isNullOrEmpty()) {
        refreshContracts(exchange)
      }
      startTickerPolling(state.selectedPair, exchange)
      startAccountAndPositionsPolling(exchange)
      val lastHistAt = lastHistoryFetchAtByExchange[exchange] ?: 0L
      if (System.currentTimeMillis() - lastHistAt >= 30_000L) {
        refreshClosedHistoryIfNeeded(exchange)
      }
    } else {
      // Pause 1s ticker calls while app is invisible; slow account loop saves battery while keeping alerts responsive
      tickerJob?.cancel()
      startAccountAndPositionsPolling(exchange)
    }
  }

  private fun startExchangeSession(exchange: ExchangeId, pair: String) {
    refreshContracts(exchange)
    viewModelScope.launch { refreshRiskTiers(pair, exchange) }
    refreshClosedHistoryIfNeeded(exchange)
    if (isAppInForeground) {
      startTickerPolling(pair, exchange)
    }
    startAccountAndPositionsPolling(exchange)
  }

  fun onSelectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun onToggleEquityCurve() {
    _uiState.update { it.copy(isEquityCurveExpanded = !it.isEquityCurveExpanded) }
  }

  fun onSelectEquityRange(range: EquityRange) {
    val state = _uiState.value
    val exchange = state.selectedExchange
    val rebuilt =
      EquityHistoryTracker.buildCurve(
        currentEquityUsdt = state.totalAccountEquityUsdt,
        closedDeltas = closedDeltasByExchange[exchange].orEmpty(),
        sessionPoints = sessionEquityByExchange[exchange].orEmpty(),
        range = range,
      )
    _uiState.update { it.copy(equityRange = range, equityHistory = rebuilt) }
  }

  fun onSelectExchange(exchange: ExchangeId) {
    if (exchange == _uiState.value.selectedExchange) return
    // Cancel active exchange polling immediately before any suspending preference write
    tickerJob?.cancel()
    accountAndPositionsJob?.cancel()
    historyFetchJob?.cancel()
    candlesFetchJob?.cancel()
    viewModelScope.launch {
      preferences.setSelectedExchange(exchange)
      riskTierCache.clear()

      val exchangePair = preferences.getSelectedPairFor(exchange)
      val exchangeFavorites = preferences.favoritePairsFor(exchange).first()
      val cachedSessionEquity =
        sessionEquityByExchange.getOrPut(exchange) {
          preferences.getEquityHistoryFor(exchange).toMutableList()
        }

      _uiState.update { state ->
        state.copy(
          selectedExchange = exchange,
          availableBalanceUsdt = null,
          accountSyncError = null,
          accountLiveEquityUsdt = null,
          accountUnrealizedPnl = 0.0,
          equityHistory = cachedSessionEquity.toList(),
          openPositions = emptyList(),
          positionPriceHistory =
            positionPriceHistoryByExchange[exchange]?.mapValues { it.value.toList() }.orEmpty(),
          positionCandles = emptyMap(),
          positionChartTimeframes = positionTimeframesByExchange[exchange]?.toMap().orEmpty(),
          loadingCandlePositionIds = emptySet(),
          pendingOrders = emptyList(),
          pendingSymbolPrices = emptyMap(),
          closingPositionIds = emptySet(),
          cancelingOrderIds = emptySet(),
          positionToConfirmClose = null,
          contracts = emptyList(),
          selectedPair = exchangePair,
          favoritePairs = exchangeFavorites,
          livePrice = null,
          liveBestBid = null,
          liveBestAsk = null,
          change24hPct = null,
          tickerStatus = TickerStatus.CONNECTING,
          calculationResult = null,
          executionWarning = null,
          lastInlineStatus = null,
        )
      }
      observeFavoritesFor(exchange)
      observeEquityHistoryFor(exchange)
      appendLog(LogLevel.INFO, "Exchange activo cambiado a ${exchange.displayName}.")
      if (!activeGateway(exchange).hasValidCredentials()) {
        appendLog(
          LogLevel.WARN,
          "Credenciales ${exchange.displayName} sin configurar. Agrégalas en Configuración (⚙).",
        )
      }
      startExchangeSession(exchange, exchangePair)
    }
  }

  fun refreshBalance() {
    val exchange = _uiState.value.selectedExchange
    val gateway = activeGateway(exchange)
    viewModelScope.launch {
      _uiState.update { it.copy(isBalanceLoading = true) }
      val contractMap = contractsMapCache[exchange].orEmpty()
      val (balResult, posResult, ordersResult) =
        coroutineScope {
          val balDeferred = async { gateway.fetchAccountBalance() }
          val posDeferred =
            async {
              if (gateway.hasValidCredentials()) gateway.fetchOpenPositions(contractMap)
              else Result.success(emptyList())
            }
          val ordersDeferred =
            async {
              if (gateway.hasValidCredentials()) gateway.fetchPendingOrders(contractMap)
              else Result.success(emptyList())
            }
          Triple(balDeferred.await(), posDeferred.await(), ordersDeferred.await())
        }

      if (_uiState.value.selectedExchange != exchange) return@launch
      refreshClosedHistoryIfNeeded(exchange)

      balResult
        .onSuccess { summary ->
          val positions =
            posResult.getOrNull()?.let { fetched ->
              val enriched = enrichPositionTimestamps(exchange, fetched)
              processPositionsDiffAndAlerts(exchange, enriched)
              enriched
            } ?: _uiState.value.openPositions
          val orders = ordersResult.getOrNull() ?: _uiState.value.pendingOrders
          val pendingPrices = fetchPendingSymbolPrices(gateway, orders, exchange)
          if (_uiState.value.selectedExchange != exchange) return@launch

          val equityVal =
            summary.liveEquityUsdt
              ?: (summary.availableUsdt + positions.sumOf { it.marginUsed + it.unrealizedPnl })
          val updatedCurve =
            recordAndBuildEquityCurve(
              exchange = exchange,
              equityUsdt = equityVal,
              range = _uiState.value.equityRange,
            )

          _uiState.update { state ->
            state.copy(
              availableBalanceUsdt = summary.availableUsdt,
              accountSyncError = null,
              accountLiveEquityUsdt = equityVal,
              accountUnrealizedPnl = summary.unrealizedPnlSum,
              posMode = summary.posMode,
              openPositions = positions,
              positionPriceHistory = recordPositionPriceSamples(exchange, positions),
              pendingOrders = orders,
              pendingSymbolPrices = pendingPrices,
              equityHistory = updatedCurve,
              isBalanceLoading = false,
            )
          }
          appendLog(
            LogLevel.INFO,
            "[${exchange.displayName}] Balance: ${QuickTradeCalculator.formatUsdt(summary.availableUsdt)} USDT (${summary.posMode}).",
          )
        }
        .onFailure { err ->
          if (_uiState.value.selectedExchange != exchange) return@launch
          _uiState.update { it.copy(isBalanceLoading = false) }
          appendLog(LogLevel.ERROR, err.message ?: "Error al obtener balance.")
        }
    }
  }

  private fun refreshContracts(exchange: ExchangeId = _uiState.value.selectedExchange) {
    val gateway = activeGateway(exchange)
    viewModelScope.launch {
      gateway
        .fetchContracts()
        .onSuccess { list ->
          contractsMapCache[exchange] = list.associateBy { it.symbol }
          if (_uiState.value.selectedExchange != exchange) return@onSuccess
          _uiState.update { state ->
            val validPair =
              if (list.any { it.symbol == state.selectedPair }) state.selectedPair
              else list.firstOrNull()?.symbol ?: state.selectedPair
            state.copy(contracts = list, selectedPair = validPair)
          }
          appendLog(
            LogLevel.INFO,
            "[${exchange.displayName}] Contratos cargados: ${list.size} pares.",
          )
        }
        .onFailure { err ->
          appendLog(LogLevel.ERROR, "Error cargando contratos (${exchange.displayName}): ${err.message}")
        }
    }
  }

  private suspend fun refreshRiskTiers(
    symbol: String,
    exchange: ExchangeId = _uiState.value.selectedExchange,
  ): List<RiskTier>? {
    val gateway = activeGateway(exchange)
    val cacheKey = "${exchange.id}:$symbol"
    return gateway
      .fetchRiskTiers(symbol)
      .onSuccess { tiers -> riskTierCache[cacheKey] = tiers }
      .onFailure { err ->
        appendLog(LogLevel.ERROR, "Error cargando risk_tiers ($symbol): ${err.message}")
      }
      .getOrNull()
  }

  private fun startTickerPolling(symbol: String, exchange: ExchangeId) {
    tickerJob?.cancel()
    val gateway = activeGateway(exchange)
    tickerJob =
      viewModelScope.launch {
        var lastHadError = false
        while (isActive) {
          val cycleStartMs = System.currentTimeMillis()
          if (contractsMapCache[exchange].isNullOrEmpty()) {
            refreshContracts(exchange)
          }
          val result = gateway.fetchTicker(symbol)
          if (_uiState.value.selectedExchange != exchange || _uiState.value.selectedPair != symbol) {
            return@launch
          }
          if (result.isSuccess) {
            val ticker = result.getOrThrow()
            _uiState.update { prev ->
              if (
                prev.livePrice == ticker.lastPrice &&
                  prev.liveBestBid == ticker.bestBid &&
                  prev.liveBestAsk == ticker.bestAsk &&
                  prev.change24hPct == ticker.change24hPct &&
                  prev.tickerStatus == TickerStatus.LIVE
              ) {
                prev
              } else {
                prev.copy(
                  livePrice = ticker.lastPrice,
                  liveBestBid = ticker.bestBid,
                  liveBestAsk = ticker.bestAsk,
                  change24hPct = ticker.change24hPct,
                  pendingSymbolPrices =
                    if (prev.pendingOrders.any { it.symbol.equals(symbol, ignoreCase = true) }) {
                      prev.pendingSymbolPrices + (symbol to ticker.lastPrice)
                    } else {
                      prev.pendingSymbolPrices
                    },
                  btcReferencePrice =
                    if (symbol.equals("BTCUSDT", ignoreCase = true)) ticker.lastPrice
                    else prev.btcReferencePrice,
                  tickerStatus = TickerStatus.LIVE,
                )
              }
            }
            lastHadError = false
            val elapsedMs = System.currentTimeMillis() - cycleStartMs
            delay((600L - elapsedMs).coerceAtLeast(180L))
          } else {
            val err = result.exceptionOrNull()
            val isRateLimit = (err as? ExchangeApiException)?.isRateLimit == true
            _uiState.update {
              it.copy(
                tickerStatus = if (isRateLimit) TickerStatus.RATE_LIMITED else TickerStatus.ERROR
              )
            }
            if (!lastHadError) {
              appendLog(
                LogLevel.WARN,
                "Ticker $symbol pausado 3s por ${if (isRateLimit) "rate limit" else "error"}: ${err?.message}",
              )
              lastHadError = true
            }
            delay(3_000L)
          }
        }
      }
  }

  private fun startAccountAndPositionsPolling(exchange: ExchangeId) {
    accountAndPositionsJob?.cancel()
    val gateway = activeGateway(exchange)
    if (!gateway.hasValidCredentials()) return

    accountAndPositionsJob =
      viewModelScope.launch {
        var lastHadError = false
        var lastPosError = false
        var lastOrderError = false
        while (isActive) {
          val cycleStartMs = System.currentTimeMillis()
          if (contractsMapCache[exchange].isNullOrEmpty()) {
            refreshContracts(exchange)
          }
          val contractMap = contractsMapCache[exchange].orEmpty()
          val (balResult, posResult, ordersResult) =
            coroutineScope {
              val balDeferred = async { gateway.fetchAccountBalance() }
              val posDeferred = async { gateway.fetchOpenPositions(contractMap) }
              val ordersDeferred = async { gateway.fetchPendingOrders(contractMap) }
              Triple(balDeferred.await(), posDeferred.await(), ordersDeferred.await())
            }
          if (_uiState.value.selectedExchange != exchange) return@launch
          val lastHistAt = lastHistoryFetchAtByExchange[exchange] ?: 0L
          if (isAppInForeground && System.currentTimeMillis() - lastHistAt >= 30_000L) {
            refreshClosedHistoryIfNeeded(exchange)
          }

          if (posResult.isFailure && !lastPosError) {
            appendLog(
              LogLevel.WARN,
              "[${exchange.displayName}] Posiciones: ${posResult.exceptionOrNull()?.message}",
            )
            lastPosError = true
          } else if (posResult.isSuccess) {
            lastPosError = false
          }

          if (ordersResult.isFailure && !lastOrderError) {
            appendLog(
              LogLevel.WARN,
              "[${exchange.displayName}] Órdenes pendientes: ${ordersResult.exceptionOrNull()?.message}",
            )
            lastOrderError = true
          } else if (ordersResult.isSuccess) {
            lastOrderError = false
          }

          val balErr = balResult.exceptionOrNull()
          if (balErr != null) {
            val friendly = formatAccountError(exchange, balErr)
            _uiState.update { it.copy(accountSyncError = friendly) }
            if (!lastHadError) {
              appendLog(LogLevel.WARN, "[${exchange.displayName}] Cuenta: $friendly")
              lastHadError = true
            }
          }

          if (balResult.isSuccess || posResult.isSuccess || ordersResult.isSuccess) {
            val summary = balResult.getOrNull()
            val positions =
              posResult.getOrNull()?.let { fetched ->
                val enriched = enrichPositionTimestamps(exchange, fetched)
                processPositionsDiffAndAlerts(exchange, enriched)
                enriched
              } ?: _uiState.value.openPositions
            val orders = ordersResult.getOrNull() ?: _uiState.value.pendingOrders
            val pendingPrices = fetchPendingSymbolPrices(gateway, orders, exchange)
            if (_uiState.value.selectedExchange != exchange) return@launch

            val equityVal =
              summary?.liveEquityUsdt
                ?: summary?.availableUsdt?.let { avail ->
                  avail + positions.sumOf { it.marginUsed + it.unrealizedPnl }
                }
                ?: _uiState.value.accountLiveEquityUsdt
            val updatedCurve =
              if (equityVal != null) {
                recordAndBuildEquityCurve(
                  exchange = exchange,
                  equityUsdt = equityVal,
                  range = _uiState.value.equityRange,
                )
              } else {
                _uiState.value.equityHistory
              }

            val nextPriceHistory = recordPositionPriceSamples(exchange, positions)
            _uiState.update { state ->
              val tfMap = positionTimeframesByExchange[exchange].orEmpty()
              val mappedCandles =
                if (positions.isEmpty()) {
                  if (state.positionCandles.isEmpty()) state.positionCandles else emptyMap()
                } else {
                  val sameIds = state.positionCandles.keys.containsAll(positions.map { it.id }) &&
                    positions.all { pos ->
                      val tf = tfMap[pos.id] ?: ChartTimeframe.M5
                      state.positionCandles[pos.id] === candleCacheByKey[candleCacheKey(exchange, pos.symbol, tf)]
                    } && state.positionCandles.size == positions.size
                  if (sameIds) state.positionCandles
                  else positions.mapNotNull { pos ->
                    val tf = tfMap[pos.id] ?: ChartTimeframe.M5
                    val cached = candleCacheByKey[candleCacheKey(exchange, pos.symbol, tf)]
                    if (cached != null) pos.id to cached else null
                  }.toMap()
                }
              val nextTimeframes =
                if (state.positionChartTimeframes == tfMap) state.positionChartTimeframes
                else tfMap.toMap()
              state.copy(
                availableBalanceUsdt = summary?.availableUsdt ?: state.availableBalanceUsdt,
                accountSyncError = if (balResult.isSuccess) null else state.accountSyncError,
                accountLiveEquityUsdt = equityVal,
                accountUnrealizedPnl = summary?.unrealizedPnlSum ?: state.accountUnrealizedPnl,
                posMode = summary?.posMode ?: state.posMode,
                openPositions = positions,
                positionPriceHistory = nextPriceHistory,
                positionCandles = mappedCandles,
                positionChartTimeframes = nextTimeframes,
                pendingOrders = orders,
                pendingSymbolPrices = pendingPrices,
                equityHistory = updatedCurve,
              )
            }
            syncPositionCandlesIfNeeded(exchange, positions, force = false)
            if (balResult.isSuccess) lastHadError = false
            val targetMs =
              when {
                !isAppInForeground -> 4_000L
                positions.isNotEmpty() || orders.isNotEmpty() -> 650L
                else -> 1_200L
              }
            val elapsedMs = System.currentTimeMillis() - cycleStartMs
            delay((targetMs - elapsedMs).coerceAtLeast(180L))
          } else {
            val err = balErr ?: posResult.exceptionOrNull()
            val friendly = err?.let { formatAccountError(exchange, it) }
            if (friendly != null) {
              _uiState.update { it.copy(accountSyncError = friendly) }
            }
            if (!lastHadError) {
              appendLog(
                LogLevel.WARN,
                "[${exchange.displayName}] Sync cuenta pausado 3s: ${friendly ?: err?.message}",
              )
              lastHadError = true
            }
            delay(if (isAppInForeground) 3_000L else 6_000L)
          }
        }
      }
  }

  private fun refreshClosedHistoryIfNeeded(exchange: ExchangeId) {
    val gateway = activeGateway(exchange)
    if (!gateway.hasValidCredentials()) return
    historyFetchJob?.cancel()
    historyFetchJob =
      viewModelScope.launch {
        gateway.fetchClosedPositionDeltas(limit = 100).onSuccess { deltas ->
          lastHistoryFetchAtByExchange[exchange] = System.currentTimeMillis()
          closedDeltasByExchange[exchange] = deltas
          val state = _uiState.value
          if (state.selectedExchange == exchange) {
            val rebuilt =
              EquityHistoryTracker.buildCurve(
                currentEquityUsdt = state.totalAccountEquityUsdt,
                closedDeltas = deltas,
                sessionPoints = sessionEquityByExchange[exchange].orEmpty(),
                range = state.equityRange,
              )
            _uiState.update { it.copy(equityHistory = rebuilt) }
          }
        }
      }
  }

  private fun recordAndBuildEquityCurve(
    exchange: ExchangeId,
    equityUsdt: Double,
    range: EquityRange,
  ): List<EquityPoint> {
    val now = System.currentTimeMillis()
    val sessionList = sessionEquityByExchange.getOrPut(exchange) { mutableListOf() }
    val lastPt = sessionList.lastOrNull()
    val deltaSinceLast = if (lastPt != null) abs(equityUsdt - lastPt.balanceUsdt) else Double.MAX_VALUE
    val timeSinceLast = if (lastPt != null) now - lastPt.timestampMillis else Long.MAX_VALUE

    if (lastPt == null || deltaSinceLast >= 0.02 || timeSinceLast >= 20_000L) {
      val newPoint = EquityPoint(timestampMillis = now, balanceUsdt = equityUsdt)
      val compacted = EquityHistoryTracker.compactSnapshots(sessionList + newPoint, nowMillis = now)
      sessionList.clear()
      sessionList.addAll(compacted)

      val lastSavedAt = lastPersistedEquityAtByExchange[exchange] ?: 0L
      val lastSavedVal = lastPersistedEquityValByExchange[exchange] ?: Double.NaN
      val significantDelta = lastSavedVal.isNaN() || abs(equityUsdt - lastSavedVal) >= 0.05
      if (now - lastSavedAt >= 15_000L || significantDelta) {
        lastPersistedEquityAtByExchange[exchange] = now
        lastPersistedEquityValByExchange[exchange] = equityUsdt
        viewModelScope.launch { preferences.appendEquityPointFor(exchange, newPoint) }
      }
    }

    return EquityHistoryTracker.buildCurve(
      currentEquityUsdt = equityUsdt,
      closedDeltas = closedDeltasByExchange[exchange].orEmpty(),
      sessionPoints = sessionList,
      range = range,
      nowMillis = now,
    )
  }

  private fun enrichPositionTimestamps(
    exchange: ExchangeId,
    positions: List<OpenPosition>,
  ): List<OpenPosition> {
    val activeKeys = mutableSetOf<String>()
    val now = System.currentTimeMillis()
    val enriched =
      positions.mapIndexed { idx, pos ->
        val fullKey = "${exchange.id}:${positionKey(pos)}"
        activeKeys.add(fullKey)
        val ts =
          if (pos.openedAtMillis > 0L) {
            firstSeenPositionTimeByKey[fullKey] = pos.openedAtMillis
            pos.openedAtMillis
          } else {
            firstSeenPositionTimeByKey.getOrPut(fullKey) { now + idx }
          }
        pos.copy(openedAtMillis = ts)
      }
    firstSeenPositionTimeByKey.keys.removeAll { key ->
      key.startsWith("${exchange.id}:") && key !in activeKeys
    }
    return enriched.sortedByDescending { it.openedAtMillis }
  }

  private fun recordPositionPriceSamples(
    exchange: ExchangeId,
    positions: List<OpenPosition>,
  ): Map<String, List<PositionPricePoint>> {
    val map = positionPriceHistoryByExchange.getOrPut(exchange) { mutableMapOf() }
    val activeIds = mutableSetOf<String>()
    val now = System.currentTimeMillis()
    val maxSamples = 90

    var changed = false
    for (pos in positions) {
      activeIds.add(pos.id)
      val samplePrice = pos.markPrice?.takeIf { it > 0.0 && it.isFinite() } ?: continue
      val series = map.getOrPut(pos.id) { mutableListOf() }
      val last = series.lastOrNull()
      if (last == null || now - last.timestampMillis >= 700L || abs(samplePrice - last.price) > 1e-12) {
        series.add(PositionPricePoint(timestampMillis = now, price = samplePrice))
        if (series.size > maxSamples) {
          series.removeAt(0)
        }
        changed = true
      }
    }

    if (map.keys.retainAll(activeIds)) {
      changed = true
    }
    val existingSnapshot = positionPriceHistorySnapshotByExchange[exchange]
    if (!changed && existingSnapshot != null) {
      return existingSnapshot
    }
    val snapshot = map.mapValues { it.value.toList() }
    positionPriceHistorySnapshotByExchange[exchange] = snapshot
    return snapshot
  }

  private fun candleCacheKey(
    exchange: ExchangeId,
    symbol: String,
    timeframe: ChartTimeframe,
  ): String = "${exchange.id}:${symbol.uppercase(Locale.US)}:${timeframe.label}"

  fun onPositionTimeframeChanged(position: OpenPosition, timeframe: ChartTimeframe) {
    val exchange = _uiState.value.selectedExchange
    val tfMap = positionTimeframesByExchange.getOrPut(exchange) { mutableMapOf() }
    tfMap[position.id] = timeframe
    val cached = candleCacheByKey[candleCacheKey(exchange, position.symbol, timeframe)]
    _uiState.update { state ->
      val updatedCandles =
        if (cached != null) state.positionCandles + (position.id to cached)
        else state.positionCandles - position.id
      state.copy(
        positionChartTimeframes = tfMap.toMap(),
        positionCandles = updatedCandles,
        loadingCandlePositionIds =
          if (cached == null) state.loadingCandlePositionIds + position.id
          else state.loadingCandlePositionIds,
      )
    }
    syncPositionCandlesIfNeeded(exchange, _uiState.value.openPositions, force = true, targetPositionId = position.id)
  }

  private fun syncPositionCandlesIfNeeded(
    exchange: ExchangeId,
    positions: List<OpenPosition>,
    force: Boolean,
    targetPositionId: String? = null,
  ) {
    if (positions.isEmpty()) return
    val tfMap = positionTimeframesByExchange.getOrPut(exchange) { mutableMapOf() }
    val activeIds = positions.map { it.id }.toSet()
    tfMap.keys.retainAll(activeIds)

    val now = System.currentTimeMillis()
    val staleThresholdMs = if (isAppInForeground) 4_500L else 25_000L

    data class CandleRequest(val symbol: String, val timeframe: ChartTimeframe, val cacheKey: String)

    val requests =
      positions
        .map { pos ->
          val tf = tfMap[pos.id] ?: ChartTimeframe.M5
          val key = candleCacheKey(exchange, pos.symbol, tf)
          pos.id to CandleRequest(pos.symbol, tf, key)
        }
        .filter { (posId, req) ->
          val isTarget = targetPositionId != null && posId == targetPositionId
          val lastAt = candleFetchedAtByKey[req.cacheKey] ?: 0L
          val hasCache = candleCacheByKey.containsKey(req.cacheKey)
          (force && isTarget) || !hasCache || (now - lastAt >= staleThresholdMs)
        }
        .map { it.second }
        .distinctBy { it.cacheKey }

    if (requests.isEmpty()) return
    if (!force && candlesFetchJob?.isActive == true) return

    val gateway = activeGateway(exchange)
    val affectedPosIds =
      positions
        .filter { pos ->
          val tf = tfMap[pos.id] ?: ChartTimeframe.M5
          val key = candleCacheKey(exchange, pos.symbol, tf)
          requests.any { it.cacheKey == key } && !candleCacheByKey.containsKey(key)
        }
        .map { it.id }
        .toSet()

    if (affectedPosIds.isNotEmpty()) {
      _uiState.update { state ->
        if (state.selectedExchange == exchange) {
          state.copy(loadingCandlePositionIds = state.loadingCandlePositionIds + affectedPosIds)
        } else state
      }
    }

    val previousJob = if (force) candlesFetchJob else null
    candlesFetchJob =
      viewModelScope.launch {
        previousJob?.cancel()
        val fetched =
          coroutineScope {
            requests
              .map { req ->
                req to
                  async {
                    gateway.fetchKlines(
                      symbol = req.symbol,
                      timeframe = req.timeframe,
                      limit = 64,
                    )
                  }
              }
              .mapNotNull { (req, deferred) ->
                val result = deferred.await()
                val candles = result.getOrNull()
                if (!candles.isNullOrEmpty()) {
                  req.cacheKey to candles
                } else {
                  null
                }
              }
          }

        val fetchedAt = System.currentTimeMillis()
        fetched.forEach { (key, list) ->
          candleCacheByKey[key] = list
          candleFetchedAtByKey[key] = fetchedAt
        }
        // Always stamp attempted keys lightly so offline errors don't spin on every 750ms poll
        val attemptedKeys = requests.map { it.cacheKey }.toSet()
        attemptedKeys.forEach { key ->
          if (fetched.none { it.first == key }) {
            candleFetchedAtByKey[key] = fetchedAt - (staleThresholdMs / 2L)
          }
        }

        _uiState.update { state ->
          if (state.selectedExchange != exchange) return@update state
          val curTfMap = positionTimeframesByExchange[exchange].orEmpty()
          val mapped =
            state.openPositions.mapNotNull { pos ->
              val tf = curTfMap[pos.id] ?: ChartTimeframe.M5
              val cached = candleCacheByKey[candleCacheKey(exchange, pos.symbol, tf)]
              if (cached != null) pos.id to cached else null
            }.toMap()
          val clearedIds =
            state.openPositions
              .filter { pos ->
                val tf = curTfMap[pos.id] ?: ChartTimeframe.M5
                candleCacheKey(exchange, pos.symbol, tf) in attemptedKeys
              }
              .map { it.id }
              .toSet()
          state.copy(
            positionCandles = mapped,
            loadingCandlePositionIds = state.loadingCandlePositionIds - clearedIds,
          )
        }
      }
  }

  private suspend fun fetchPendingSymbolPrices(
    gateway: ExchangeGateway,
    orders: List<PendingOrder>,
    exchange: ExchangeId,
  ): Map<String, Double> {
    if (orders.isEmpty()) return emptyMap()
    val state = _uiState.value
    if (state.selectedExchange != exchange) return emptyMap()
    val result = mutableMapOf<String, Double>()
    val currentLive = state.livePrice
    if (currentLive != null && currentLive > 0.0) {
      result[state.selectedPair] = currentLive
    }
    val symbolsToFetch = orders.map { it.symbol }.distinct().filter { it !in result }
    if (symbolsToFetch.isNotEmpty()) {
      coroutineScope {
        symbolsToFetch
          .map { sym -> sym to async { gateway.fetchTicker(sym).getOrNull()?.lastPrice } }
          .forEach { (sym, deferred) ->
            deferred.await()?.takeIf { it > 0.0 }?.let { result[sym] = it }
          }
      }
    }
    return result
  }

  private fun processPositionsDiffAndAlerts(
    exchange: ExchangeId,
    newPositions: List<OpenPosition>,
  ) {
    val currentMap = newPositions.associateBy { positionKey(it) }
    if (exchange !in positionsBaselineInitialized) {
      positionsBaselineInitialized.add(exchange)
      previousPositionsByExchange[exchange] = currentMap
      return
    }

    val prevMap = previousPositionsByExchange[exchange].orEmpty()

    // Newly opened positions
    for ((key, pos) in currentMap) {
      if (key !in prevMap) {
        val entryFmt = QuickTradeCalculator.formatPrice(pos.entryPrice, pos.pricePlace)
        emitTradeAlert(
          title = "Operación abierta · ${pos.symbol}",
          message =
            "[${exchange.displayName}] ${pos.direction.label} ${pos.leverage}x @ $entryFmt",
          isStopLoss = false,
        )
      }
    }

    // Closed / Stop Loss triggered positions
    var anyClosed = false
    for ((key, prev) in prevMap) {
      if (key !in currentMap) {
        anyClosed = true
        val fullKey = "${exchange.id}:$key"
        val wasManualClose = manuallyClosedKeys.remove(fullKey)
        val effectiveSl = trackedStopLossByKey.remove(fullKey) ?: prev.stopLossPrice
        val slTriggeredByPrice =
          if (!wasManualClose && effectiveSl != null && prev.markPrice != null) {
            when (prev.direction) {
              TradeDirection.LONG -> prev.markPrice <= effectiveSl * 1.003
              TradeDirection.SHORT -> prev.markPrice >= effectiveSl * 0.997
            }
          } else {
            false
          }
        val isStopLoss = !wasManualClose && (slTriggeredByPrice || prev.unrealizedPnl < 0.0)
        val pnlAbs = QuickTradeCalculator.formatUsdt(abs(prev.unrealizedPnl))
        val pnlPrefix = if (prev.unrealizedPnl >= 0.0) "+" else "-"
        if (isStopLoss) {
          emitTradeAlert(
            title = "Cierre por Stop Loss · ${prev.symbol}",
            message =
              "[${exchange.displayName}] ${prev.direction.label} cerrada por SL ($pnlPrefix$$pnlAbs USDT)",
            isStopLoss = true,
          )
        } else {
          emitTradeAlert(
            title = "Operación cerrada · ${prev.symbol}",
            message =
              "[${exchange.displayName}] ${prev.direction.label} cerrada ($pnlPrefix$$pnlAbs USDT)",
            isStopLoss = false,
          )
        }
      }
    }

    if (anyClosed) {
      refreshClosedHistoryIfNeeded(exchange)
    }

    previousPositionsByExchange[exchange] = currentMap
  }

  private fun positionKey(pos: OpenPosition): String = "${pos.symbol}_${pos.direction.name}"

  private fun emitTradeAlert(
    title: String,
    message: String,
    isStopLoss: Boolean,
  ) {
    if (!_uiState.value.alertsEnabled) return
    val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
    val banner =
      TradeAlertBanner(
        id = alertIdGen.getAndIncrement(),
        title = title,
        message = message,
        isStopLoss = isStopLoss,
        timestamp = ts,
      )
    _uiState.update { it.copy(activeAlertBanner = banner) }
    TradeAlertNotifier.showTradeAlert(
      context = getApplication<Application>().applicationContext,
      title = title,
      message = message,
      isCritical = isStopLoss,
    )
    alertDismissJob?.cancel()
    alertDismissJob =
      viewModelScope.launch {
        delay(6_500L)
        if (_uiState.value.activeAlertBanner?.id == banner.id) {
          _uiState.update { it.copy(activeAlertBanner = null) }
        }
      }
  }

  fun onDismissAlertBanner() {
    alertDismissJob?.cancel()
    _uiState.update { it.copy(activeAlertBanner = null) }
  }

  fun onToggleAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setTradeAlertsEnabled(enabled)
      _uiState.update { it.copy(alertsEnabled = enabled) }
    }
  }

  fun onToggleBackgroundSync(enabled: Boolean) {
    viewModelScope.launch {
      preferences.setBackgroundEquitySyncEnabled(enabled)
      _uiState.update { it.copy(backgroundSyncEnabled = enabled) }
      syncBackgroundWorkerSchedule()
    }
  }

  fun onSelectPair(symbol: String) {
    val exchange = _uiState.value.selectedExchange
    viewModelScope.launch {
      preferences.setSelectedPairFor(exchange, symbol)
      _uiState.update {
        it.copy(
          selectedPair = symbol,
          livePrice = null,
          liveBestBid = null,
          liveBestAsk = null,
          change24hPct = null,
          tickerStatus = TickerStatus.CONNECTING,
          calculationResult = null,
          executionWarning = null,
          lastInlineStatus = null,
          isPairSheetVisible = false,
        )
      }
      appendLog(LogLevel.INFO, "Par seleccionado (${exchange.displayName}): $symbol")
      startTickerPolling(symbol, exchange)
      refreshRiskTiers(symbol, exchange)
    }
  }

  fun onToggleFavorite(symbol: String) {
    val exchange = _uiState.value.selectedExchange
    viewModelScope.launch { preferences.toggleFavoritePairFor(exchange, symbol) }
  }

  fun onSelectTheme(themeId: String) {
    viewModelScope.launch {
      preferences.setThemeId(themeId)
      _uiState.update { it.copy(selectedTheme = TerminalThemes.byId(themeId)) }
    }
  }

  fun onSelectIconStyle(style: AppIconStyle) {
    if (style == _uiState.value.selectedIconStyle) {
      LauncherIconManager.syncIfNeeded(getApplication<Application>().applicationContext, style)
      return
    }
    viewModelScope.launch {
      preferences.setIconStyle(style)
      val changed =
        LauncherIconManager.applyIconStyle(getApplication<Application>().applicationContext, style)
      _uiState.update {
        it.copy(
          selectedIconStyle = style,
          iconStyleStatusMessage =
            if (changed) "Icono «${style.displayName}» aplicado al launcher."
            else "Icono «${style.displayName}» ya está activo.",
        )
      }
    }
  }

  fun onOpenSettings() {
    _uiState.update {
      it.copy(
        isSettingsOpen = true,
        riskPresetInputs = it.riskPresets,
        riskPresetsStatusMessage = null,
        credentialsStatusMessage = null,
        bitunixStatusMessage = null,
        iconStyleStatusMessage = null,
      )
    }
    refreshBtcReferencePriceIfNeeded()
  }

  fun onCloseSettings() {
    _uiState.update {
      it.copy(
        isSettingsOpen = false,
        riskPresetsStatusMessage = null,
        safetyBufferStatusMessage = null,
        credentialsStatusMessage = null,
        bitunixStatusMessage = null,
        iconStyleStatusMessage = null,
      )
    }
  }

  private fun refreshBtcReferencePriceIfNeeded() {
    val state = _uiState.value
    if (state.selectedPair.equals("BTCUSDT", ignoreCase = true) && state.livePrice != null) {
      _uiState.update { it.copy(btcReferencePrice = state.livePrice) }
      return
    }
    val gateway = activeGateway(state.selectedExchange)
    viewModelScope.launch {
      gateway.fetchTicker("BTCUSDT").onSuccess { ticker ->
        if (ticker.lastPrice > 0.0) {
          _uiState.update { it.copy(btcReferencePrice = ticker.lastPrice) }
        }
      }
    }
  }

  fun onSafetyBufferOffsetChanged(offsetPct: Double) {
    val sanitized =
      if (offsetPct.isFinite()) {
        val rounded = kotlin.math.round(offsetPct * 10_000.0) / 10_000.0
        if (rounded == -0.0) 0.0 else rounded
      } else {
        0.0
      }
    _uiState.update { it.copy(safetyBufferOffsetPct = sanitized, safetyBufferStatusMessage = null) }
    viewModelScope.launch {
      preferences.setSafetyBufferOffsetPct(sanitized)
    }
  }

  fun onResetSafetyBufferOffset() {
    _uiState.update {
      it.copy(
        safetyBufferOffsetPct = 0.0,
        safetyBufferStatusMessage = "Restablecido al base 0.50% (ajuste 0.00%).",
      )
    }
    viewModelScope.launch {
      preferences.setSafetyBufferOffsetPct(0.0)
    }
  }

  fun onRiskPresetInputChanged(index: Int, value: String) {
    if (index !in 0..2) return
    val clean = sanitizeDecimalInput(value)
    _uiState.update { state ->
      val next = state.riskPresetInputs.toMutableList()
      while (next.size < 3) next.add(UserPreferencesRepository.DEFAULT_RISK_PRESETS[next.size])
      next[index] = clean
      state.copy(riskPresetInputs = next, riskPresetsStatusMessage = null)
    }
  }

  fun onSaveRiskPresetsClicked() {
    val inputs = _uiState.value.riskPresetInputs
    val parsed =
      inputs.take(3).mapNotNull { token ->
        val trimmed = token.trim().replace(',', '.')
        val num = trimmed.toDoubleOrNull()
        if (num != null && num > 0.0 && num <= 100.0) trimmed else null
      }
    if (parsed.size != 3) {
      _uiState.update {
        it.copy(
          riskPresetsStatusMessage =
            "Ingresa 3 porcentajes válidos mayores a 0% y menores o iguales a 100%."
        )
      }
      return
    }
    viewModelScope.launch {
      preferences.setRiskPresets(parsed)
      _uiState.update {
        it.copy(
          riskPresets = parsed,
          riskPresetInputs = parsed,
          riskPresetsStatusMessage =
            "Opciones de % Riesgo guardadas (${parsed.joinToString("% · ")}%).",
        )
      }
    }
  }

  fun onResetRiskPresetsClicked() {
    val defaults = UserPreferencesRepository.DEFAULT_RISK_PRESETS
    viewModelScope.launch {
      preferences.setRiskPresets(defaults)
      _uiState.update {
        it.copy(
          riskPresets = defaults,
          riskPresetInputs = defaults,
          riskPresetsStatusMessage = "Restablecido a 0.5% · 1% · 2%.",
        )
      }
    }
  }

  // Bitget credential handlers
  fun onApiKeyChanged(value: String) {
    _uiState.update { it.copy(apiKeyInput = value, credentialsStatusMessage = null) }
  }

  fun onSecretKeyChanged(value: String) {
    _uiState.update { it.copy(secretKeyInput = value, credentialsStatusMessage = null) }
  }

  fun onPassphraseChanged(value: String) {
    _uiState.update { it.copy(passphraseInput = value, credentialsStatusMessage = null) }
  }

  fun onSaveCredentialsClicked() {
    val state = _uiState.value
    val key = cleanToken(state.apiKeyInput)
    val secret = cleanToken(state.secretKeyInput)
    val pass = cleanPassphrase(state.passphraseInput)

    if (key.isEmpty() || secret.isEmpty() || pass.isEmpty()) {
      _uiState.update {
        it.copy(credentialsStatusMessage = "✗ Completa API Key, Secret Key y Passphrase.")
      }
      return
    }

    viewModelScope.launch {
      preferences.saveCredentials(key, secret, pass)
      BitgetSigner.updateManualCredentials(key, secret, pass)
      val valid = BitgetSigner.hasValidCredentials()
      _uiState.update {
        it.copy(
          apiKeyInput = key,
          secretKeyInput = secret,
          passphraseInput = pass,
          hasBitgetCredentials = valid,
          accountSyncError = if (state.selectedExchange == ExchangeId.BITGET) null else it.accountSyncError,
          credentialsStatusMessage = "Guardadas. Verificando conexión con Bitget...",
        )
      }
      syncBackgroundWorkerSchedule()

      val testResult = bitgetRepo.fetchAccountBalance()
      testResult
        .onSuccess { summary ->
          _uiState.update {
            it.copy(
              availableBalanceUsdt =
                if (it.selectedExchange == ExchangeId.BITGET) summary.availableUsdt
                else it.availableBalanceUsdt,
              accountLiveEquityUsdt =
                if (it.selectedExchange == ExchangeId.BITGET)
                  summary.liveEquityUsdt ?: summary.availableUsdt
                else it.accountLiveEquityUsdt,
              posMode =
                if (it.selectedExchange == ExchangeId.BITGET) summary.posMode else it.posMode,
              accountSyncError =
                if (it.selectedExchange == ExchangeId.BITGET) null else it.accountSyncError,
              credentialsStatusMessage =
                "✓ Conectado a Bitget · Disponible: ${QuickTradeCalculator.formatUsdt(summary.availableUsdt)} USDT",
            )
          }
          appendLog(LogLevel.INFO, "Bitget conectado correctamente.")
        }
        .onFailure { err ->
          val msg = formatAccountError(ExchangeId.BITGET, err)
          _uiState.update {
            it.copy(
              accountSyncError =
                if (it.selectedExchange == ExchangeId.BITGET) msg else it.accountSyncError,
              credentialsStatusMessage = "✗ $msg",
            )
          }
          appendLog(LogLevel.WARN, "[Bitget] Error al verificar API: $msg")
        }

      if (state.selectedExchange == ExchangeId.BITGET) {
        refreshClosedHistoryIfNeeded(ExchangeId.BITGET)
        startAccountAndPositionsPolling(ExchangeId.BITGET)
      }
    }
  }

  fun onClearCredentialsClicked() {
    viewModelScope.launch {
      preferences.clearCredentials()
      preferences.clearEquityHistoryFor(ExchangeId.BITGET)
      BitgetSigner.updateManualCredentials("", "", "")
      positionsBaselineInitialized.remove(ExchangeId.BITGET)
      previousPositionsByExchange.remove(ExchangeId.BITGET)
      closedDeltasByExchange.remove(ExchangeId.BITGET)
      sessionEquityByExchange.remove(ExchangeId.BITGET)
      positionPriceHistoryByExchange.remove(ExchangeId.BITGET)
      positionPriceHistorySnapshotByExchange.remove(ExchangeId.BITGET)
      positionTimeframesByExchange.remove(ExchangeId.BITGET)
      candleCacheByKey.keys.removeAll { it.startsWith("${ExchangeId.BITGET.id}:") }
      candleFetchedAtByKey.keys.removeAll { it.startsWith("${ExchangeId.BITGET.id}:") }
      val isBitget = _uiState.value.selectedExchange == ExchangeId.BITGET
      if (isBitget) {
        accountAndPositionsJob?.cancel()
        historyFetchJob?.cancel()
        candlesFetchJob?.cancel()
      }
      _uiState.update {
        it.copy(
          apiKeyInput = "",
          secretKeyInput = "",
          passphraseInput = "",
          hasBitgetCredentials = BitgetSigner.hasValidCredentials(),
          availableBalanceUsdt = if (isBitget) null else it.availableBalanceUsdt,
          accountSyncError = if (isBitget) null else it.accountSyncError,
          accountLiveEquityUsdt = if (isBitget) null else it.accountLiveEquityUsdt,
          accountUnrealizedPnl = if (isBitget) 0.0 else it.accountUnrealizedPnl,
          equityHistory = if (isBitget) emptyList() else it.equityHistory,
          openPositions = if (isBitget) emptyList() else it.openPositions,
          positionPriceHistory = if (isBitget) emptyMap() else it.positionPriceHistory,
          positionCandles = if (isBitget) emptyMap() else it.positionCandles,
          positionChartTimeframes = if (isBitget) emptyMap() else it.positionChartTimeframes,
          loadingCandlePositionIds = if (isBitget) emptySet() else it.loadingCandlePositionIds,
          pendingOrders = if (isBitget) emptyList() else it.pendingOrders,
          credentialsStatusMessage = "Credenciales Bitget eliminadas.",
        )
      }
      syncBackgroundWorkerSchedule()
      appendLog(LogLevel.WARN, "Credenciales Bitget eliminadas.")
    }
  }

  // Bitunix credential handlers
  fun onBitunixApiKeyChanged(value: String) {
    _uiState.update { it.copy(bitunixApiKeyInput = value, bitunixStatusMessage = null) }
  }

  fun onBitunixSecretKeyChanged(value: String) {
    _uiState.update { it.copy(bitunixSecretKeyInput = value, bitunixStatusMessage = null) }
  }

  fun onSaveBitunixCredentialsClicked() {
    val state = _uiState.value
    val key = cleanToken(state.bitunixApiKeyInput)
    val secret = cleanToken(state.bitunixSecretKeyInput)

    if (key.isEmpty() || secret.isEmpty()) {
      _uiState.update {
        it.copy(bitunixStatusMessage = "✗ Completa API Key y Secret Key de Bitunix.")
      }
      return
    }

    viewModelScope.launch {
      preferences.saveBitunixCredentials(key, secret)
      BitunixSigner.updateCredentials(key, secret)
      _uiState.update {
        it.copy(
          bitunixApiKeyInput = key,
          bitunixSecretKeyInput = secret,
          hasBitunixCredentials = BitunixSigner.hasValidCredentials(),
          accountSyncError = if (state.selectedExchange == ExchangeId.BITUNIX) null else it.accountSyncError,
          bitunixStatusMessage = "Guardadas. Verificando conexión con Bitunix...",
        )
      }
      syncBackgroundWorkerSchedule()

      val testResult = bitunixRepo.fetchAccountBalance()
      testResult
        .onSuccess { summary ->
          _uiState.update {
            it.copy(
              availableBalanceUsdt =
                if (it.selectedExchange == ExchangeId.BITUNIX) summary.availableUsdt
                else it.availableBalanceUsdt,
              accountLiveEquityUsdt =
                if (it.selectedExchange == ExchangeId.BITUNIX)
                  summary.liveEquityUsdt ?: summary.availableUsdt
                else it.accountLiveEquityUsdt,
              posMode =
                if (it.selectedExchange == ExchangeId.BITUNIX) summary.posMode else it.posMode,
              accountSyncError =
                if (it.selectedExchange == ExchangeId.BITUNIX) null else it.accountSyncError,
              bitunixStatusMessage =
                "✓ Conectado a Bitunix · Disponible: ${QuickTradeCalculator.formatUsdt(summary.availableUsdt)} USDT",
            )
          }
          appendLog(LogLevel.INFO, "Bitunix conectado correctamente.")
        }
        .onFailure { err ->
          val msg = formatAccountError(ExchangeId.BITUNIX, err)
          _uiState.update {
            it.copy(
              accountSyncError =
                if (it.selectedExchange == ExchangeId.BITUNIX) msg else it.accountSyncError,
              bitunixStatusMessage = "✗ $msg",
            )
          }
          appendLog(LogLevel.WARN, "[Bitunix] Error al verificar API: $msg")
        }

      if (state.selectedExchange == ExchangeId.BITUNIX) {
        refreshContracts(ExchangeId.BITUNIX)
        refreshClosedHistoryIfNeeded(ExchangeId.BITUNIX)
        startAccountAndPositionsPolling(ExchangeId.BITUNIX)
      }
    }
  }

  private fun cleanToken(raw: String): String =
    raw.filterNot { it.isWhitespace() || it == '\u200B' || it == '\u200C' || it == '\u200D' || it == '\uFEFF' || it.code < 0x20 || it.code == 0x7F }

  private fun cleanPassphrase(raw: String): String =
    raw
      .filterNot { it == '\r' || it == '\n' || it == '\t' || it == '\u200B' || it == '\u200C' || it == '\u200D' || it == '\uFEFF' || it.code < 0x20 || it.code == 0x7F }
      .trim()

  private fun formatAccountError(exchange: ExchangeId, err: Throwable): String {
    val apiErr = err as? ExchangeApiException
    val code = apiErr?.apiCode
    val rawMsg = err.message ?: "Error desconocido"
    return when {
      err is IllegalArgumentException && rawMsg.contains("Unexpected char", ignoreCase = true) ->
        "La clave o passphrase contiene caracteres inválidos o saltos de línea."
      exchange == ExchangeId.BITGET && code == "40006" ->
        "API Key no existe en Bitget (40006). Verifica haberla copiado completa."
      exchange == ExchangeId.BITGET && code == "40009" ->
        "Firma inválida (40009). El Secret Key no coincide con esta API Key."
      exchange == ExchangeId.BITGET && code == "40018" ->
        "IP no autorizada (40018). Quita la restricción de IP en Bitget o añade tu IP actual."
      exchange == ExchangeId.BITGET && code == "40019" ->
        "Passphrase incorrecto (40019). Revisa mayúsculas y minúsculas."
      exchange == ExchangeId.BITGET && (code == "40017" || code == "40007" || code == "40020") ->
        "La API Key no tiene permisos de Futuros ($code). Activa lectura y trading de Futuros."
      exchange == ExchangeId.BITGET && code == "40008" ->
        "Hora del teléfono desincronizada (40008). Activa fecha y hora automática."
      exchange == ExchangeId.BITUNIX && (code == "10002" || code == "10003" || code == "10007") ->
        "Credenciales o firma inválidas en Bitunix ($code). Revisa API Key y Secret Key."
      exchange == ExchangeId.BITUNIX && code == "10004" ->
        "IP no autorizada en Bitunix ($code). Revisa la whitelist de IPs."
      else -> rawMsg
    }
  }

  fun onClearBitunixCredentialsClicked() {
    viewModelScope.launch {
      preferences.clearBitunixCredentials()
      preferences.clearEquityHistoryFor(ExchangeId.BITUNIX)
      BitunixSigner.updateCredentials("", "")
      positionsBaselineInitialized.remove(ExchangeId.BITUNIX)
      previousPositionsByExchange.remove(ExchangeId.BITUNIX)
      closedDeltasByExchange.remove(ExchangeId.BITUNIX)
      sessionEquityByExchange.remove(ExchangeId.BITUNIX)
      positionPriceHistoryByExchange.remove(ExchangeId.BITUNIX)
      positionPriceHistorySnapshotByExchange.remove(ExchangeId.BITUNIX)
      positionTimeframesByExchange.remove(ExchangeId.BITUNIX)
      candleCacheByKey.keys.removeAll { it.startsWith("${ExchangeId.BITUNIX.id}:") }
      candleFetchedAtByKey.keys.removeAll { it.startsWith("${ExchangeId.BITUNIX.id}:") }
      val isBitunix = _uiState.value.selectedExchange == ExchangeId.BITUNIX
      if (isBitunix) {
        accountAndPositionsJob?.cancel()
        historyFetchJob?.cancel()
        candlesFetchJob?.cancel()
      }
      _uiState.update {
        it.copy(
          bitunixApiKeyInput = "",
          bitunixSecretKeyInput = "",
          hasBitunixCredentials = false,
          availableBalanceUsdt = if (isBitunix) null else it.availableBalanceUsdt,
          accountSyncError = if (isBitunix) null else it.accountSyncError,
          accountLiveEquityUsdt = if (isBitunix) null else it.accountLiveEquityUsdt,
          accountUnrealizedPnl = if (isBitunix) 0.0 else it.accountUnrealizedPnl,
          equityHistory = if (isBitunix) emptyList() else it.equityHistory,
          openPositions = if (isBitunix) emptyList() else it.openPositions,
          positionPriceHistory = if (isBitunix) emptyMap() else it.positionPriceHistory,
          positionCandles = if (isBitunix) emptyMap() else it.positionCandles,
          positionChartTimeframes = if (isBitunix) emptyMap() else it.positionChartTimeframes,
          loadingCandlePositionIds = if (isBitunix) emptySet() else it.loadingCandlePositionIds,
          pendingOrders = if (isBitunix) emptyList() else it.pendingOrders,
          bitunixStatusMessage = "Credenciales Bitunix eliminadas.",
        )
      }
      syncBackgroundWorkerSchedule()
      appendLog(LogLevel.WARN, "Credenciales Bitunix eliminadas.")
    }
  }

  fun onEntryPriceChanged(value: String) {
    _uiState.update {
      it.copy(
        entryPriceInput = sanitizeDecimalInput(value),
        calculationResult = null,
        executionWarning = null,
        lastInlineStatus = null,
      )
    }
  }

  fun onStopLossChanged(value: String) {
    _uiState.update {
      it.copy(
        stopLossInput = sanitizeDecimalInput(value),
        calculationResult = null,
        executionWarning = null,
        lastInlineStatus = null,
      )
    }
  }

  fun onRiskPctChanged(value: String) {
    _uiState.update {
      it.copy(
        riskPctInput = sanitizeDecimalInput(value),
        calculationResult = null,
        executionWarning = null,
        lastInlineStatus = null,
      )
    }
  }

  fun onMarketPriceClicked() {
    val state = _uiState.value
    val price = state.livePrice
    if (price == null || price <= 0.0) {
      val msg = "Precio en vivo aún no disponible para ${state.selectedPair}."
      appendLog(LogLevel.WARN, msg)
      _uiState.update { it.copy(lastInlineStatus = InlineTradeStatus(LogLevel.WARN, msg)) }
      return
    }
    val contract = state.selectedContract
    val pricePlace = contract?.pricePlace ?: 2
    val priceEndStep = contract?.priceEndStep ?: 1
    val slVal = state.stopLossInput.toDoubleOrNull()
    val refPrice =
      when {
        slVal != null && slVal > 0.0 && slVal < price && state.liveBestBid != null ->
          state.liveBestBid
        slVal != null && slVal > 0.0 && slVal > price && state.liveBestAsk != null ->
          state.liveBestAsk
        else -> price
      }
    val formatted = QuickTradeCalculator.formatPrice(refPrice, pricePlace, priceEndStep)
    _uiState.update {
      it.copy(
        entryPriceInput = formatted,
        calculationResult = null,
        executionWarning = null,
        lastInlineStatus = null,
      )
    }
    appendLog(LogLevel.INFO, "Entry fijado a Mercado (${state.selectedPair}): $formatted")
  }

  fun onCalculateClicked() {
    viewModelScope.launch { performCalculation(openModalOnSuccess = true) }
  }

  fun onExecuteLimitClicked() {
    val state = _uiState.value
    if (state.isExecuting) return
    viewModelScope.launch { performCalculation(openModalOnSuccess = true) }
  }

  private suspend fun performCalculation(openModalOnSuccess: Boolean) {
    val state = _uiState.value
    if (state.isCalculating || state.isExecuting) return
    val exchange = state.selectedExchange
    _uiState.update { it.copy(isCalculating = true) }

    val entryPrice = state.entryPriceInput.toDoubleOrNull()
    val stopLoss = state.stopLossInput.toDoubleOrNull()
    val riskPct = state.riskPctInput.toDoubleOrNull()

    if (entryPrice == null || stopLoss == null || riskPct == null) {
      val msg = "Ingresa valores numéricos válidos para Entry, Stop Loss y % Riesgo."
      appendLog(LogLevel.ERROR, msg)
      _uiState.update {
        it.copy(
          isCalculating = false,
          calculationResult = null,
          lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
        )
      }
      return
    }

    val balance = state.availableBalanceUsdt
    if (balance == null) {
      val msg =
        "Balance USDT no disponible en ${exchange.displayName}. Configura tus credenciales en ⚙."
      appendLog(LogLevel.ERROR, msg)
      _uiState.update {
        it.copy(
          isCalculating = false,
          calculationResult = null,
          lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
        )
      }
      return
    }

    val contract = state.selectedContract
    if (contract == null) {
      val msg = "Especificaciones del contrato ${state.selectedPair} aún no cargadas."
      appendLog(LogLevel.ERROR, msg)
      _uiState.update {
        it.copy(
          isCalculating = false,
          calculationResult = null,
          lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
        )
      }
      return
    }

    val cacheKey = "${exchange.id}:${state.selectedPair}"
    val tiers = riskTierCache[cacheKey] ?: refreshRiskTiers(state.selectedPair, exchange)
    if (tiers.isNullOrEmpty()) {
      val msg = "No se pudieron obtener risk_tiers para ${state.selectedPair}."
      appendLog(LogLevel.ERROR, msg)
      _uiState.update {
        it.copy(
          isCalculating = false,
          calculationResult = null,
          lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
        )
      }
      return
    }

    val outcome =
      QuickTradeCalculator.calculate(
        OrderCalculationRequest(
          balance = balance,
          riskPct = riskPct,
          entryPrice = entryPrice,
          stopLossPrice = stopLoss,
          contract = contract,
          riskTiers = tiers,
          safetyBuffer = QuickTradeCalculator.effectiveSafetyBuffer(state.safetyBufferOffsetPct),
        )
      )

    when (outcome) {
      is CalculationOutcome.Rejected -> {
        val msg = "RECHAZADA: ${outcome.reason}"
        appendLog(LogLevel.ERROR, msg)
        _uiState.update {
          it.copy(
            isCalculating = false,
            calculationResult = null,
            executionWarning = null,
            isConfirmModalVisible = false,
            lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
          )
        }
      }
      is CalculationOutcome.Valid -> {
        val res = outcome.result
        val formattedEntryVal = res.formattedEntryPrice.toDoubleOrNull() ?: entryPrice
        val marketWarning =
          QuickTradeCalculator.validatePassiveLimitPrice(
            direction = res.direction,
            entryPrice = formattedEntryVal,
            livePrice = state.livePrice,
            bestBid = state.liveBestBid,
            bestAsk = state.liveBestAsk,
            pricePlace = contract.pricePlace,
            priceEndStep = contract.priceEndStep,
          )
        if (marketWarning != null) {
          appendLog(LogLevel.WARN, marketWarning)
        }

        val liqStr =
          QuickTradeCalculator.formatPrice(
            res.liquidationPrice,
            contract.pricePlace,
            contract.priceEndStep,
          )
        val summary =
          "[${exchange.displayName}] ${state.selectedPair} ${res.direction.label} | Size=${res.formattedSize} | Lev=${res.leverage}x | Margen=${QuickTradeCalculator.formatUsdt(res.marginUsed)} USDT | MaxLoss=${QuickTradeCalculator.formatUsdt(res.maxLossAtSl)} USDT | Liq=$liqStr"
        appendLog(LogLevel.CALC, summary)
        val inlineStatus =
          if (marketWarning != null) {
            InlineTradeStatus(
              LogLevel.WARN,
              "Se abrirá a mercado · Size ${res.formattedSize} · ${res.leverage}x · Liq $liqStr",
            )
          } else {
            InlineTradeStatus(
              LogLevel.CALC,
              "Válida · Size ${res.formattedSize} · ${res.leverage}x · Liq $liqStr",
            )
          }
        _uiState.update {
          it.copy(
            isCalculating = false,
            calculationResult = res,
            executionWarning = marketWarning,
            isConfirmModalVisible = openModalOnSuccess,
            lastInlineStatus = inlineStatus,
          )
        }
      }
    }
  }

  fun onDismissConfirmModal() {
    _uiState.update { it.copy(isConfirmModalVisible = false) }
  }

  fun onConfirmExecuteOrder() {
    val state = _uiState.value
    val calc = state.calculationResult ?: return
    if (state.isExecuting) return

    val exchange = state.selectedExchange
    val gateway = activeGateway(exchange)
    val contract = state.selectedContract

    viewModelScope.launch {
      // 1. Lock execution button in UI
      _uiState.update {
        it.copy(isConfirmModalVisible = false, isExecuting = true, lastInlineStatus = null)
      }

      // 1b. Pre-flight ticker check for warning logging only (never blocks execution)
      val freshTicker = gateway.fetchTicker(state.selectedPair).getOrNull()
      val checkEntry = calc.formattedEntryPrice.toDoubleOrNull()
      val marketWarning =
        if (checkEntry != null) {
          QuickTradeCalculator.validatePassiveLimitPrice(
            direction = calc.direction,
            entryPrice = checkEntry,
            livePrice = freshTicker?.lastPrice ?: state.livePrice,
            bestBid = freshTicker?.bestBid ?: state.liveBestBid,
            bestAsk = freshTicker?.bestAsk ?: state.liveBestAsk,
            pricePlace = contract?.pricePlace ?: 4,
            priceEndStep = contract?.priceEndStep ?: 1,
          )
        } else null
      if (marketWarning != null) {
        appendLog(LogLevel.WARN, marketWarning)
      }

      appendLog(
        LogLevel.INFO,
        "[${exchange.displayName}] Ejecutando ${calc.direction.label} ${state.selectedPair} (1ª LIMIT Post-Only → 2ª Market si no empeora SL / LIMIT GTC): leverage=${calc.leverage}x...",
      )

      // 2. Prepare margin mode (ISOLATED) & verified set_leverage
      val levResult =
        gateway.prepareAndSetLeverage(
          symbol = state.selectedPair,
          leverage = calc.leverage,
          direction = calc.direction,
          posMode = state.posMode,
        )

      if (levResult.isFailure) {
        val err = levResult.exceptionOrNull()
        val msg = "Fallo en configuración de margen/leverage (sin envío): ${err?.message}"
        appendLog(LogLevel.ERROR, msg)
        _uiState.update {
          it.copy(isExecuting = false, lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg))
        }
        return@launch
      }

      appendLog(
        LogLevel.INFO,
        "Margen isolated y leverage ${calc.leverage}x verificados. Intentando 1ª opción LIMIT Post-Only...",
      )

      // 3. Always try LIMIT POST_ONLY first
      val limitResult =
        gateway.placeLimitOrder(
          symbol = state.selectedPair,
          direction = calc.direction,
          formattedPrice = calc.formattedEntryPrice,
          formattedSize = calc.formattedSize,
          formattedStopLoss = calc.formattedStopLossPrice,
          posMode = state.posMode,
          postOnly = true,
        )

      var executedMode = "LIMIT_POST_ONLY"
      var finalOrderId: String? = limitResult.getOrNull()

      if (limitResult.isFailure) {
        val limitErr = limitResult.exceptionOrNull()
        val isExchangeRejected =
          (limitErr as? ExchangeApiException)?.let {
            !it.isRateLimit && (it.httpCode != null || it.apiCode != null)
          } == true

        if (!isExchangeRejected) {
          val msg = "Fallo en LIMIT (sin reintento automático): ${limitErr?.message}"
          appendLog(LogLevel.ERROR, msg)
          _uiState.update {
            it.copy(isExecuting = false, lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg))
          }
          return@launch
        }

        // 4. Re-check fresh live price: allow MARKET only if opening at market will NOT worsen SL distance
        val postLimitTicker = gateway.fetchTicker(state.selectedPair).getOrNull() ?: freshTicker
        val isMarketSafe =
          checkEntry != null &&
            postLimitTicker != null &&
            QuickTradeCalculator.isMarketFallbackSafeForSl(
              direction = calc.direction,
              entryPrice = checkEntry,
              livePrice = postLimitTicker.lastPrice,
              bestBid = postLimitTicker.bestBid,
              bestAsk = postLimitTicker.bestAsk,
            )

        if (isMarketSafe) {
          appendLog(
            LogLevel.WARN,
            "LIMIT Post-Only no aplicó (${limitErr?.message}) y mercado está en zona favorable para SL. Ejecutando 2ª opción a MARKET...",
          )
          val marketResult =
            gateway.placeMarketOrder(
              symbol = state.selectedPair,
              direction = calc.direction,
              formattedSize = calc.formattedSize,
              formattedStopLoss = calc.formattedStopLossPrice,
              posMode = state.posMode,
            )
          if (marketResult.isFailure) {
            val mktErr = marketResult.exceptionOrNull()
            val msg = "Fallo en LIMIT y en MARKET fallback: ${mktErr?.message}"
            appendLog(LogLevel.ERROR, msg)
            _uiState.update {
              it.copy(isExecuting = false, lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg))
            }
            return@launch
          }
          executedMode = "MARKET"
          finalOrderId = marketResult.getOrThrow()
        } else {
          appendLog(
            LogLevel.WARN,
            "LIMIT Post-Only no aplicó (${limitErr?.message}); mercado empeoraría riesgo al SL. Dejando LIMIT GTC a ${calc.formattedEntryPrice}...",
          )
          val gtcResult =
            gateway.placeLimitOrder(
              symbol = state.selectedPair,
              direction = calc.direction,
              formattedPrice = calc.formattedEntryPrice,
              formattedSize = calc.formattedSize,
              formattedStopLoss = calc.formattedStopLossPrice,
              posMode = state.posMode,
              postOnly = false,
            )
          if (gtcResult.isFailure) {
            val gtcErr = gtcResult.exceptionOrNull()
            val msg =
              "Fallo en LIMIT Post-Only y en LIMIT GTC (Market bloqueado para proteger tu SL): ${gtcErr?.message}"
            appendLog(LogLevel.ERROR, msg)
            _uiState.update {
              it.copy(isExecuting = false, lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg))
            }
            return@launch
          }
          executedMode = "LIMIT_GTC"
          finalOrderId = gtcResult.getOrThrow()
        }
      }

      val orderId = finalOrderId ?: "OK"
      calc.formattedStopLossPrice.toDoubleOrNull()?.let { slPrice ->
        trackedStopLossByKey["${exchange.id}:${state.selectedPair}_${calc.direction.name}"] = slPrice
      }

      val okMsg =
        when (executedMode) {
          "MARKET" ->
            "ORDEN ABIERTA A MARKET (2ª opción) [${exchange.displayName}] | ID=$orderId | ${state.selectedPair} ${calc.direction.label} ${calc.formattedSize} (SL ${calc.formattedStopLossPrice})"
          "LIMIT_GTC" ->
            "ORDEN LIMIT GTC ENVIADA [${exchange.displayName}] | ID=$orderId | ${state.selectedPair} ${calc.direction.label} ${calc.formattedSize} @ ${calc.formattedEntryPrice} (SL ${calc.formattedStopLossPrice})"
          else ->
            "ORDEN LIMIT POST-ONLY ENVIADA [${exchange.displayName}] | ID=$orderId | ${state.selectedPair} ${calc.direction.label} ${calc.formattedSize} @ ${calc.formattedEntryPrice} (SL ${calc.formattedStopLossPrice})"
        }
      appendLog(LogLevel.SUCCESS, okMsg)

      // 5. Unlock execute button & refresh balance/positions
      _uiState.update {
        it.copy(
          isExecuting = false,
          executionWarning = null,
          lastInlineStatus =
            when (executedMode) {
              "MARKET" ->
                InlineTradeStatus(
                  LogLevel.WARN,
                  "Abierta a MARKET (2ª opción): ${state.selectedPair} ${calc.direction.label} ${calc.formattedSize}",
                )
              "LIMIT_GTC" ->
                InlineTradeStatus(
                  LogLevel.SUCCESS,
                  "Orden LIMIT GTC enviada (${state.selectedPair} ${calc.direction.label} @ ${calc.formattedEntryPrice})",
                )
              else ->
                InlineTradeStatus(
                  LogLevel.SUCCESS,
                  "Orden LIMIT Post-Only enviada (${state.selectedPair} ${calc.direction.label} @ ${calc.formattedEntryPrice})",
                )
            },
        )
      }
      delay(400L)
      refreshBalance()
    }
  }

  fun onRequestClosePosition(position: OpenPosition) {
    _uiState.update { it.copy(positionToConfirmClose = position) }
  }

  fun onDismissClosePosition() {
    _uiState.update { it.copy(positionToConfirmClose = null) }
  }

  fun onConfirmClosePosition() {
    val state = _uiState.value
    val position = state.positionToConfirmClose ?: return
    if (position.id in state.closingPositionIds) return

    val exchange = state.selectedExchange
    val gateway = activeGateway(exchange)
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          positionToConfirmClose = null,
          closingPositionIds = it.closingPositionIds + position.id,
        )
      }
      val result = gateway.closeOpenPosition(position = position, posMode = state.posMode)
      result
        .onSuccess {
          manuallyClosedKeys.add("${exchange.id}:${positionKey(position)}")
          appendLog(
            LogLevel.SUCCESS,
            "[${exchange.displayName}] Posición cerrada: ${position.symbol} ${position.direction.label}",
          )
          _uiState.update {
            it.copy(
              closingPositionIds = it.closingPositionIds - position.id,
              lastInlineStatus =
                InlineTradeStatus(
                  LogLevel.SUCCESS,
                  "Cerrada: ${position.symbol} (${position.direction.label})",
                ),
            )
          }
          delay(350L)
          if (_uiState.value.selectedExchange == exchange) {
            refreshBalance()
          }
        }
        .onFailure { err ->
          val msg = "Error cerrando ${position.symbol}: ${err.message}"
          appendLog(LogLevel.ERROR, msg)
          _uiState.update {
            it.copy(
              closingPositionIds = it.closingPositionIds - position.id,
              lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
            )
          }
        }
    }
  }

  fun onCancelPendingOrder(order: PendingOrder) {
    val state = _uiState.value
    if (order.orderId in state.cancelingOrderIds) return

    val exchange = state.selectedExchange
    val gateway = activeGateway(exchange)
    viewModelScope.launch {
      _uiState.update { it.copy(cancelingOrderIds = it.cancelingOrderIds + order.orderId) }
      val result = gateway.cancelPendingOrder(symbol = order.symbol, orderId = order.orderId)
      result
        .onSuccess {
          appendLog(
            LogLevel.SUCCESS,
            "[${exchange.displayName}] Orden pendiente cancelada: ${order.symbol} (${order.orderId})",
          )
          _uiState.update {
            it.copy(
              cancelingOrderIds = it.cancelingOrderIds - order.orderId,
              lastInlineStatus =
                InlineTradeStatus(
                  LogLevel.INFO,
                  "Orden pendiente cancelada (${order.symbol})",
                ),
            )
          }
          delay(300L)
          refreshBalance()
        }
        .onFailure { err ->
          val msg = "Error cancelando orden ${order.symbol}: ${err.message}"
          appendLog(LogLevel.ERROR, msg)
          _uiState.update {
            it.copy(
              cancelingOrderIds = it.cancelingOrderIds - order.orderId,
              lastInlineStatus = InlineTradeStatus(LogLevel.ERROR, msg),
            )
          }
        }
    }
  }

  fun onClearLogs() {
    _uiState.update { it.copy(logs = emptyList()) }
  }

  fun onShowPairSheet(show: Boolean) {
    _uiState.update { it.copy(isPairSheetVisible = show) }
  }

  private fun appendLog(level: LogLevel, message: String) {
    val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
    val entry =
      LogEntry(
        id = logIdGen.getAndIncrement(),
        timestamp = ts,
        level = level,
        message = message,
      )
    _uiState.update { state ->
      val updated = (state.logs + entry).takeLast(150)
      state.copy(logs = updated)
    }
  }

  private fun sanitizeDecimalInput(input: String): String {
    val normalized = input.replace(',', '.')
    var dotSeen = false
    return buildString {
      for (ch in normalized) {
        when {
          ch.isDigit() -> append(ch)
          ch == '.' && !dotSeen -> {
            dotSeen = true
            append(ch)
          }
        }
      }
    }
  }

  override fun onCleared() {
    tickerJob?.cancel()
    accountAndPositionsJob?.cancel()
    favoritesJob?.cancel()
    equityHistoryObserverJob?.cancel()
    alertDismissJob?.cancel()
    historyFetchJob?.cancel()
    super.onCleared()
  }
}
