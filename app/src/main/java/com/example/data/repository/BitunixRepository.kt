package com.example.data.repository

import com.example.data.network.BitunixApiResponse
import com.example.data.network.BitunixApiService
import com.example.data.network.BitunixCancelOrderItem
import com.example.data.network.BitunixCancelOrdersRequest
import com.example.data.network.BitunixChangeLeverageRequest
import com.example.data.network.BitunixChangeMarginModeRequest
import com.example.data.network.BitunixErrorBody
import com.example.data.network.BitunixFlashCloseRequest
import com.example.data.network.BitunixNetworkModule
import com.example.data.network.BitunixPlaceOrderRequest
import com.example.data.network.BitunixSigner
import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ClosedTradeDelta
import com.example.domain.model.ContractSpec
import com.example.domain.model.ExchangeId
import com.example.domain.model.OpenPosition
import com.example.domain.model.PendingOrder
import com.example.domain.model.RiskTier
import com.example.domain.model.TradeDirection
import com.squareup.moshi.Moshi
import java.math.BigDecimal
import kotlin.math.abs
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import okhttp3.ResponseBody
import retrofit2.Response

class BitunixRepository(
  private val api: BitunixApiService = BitunixNetworkModule.apiService,
  private val moshi: Moshi = BitunixNetworkModule.moshi,
) : ExchangeGateway {

  override val exchangeId: ExchangeId = ExchangeId.BITUNIX

  private val errorAdapter by lazy { moshi.adapter(BitunixErrorBody::class.java) }

  override fun hasValidCredentials(): Boolean = BitunixSigner.hasValidCredentials()

  override suspend fun fetchAccountBalance(): Result<AccountSummary> = runCatching {
    requireCredentials()
    val response = api.getAccount(BitunixApiService.MARGIN_COIN_USDT)
    val dto = unwrapResponse(response, "bitunix/account")
    val available = dto.available?.toDoubleOrNull() ?: 0.0
    val crossUnr = dto.crossUnrealizedPNL?.toDoubleOrNull() ?: 0.0
    val isoUnr = dto.isolationUnrealizedPNL?.toDoubleOrNull() ?: 0.0
    val margin = dto.margin?.toDoubleOrNull() ?: 0.0
    val posMode = dto.positionMode ?: "ONE_WAY"
    val unrealizedSum = crossUnr + isoUnr
    AccountSummary(
      availableUsdt = available,
      posMode = posMode,
      liveEquityUsdt = available + margin + unrealizedSum,
      unrealizedPnlSum = unrealizedSum,
    )
  }

  override suspend fun fetchContracts(): Result<List<ContractSpec>> = runCatching {
    val response = api.getTradingPairs()
    val dtos = unwrapResponse(response, "bitunix/trading_pairs")
    val takerFee = BitunixSigner.takerFeeRate

    dtos
      .filter {
        (it.symbolStatus == null || it.symbolStatus.equals("OPEN", ignoreCase = true)) &&
          (it.isApiSupported != false)
      }
      .mapNotNull { dto ->
        val volumePlace = (dto.basePrecision ?: 3).coerceAtLeast(0)
        val pricePlace = (dto.quotePrecision ?: 2).coerceAtLeast(0)
        val stepBd = BigDecimal.ONE.movePointLeft(volumePlace)
        val stepStr = stepBd.toPlainString()
        val sizeMult = stepBd.toDouble()
        val minTradeNum = dto.minTradeVolume?.toDoubleOrNull() ?: sizeMult
        val maxLever = dto.maxLeverage ?: 125

        ContractSpec(
          symbol = dto.symbol,
          baseCoin = dto.base,
          quoteCoin = dto.quote,
          minTradeNum = minTradeNum,
          minTradeUSDT = 0.0,
          sizeMultiplier = sizeMult,
          sizeMultiplierStr = stepStr,
          pricePlace = pricePlace,
          volumePlace = volumePlace,
          takerFeeRate = takerFee,
          maxLever = maxLever,
          symbolStatus = dto.symbolStatus ?: "OPEN",
        )
      }
      .sortedBy { it.symbol }
  }

  override suspend fun fetchRiskTiers(symbol: String): Result<List<RiskTier>> = runCatching {
    val response = api.getPositionTiers(symbol)
    val dtos = unwrapResponseNullable(response, "bitunix/position_tiers").orEmpty()
    dtos
      .mapIndexedNotNull { idx, dto ->
        val mmr = dto.maintenanceMarginRate?.toDoubleOrNull() ?: return@mapIndexedNotNull null
        val start = dto.startValue?.toDoubleOrNull() ?: 0.0
        val end = dto.endValue?.toDoubleOrNull() ?: Double.MAX_VALUE
        val lever = dto.leverage ?: 0
        val level = dto.level ?: (idx + 1)
        RiskTier(
          level = level,
          startUnit = start,
          endUnit = end,
          keepMarginRate = mmr,
          maxLever = lever,
        )
      }
      .sortedBy { it.startUnit }
  }

  override suspend fun fetchTicker(symbol: String): Result<LiveTicker> = runCatching {
    val response = api.getTickers(symbol)
    val list = unwrapResponse(response, "bitunix/tickers")
    val dto =
      list.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) }
        ?: list.firstOrNull()
        ?: throw ExchangeApiException(message = "Ticker vacío para $symbol")
    val price =
      dto.lastPrice?.toDoubleOrNull()
        ?: dto.last?.toDoubleOrNull()
        ?: throw ExchangeApiException(message = "Precio inválido en ticker de $symbol")
    val open24h = dto.open?.toDoubleOrNull()
    val changePct =
      if (open24h != null && open24h > 0.0) ((price - open24h) / open24h) * 100.0 else null
    val bestBid = dto.bidPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    val bestAsk = dto.askPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
    LiveTicker(
      symbol = dto.symbol,
      lastPrice = price,
      change24hPct = changePct,
      bestBid = bestBid,
      bestAsk = bestAsk,
    )
  }

  override suspend fun fetchKlines(
    symbol: String,
    timeframe: ChartTimeframe,
    limit: Int,
  ): Result<List<CandlePoint>> = runCatching {
    val response =
      api.getKlines(
        symbol = symbol,
        interval = timeframe.bitunixInterval,
        limit = limit.coerceIn(10, 200),
      )
    val rows = unwrapResponseNullable(response, "bitunix/kline").orEmpty()
    rows
      .mapNotNull { dto ->
        val ts = dto.time?.takeIf { it > 0L } ?: return@mapNotNull null
        val open = dto.open?.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val highRaw = dto.high?.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val lowRaw = dto.low?.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val close = dto.close?.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val vol = dto.baseVol?.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() } ?: 0.0
        CandlePoint(
          timestampMillis = ts,
          open = open,
          high = maxOf(open, highRaw, lowRaw, close),
          low = minOf(open, highRaw, lowRaw, close),
          close = close,
          volume = vol,
        )
      }
      .associateBy { it.timestampMillis }
      .values
      .sortedBy { it.timestampMillis }
  }

  override suspend fun fetchOpenPositions(
    contractMap: Map<String, ContractSpec>
  ): Result<List<OpenPosition>> = runCatching {
    requireCredentials()
    val (posDtos, tpslList) =
      coroutineScope {
        val posDeferred = async {
          val resp = api.getPendingPositions()
          unwrapResponseNullable(resp, "bitunix/pending_positions").orEmpty()
        }
        val tpslDeferred = async {
          runCatching {
            val resp = api.getPendingTpSlOrders()
            unwrapResponseNullable(resp, "bitunix/tpsl_pending")?.orderList.orEmpty()
          }.getOrDefault(emptyList())
        }
        posDeferred.await() to tpslDeferred.await()
      }

    val slByPositionId = mutableMapOf<String, Double>()
    val tpByPositionId = mutableMapOf<String, Double>()
    val slBySymbol = mutableMapOf<String, Double>()
    val tpBySymbol = mutableMapOf<String, Double>()
    for (tpSl in tpslList) {
      val sl = tpSl.slPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
      val tp = tpSl.tpPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
      val posId = tpSl.positionId
      val sym = tpSl.symbol
      if (!posId.isNullOrBlank()) {
        if (sl != null) slByPositionId[posId] = sl
        if (tp != null) tpByPositionId[posId] = tp
      }
      if (!sym.isNullOrBlank()) {
        if (sl != null && sym !in slBySymbol) slBySymbol[sym] = sl
        if (tp != null && sym !in tpBySymbol) tpBySymbol[sym] = tp
      }
    }

    posDtos.mapNotNull { dto ->
      val qty = dto.qty?.toDoubleOrNull() ?: 0.0
      if (qty <= 0.0) return@mapNotNull null

      val direction =
        if (dto.side.equals("SHORT", ignoreCase = true) || dto.side.equals("SELL", ignoreCase = true))
          TradeDirection.SHORT
        else TradeDirection.LONG
      val avgOpenPrice = dto.avgOpenPrice?.toDoubleOrNull() ?: return@mapNotNull null
      val unrealizedPnl = dto.unrealizedPNL?.toDoubleOrNull() ?: 0.0
      val marginUsed = dto.margin?.toDoubleOrNull() ?: 0.0
      val leverage = dto.leverage ?: 1
      val liqPrice = dto.liqPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
      val markPrice = dto.markPrice?.toDoubleOrNull()

      // Data-based Break-Even using actual deducted entry fee + accumulated funding from API
      val realFeeCost = abs(dto.fee?.toDoubleOrNull() ?: 0.0)
      val realFundingSigned = dto.funding?.toDoubleOrNull() ?: 0.0
      val netPaidCosts = realFeeCost + realFundingSigned
      val dataBasedBreakEven =
        when (direction) {
          TradeDirection.LONG -> avgOpenPrice + (netPaidCosts / qty)
          TradeDirection.SHORT -> avgOpenPrice - (netPaidCosts / qty)
        }.takeIf { it > 0.0 && it.isFinite() }

      val posId = dto.positionId ?: "${dto.symbol}_${direction.name}"
      val slPrice = dto.positionId?.let { slByPositionId[it] } ?: slBySymbol[dto.symbol]
      val tpPrice = dto.positionId?.let { tpByPositionId[it] } ?: tpBySymbol[dto.symbol]
      val spec = contractMap[dto.symbol]

      OpenPosition(
        id = posId,
        symbol = dto.symbol,
        direction = direction,
        size = qty,
        entryPrice = avgOpenPrice,
        markPrice = markPrice,
        unrealizedPnl = unrealizedPnl,
        marginUsed = marginUsed,
        leverage = leverage,
        liquidationPrice = liqPrice,
        breakEvenPrice = dataBasedBreakEven,
        isBreakEvenExchangeNative = false,
        stopLossPrice = slPrice,
        takeProfitPrice = tpPrice,
        openedAtMillis = dto.ctime?.toLongOrNull() ?: dto.mtime?.toLongOrNull() ?: 0L,
        pricePlace = spec?.pricePlace ?: 2,
        volumePlace = spec?.volumePlace ?: 3,
      )
    }
  }

  override suspend fun fetchPendingOrders(
    contractMap: Map<String, ContractSpec>
  ): Result<List<PendingOrder>> = runCatching {
    requireCredentials()
    val response = api.getPendingOrders()
    val data = unwrapResponseNullable(response, "bitunix/get_pending_orders")
    val list = data?.orderList.orEmpty()
    list.mapNotNull { dto ->
      val orderId = dto.orderId ?: return@mapNotNull null
      val symbol = dto.symbol ?: return@mapNotNull null
      val price = dto.price?.toDoubleOrNull() ?: return@mapNotNull null
      val qty = dto.qty?.toDoubleOrNull() ?: return@mapNotNull null
      if (qty <= 0.0) return@mapNotNull null

      val direction =
        if (dto.side.equals("SELL", ignoreCase = true) || dto.side.equals("SHORT", ignoreCase = true)) {
          TradeDirection.SHORT
        } else {
          TradeDirection.LONG
        }
      val spec = contractMap[symbol]
      PendingOrder(
        orderId = orderId,
        symbol = symbol,
        direction = direction,
        price = price,
        qty = qty,
        filledQty = dto.tradeQty?.toDoubleOrNull() ?: 0.0,
        leverage = dto.leverage,
        stopLossPrice = dto.slPrice?.toDoubleOrNull()?.takeIf { it > 0.0 },
        takeProfitPrice = dto.tpPrice?.toDoubleOrNull()?.takeIf { it > 0.0 },
        pricePlace = spec?.pricePlace ?: 2,
        volumePlace = spec?.volumePlace ?: 3,
        status = dto.status ?: "NEW",
      )
    }
  }

  override suspend fun cancelPendingOrder(symbol: String, orderId: String): Result<Unit> =
    runCatching {
      requireCredentials()
      val response =
        api.cancelOrders(
          BitunixCancelOrdersRequest(
            symbol = symbol,
            orderList = listOf(BitunixCancelOrderItem(orderId = orderId)),
          )
        )
      unwrapRawPost(response, "bitunix/cancel_orders")
    }

  override suspend fun closeOpenPosition(position: OpenPosition, posMode: String): Result<Unit> =
    runCatching {
      requireCredentials()
      val response =
        api.flashClosePosition(BitunixFlashCloseRequest(positionId = position.id))
      unwrapRawPost(response, "bitunix/flash_close_position")
    }

  override suspend fun prepareAndSetLeverage(
    symbol: String,
    leverage: Int,
    direction: TradeDirection,
    posMode: String,
  ): Result<Unit> = runCatching {
    requireCredentials()

    val (symbolPositions, symbolOrders) =
      coroutineScope {
        val posDef = async {
          runCatching {
            unwrapResponseNullable(api.getPendingPositions(symbol), "bitunix/pending_positions")
              .orEmpty()
              .filter { (it.qty?.toDoubleOrNull() ?: 0.0) > 0.0 }
          }.getOrDefault(emptyList())
        }
        val ordDef = async {
          runCatching {
            unwrapResponseNullable(api.getPendingOrders(), "bitunix/get_pending_orders")
              ?.orderList
              .orEmpty()
              .filter { it.symbol.equals(symbol, ignoreCase = true) }
          }.getOrDefault(emptyList())
        }
        posDef.await() to ordDef.await()
      }

    val existingMarginModes =
      (symbolPositions.mapNotNull { it.marginMode } + symbolOrders.mapNotNull { it.marginMode })
        .distinct()
    val existingCross =
      existingMarginModes.any { it.contains("CROSS", ignoreCase = true) }
    if (existingCross) {
      throw ExchangeApiException(
        message =
          "Bitunix tiene posiciones u órdenes en modo CROSS para $symbol. Ciérralas para operar en ISOLATED."
      )
    }

    val hasActiveOnSymbol = symbolPositions.isNotEmpty() || symbolOrders.isNotEmpty()
    val alreadyIsolated =
      existingMarginModes.any { it.contains("ISOLAT", ignoreCase = true) }

    // Only skip change_margin_mode if symbol already has active isolated position/order
    // (Bitunix rejects change_margin_mode when positions or pending orders exist)
    if (!hasActiveOnSymbol || !alreadyIsolated) {
      val marginRes = runCatching {
        val marginResp =
          api.changeMarginMode(
            BitunixChangeMarginModeRequest(
              symbol = symbol,
              marginCoin = BitunixApiService.MARGIN_COIN_USDT,
              marginMode = BitunixApiService.MARGIN_MODE_ISOLATION,
            )
          )
        unwrapRawPost(marginResp, "bitunix/change_margin_mode")
      }
      if (marginRes.isFailure) {
        if (!alreadyIsolated) {
          throw marginRes.exceptionOrNull()!!
        }
      }
    }

    val existingLeverages =
      (symbolPositions.mapNotNull { it.leverage } + symbolOrders.mapNotNull { it.leverage })
        .distinct()
    val levAttempt = runCatching {
      val levResp =
        api.changeLeverage(
          BitunixChangeLeverageRequest(
            symbol = symbol,
            marginCoin = BitunixApiService.MARGIN_COIN_USDT,
            leverage = leverage,
          )
        )
      unwrapRawPost(levResp, "bitunix/change_leverage")
    }

    if (levAttempt.isFailure) {
      val existingMatches = existingLeverages.size == 1 && existingLeverages.first() == leverage
      if (!existingMatches) {
        val actualDesc =
          existingLeverages.firstOrNull()?.let { " (actual en Bitunix: ${it}x)" } ?: ""
        throw ExchangeApiException(
          message =
            "Bitunix no pudo fijar ${leverage}x en $symbol$actualDesc: ${levAttempt.exceptionOrNull()?.message}"
        )
      }
    } else if (hasActiveOnSymbol) {
      val postPositions =
        runCatching {
          unwrapResponseNullable(api.getPendingPositions(symbol), "bitunix/verify_positions")
            .orEmpty()
            .filter { (it.qty?.toDoubleOrNull() ?: 0.0) > 0.0 }
        }.getOrDefault(emptyList())
      val mismatchedLev = postPositions.mapNotNull { it.leverage }.firstOrNull { it != leverage }
      if (mismatchedLev != null) {
        throw ExchangeApiException(
          message =
            "Bitunix mantuvo apalancamiento ${mismatchedLev}x (solicitado ${leverage}x) en $symbol por posición abierta. Orden abortada."
        )
      }
    }
    Unit
  }

  override suspend fun placeLimitOrder(
    symbol: String,
    direction: TradeDirection,
    formattedPrice: String,
    formattedSize: String,
    formattedStopLoss: String,
    posMode: String,
    postOnly: Boolean,
  ): Result<String> = runCatching {
    requireCredentials()
    val livePosMode =
      runCatching {
        unwrapResponse(api.getAccount(BitunixApiService.MARGIN_COIN_USDT), "bitunix/account")
          .positionMode
      }.getOrNull() ?: posMode
    val bitunixSide = if (direction == TradeDirection.LONG) "BUY" else "SELL"
    val tradeSide = if (livePosMode.equals("HEDGE", ignoreCase = true)) "OPEN" else null
    val effectMode = if (postOnly) "POST_ONLY" else "GTC"
    val request =
      BitunixPlaceOrderRequest(
        symbol = symbol,
        side = bitunixSide,
        tradeSide = tradeSide,
        orderType = "LIMIT",
        qty = formattedSize,
        price = formattedPrice,
        effect = effectMode,
        slPrice = formattedStopLoss,
        slOrderType = "MARKET",
        slStopType = "MARK_PRICE",
      )
    val response = api.placeOrder(request)
    val data =
      unwrapResponse(
        response,
        if (postOnly) "bitunix/place_order_post_only" else "bitunix/place_order_gtc",
      )
    val orderId =
      data.orderId?.takeIf { it.isNotBlank() }
        ?: throw ExchangeApiException(
          apiCode = if (postOnly) "POST_ONLY_CANCELED" else "LIMIT_GTC_FAILED",
          message = "Bitunix no devolvió orderId (LIMIT $effectMode rechazada).",
        )
    verifyBitunixOrderAliveOrThrow(
      orderId = orderId,
      orderKind = if (postOnly) "POST_ONLY" else "GTC",
    )
    orderId
  }

  override suspend fun placeMarketOrder(
    symbol: String,
    direction: TradeDirection,
    formattedSize: String,
    formattedStopLoss: String,
    posMode: String,
  ): Result<String> = runCatching {
    requireCredentials()
    val livePosMode =
      runCatching {
        unwrapResponse(api.getAccount(BitunixApiService.MARGIN_COIN_USDT), "bitunix/account")
          .positionMode
      }.getOrNull() ?: posMode
    val bitunixSide = if (direction == TradeDirection.LONG) "BUY" else "SELL"
    val tradeSide = if (livePosMode.equals("HEDGE", ignoreCase = true)) "OPEN" else null
    val request =
      BitunixPlaceOrderRequest(
        symbol = symbol,
        side = bitunixSide,
        tradeSide = tradeSide,
        orderType = "MARKET",
        qty = formattedSize,
        price = null,
        effect = null,
        slPrice = formattedStopLoss,
        slOrderType = "MARKET",
        slStopType = "MARK_PRICE",
      )
    val response = api.placeOrder(request)
    val data = unwrapResponse(response, "bitunix/place_market_order")
    val orderId =
      data.orderId?.takeIf { it.isNotBlank() }
        ?: throw ExchangeApiException(
          apiCode = "MARKET_FAILED",
          message = "Bitunix no devolvió orderId en orden MARKET.",
        )
    verifyBitunixOrderAliveOrThrow(orderId = orderId, orderKind = "MARKET")
    orderId
  }

  private suspend fun verifyBitunixOrderAliveOrThrow(
    orderId: String,
    orderKind: String,
  ) {
    val isPostOnlyLimit = orderKind == "POST_ONLY"
    delay(220L)
    var lastApiErr: ExchangeApiException? = null
    suspend fun fetchDetail(): com.example.data.network.BitunixOrderDetailDto? =
      try {
        unwrapResponse(api.getOrderDetail(orderId = orderId), "bitunix/order_detail")
      } catch (e: ExchangeApiException) {
        lastApiErr = e
        null
      } catch (_: Throwable) {
        null
      }

    var detail = fetchDetail()
    var statusUpper = detail?.status?.uppercase().orEmpty()
    if (detail == null || statusUpper == "INIT") {
      delay(200L)
      detail = fetchDetail() ?: detail
      statusUpper = detail?.status?.uppercase().orEmpty()
    }

    if (detail == null && isPostOnlyLimit && lastApiErr != null && !lastApiErr!!.isRateLimit) {
      val stillPending =
        runCatching {
          unwrapResponseNullable(api.getPendingOrders(), "bitunix/pending_orders_verify")
            ?.orderList
            .orEmpty()
            .any { it.orderId == orderId }
        }.getOrNull()
      if (stillPending == false) {
        throw ExchangeApiException(
          apiCode = "POST_ONLY_CANCELED",
          message =
            "Bitunix rechazó o canceló LIMIT Post-Only automáticamente (${lastApiErr?.message}).",
        )
      }
    }

    val filledQty = detail?.tradeQty?.toDoubleOrNull() ?: 0.0
    if (statusUpper in setOf("CANCELED", "CANCELLED", "REJECTED") && filledQty <= 0.0) {
      when (orderKind) {
        "POST_ONLY" ->
          throw ExchangeApiException(
            apiCode = "POST_ONLY_CANCELED",
            message = "Bitunix canceló LIMIT Post-Only automáticamente ($statusUpper).",
          )
        "GTC" ->
          throw ExchangeApiException(
            apiCode = "LIMIT_GTC_CANCELED",
            message = "Bitunix no dejó activa la orden LIMIT GTC ($statusUpper).",
          )
        else ->
          throw ExchangeApiException(
            apiCode = "MARKET_CANCELED",
            message = "Bitunix no ejecutó la orden MARKET ($statusUpper).",
          )
      }
    }
  }

  override suspend fun fetchClosedPositionDeltas(limit: Int): Result<List<ClosedTradeDelta>> =
    runCatching {
      requireCredentials()
      val response = api.getHistoryPositions(limit = limit.coerceIn(1, 100))
      val list =
        unwrapResponseNullable(response, "bitunix/history_positions")?.positionList.orEmpty()
      list.mapNotNull { dto ->
        val realized = dto.realizedPNL?.toDoubleOrNull() ?: return@mapNotNull null
        val fee = dto.fee?.toDoubleOrNull() ?: 0.0
        val funding = dto.funding?.toDoubleOrNull() ?: 0.0
        val net = realized + fee + funding
        val ts =
          (dto.mtime?.toLongOrNull() ?: dto.ctime?.toLongOrNull()) ?: return@mapNotNull null
        ClosedTradeDelta(
          closedAtMillis = ts,
          netProfitUsdt = net,
          symbol = dto.symbol ?: "FUTURES",
        )
      }
    }

  private fun requireCredentials() {
    if (!BitunixSigner.hasValidCredentials()) {
      throw ExchangeApiException(
        message =
          "Credenciales Bitunix no configuradas. Agrégalas en Configuración (⚙)."
      )
    }
  }

  private fun <T> unwrapResponse(
    response: Response<BitunixApiResponse<T>>,
    endpointTag: String,
  ): T {
    return unwrapResponseNullable(response, endpointTag)
      ?: throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = response.body()?.code?.toString(),
        message = "[$endpointTag] Campo 'data' nulo en respuesta.",
      )
  }

  private fun <T> unwrapResponseNullable(
    response: Response<BitunixApiResponse<T>>,
    endpointTag: String,
  ): T? {
    if (!response.isSuccessful) {
      val rawErr = response.errorBody()?.string()
      val parsed = rawErr?.let { runCatching { errorAdapter.fromJson(it) }.getOrNull() }
      val code = parsed?.code
      val msg = parsed?.msg ?: response.message().ifBlank { "HTTP ${response.code()}" }
      val isRateLimit = response.code() == 429 || code == 429
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = code?.toString(),
        message = "[$endpointTag] HTTP ${response.code()}${code?.let { " ($it)" } ?: ""}: $msg",
        isRateLimit = isRateLimit,
      )
    }

    val body =
      response.body()
        ?: throw ExchangeApiException(message = "[$endpointTag] Respuesta vacía del servidor.")
    if (body.code != 0) {
      val isRateLimit = body.code == 429
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = body.code.toString(),
        message = "[$endpointTag] Error Bitunix ${body.code}: ${body.msg ?: "Desconocido"}",
        isRateLimit = isRateLimit,
      )
    }
    return body.data
  }

  private fun unwrapRawPost(
    response: Response<ResponseBody>,
    endpointTag: String,
  ) {
    val raw =
      if (response.isSuccessful) response.body()?.string()
      else response.errorBody()?.string()
    val parsed = raw?.let { runCatching { errorAdapter.fromJson(it) }.getOrNull() }
    if (!response.isSuccessful) {
      val code = parsed?.code
      val msg = parsed?.msg ?: response.message().ifBlank { "HTTP ${response.code()}" }
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = code?.toString(),
        message = "[$endpointTag] HTTP ${response.code()}${code?.let { " ($it)" } ?: ""}: $msg",
        isRateLimit = response.code() == 429 || code == 429,
      )
    }
    if (parsed != null && parsed.code != null && parsed.code != 0) {
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = parsed.code.toString(),
        message = "[$endpointTag] Error Bitunix ${parsed.code}: ${parsed.msg ?: "Desconocido"}",
        isRateLimit = parsed.code == 429,
      )
    }
  }
}
