package com.example.data.repository

import com.example.data.network.BitgetApiResponse
import com.example.data.network.BitgetApiService
import com.example.data.network.BitgetCancelOrderRequest
import com.example.data.network.BitgetClosePositionRequest
import com.example.data.network.BitgetErrorBody
import com.example.data.network.BitgetNetworkModule
import com.example.data.network.BitgetSigner
import com.example.data.network.PlaceOrderRequest
import com.example.data.network.SetLeverageRequest
import com.example.data.network.SetMarginModeRequest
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import okhttp3.ResponseBody
import retrofit2.Response

class BitgetRepository(
  private val api: BitgetApiService = BitgetNetworkModule.apiService,
  private val moshi: Moshi = BitgetNetworkModule.moshi,
) : ExchangeGateway {

  override val exchangeId: ExchangeId = ExchangeId.BITGET

  private val errorAdapter by lazy { moshi.adapter(BitgetErrorBody::class.java) }

  override fun hasValidCredentials(): Boolean = BitgetSigner.hasValidCredentials()

  override suspend fun fetchAccountBalance(): Result<AccountSummary> = runCatching {
    requireCredentials()
    val response = api.getAccounts(BitgetApiService.PRODUCT_TYPE_USDT_FUTURES)
    val accounts = unwrapResponse(response, "accounts")
    val usdtAccount =
      accounts.firstOrNull {
        it.marginCoin.equals(BitgetApiService.MARGIN_COIN_USDT, ignoreCase = true)
      }
        ?: throw ExchangeApiException(
          message = "No se encontró cuenta de margen USDT en USDT-FUTURES."
        )

    val available =
      usdtAccount.available?.toDoubleOrNull()
        ?: usdtAccount.isolatedMaxAvailable?.toDoubleOrNull()
        ?: 0.0
    val equity = usdtAccount.usdtEquity?.toDoubleOrNull()
    val posMode = usdtAccount.posMode ?: "one_way_mode"
    AccountSummary(availableUsdt = available, posMode = posMode, liveEquityUsdt = equity)
  }

  override suspend fun fetchContracts(): Result<List<ContractSpec>> = runCatching {
    val response = api.getContracts(BitgetApiService.PRODUCT_TYPE_USDT_FUTURES)
    val dtos = unwrapResponse(response, "contracts")
    dtos
      .filter { it.symbolStatus == null || it.symbolStatus == "normal" }
      .mapNotNull { dto ->
        val sizeMultStr = dto.sizeMultiplier ?: return@mapNotNull null
        val sizeMult = sizeMultStr.toDoubleOrNull() ?: return@mapNotNull null
        val minTradeNum = dto.minTradeNum?.toDoubleOrNull() ?: sizeMult
        val minTradeUsdt = dto.minTradeUSDT?.toDoubleOrNull() ?: 5.0
        val takerFee = dto.takerFeeRate?.toDoubleOrNull() ?: 0.0006
        val maxLever = dto.maxLever?.toDoubleOrNull()?.toInt() ?: 125
        val pricePlace = dto.pricePlace?.toIntOrNull() ?: 2
        val priceEndStep = dto.priceEndStep?.toIntOrNull()?.takeIf { it >= 1 } ?: 1
        val volumePlace = dto.volumePlace?.toIntOrNull() ?: 4

        ContractSpec(
          symbol = dto.symbol,
          baseCoin = dto.baseCoin,
          quoteCoin = dto.quoteCoin,
          minTradeNum = minTradeNum,
          minTradeUSDT = minTradeUsdt,
          sizeMultiplier = sizeMult,
          sizeMultiplierStr = sizeMultStr,
          pricePlace = pricePlace,
          priceEndStep = priceEndStep,
          volumePlace = volumePlace,
          takerFeeRate = takerFee,
          maxLever = maxLever,
          symbolStatus = dto.symbolStatus ?: "normal",
        )
      }
      .sortedBy { it.symbol }
  }

  override suspend fun fetchRiskTiers(symbol: String): Result<List<RiskTier>> = runCatching {
    val response =
      api.getRiskTiers(
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        symbol = symbol,
      )
    val dtos = unwrapResponseNullable(response, "risk_tiers").orEmpty()
    dtos
      .mapIndexedNotNull { idx, dto ->
        val mmr = dto.keepMarginRate?.toDoubleOrNull() ?: return@mapIndexedNotNull null
        val start = dto.startUnit?.toDoubleOrNull() ?: 0.0
        val end = dto.endUnit?.toDoubleOrNull() ?: Double.MAX_VALUE
        val lever = dto.leverage?.toDoubleOrNull()?.toInt() ?: 0
        val level = dto.level?.toIntOrNull() ?: (idx + 1)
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
    val response =
      api.getTicker(
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        symbol = symbol,
      )
    val list = unwrapResponse(response, "ticker")
    val dto =
      list.firstOrNull()
        ?: throw ExchangeApiException(message = "Ticker vacío para $symbol")
    val price =
      dto.lastPr?.toDoubleOrNull()
        ?: throw ExchangeApiException(message = "Precio inválido en ticker de $symbol")
    val changePct = dto.change24h?.toDoubleOrNull()?.times(100.0)
    val bestBid = dto.bidPr?.toDoubleOrNull()?.takeIf { it > 0.0 }
    val bestAsk = dto.askPr?.toDoubleOrNull()?.takeIf { it > 0.0 }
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
      api.getCandles(
        symbol = symbol,
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        granularity = timeframe.bitgetGranularity,
        limit = limit.coerceIn(10, 200),
      )
    val rows = unwrapResponseNullable(response, "candles").orEmpty()
    rows
      .mapNotNull { row ->
        if (row.size < 5) return@mapNotNull null
        val ts = row[0].toLongOrNull()?.takeIf { it > 0L } ?: return@mapNotNull null
        val open = row[1].toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val highRaw = row[2].toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val lowRaw = row[3].toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val close = row[4].toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() } ?: return@mapNotNull null
        val vol = row.getOrNull(5)?.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() } ?: 0.0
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
    val (posDtos, planDtos) =
      coroutineScope {
        val posDeferred = async {
          val resp =
            api.getAllPositions(
              productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
              marginCoin = BitgetApiService.MARGIN_COIN_USDT,
            )
          unwrapResponseNullable(resp, "all-position").orEmpty()
        }
        val planDeferred = async {
          runCatching {
            val resp =
              api.getPendingPlanOrders(
                productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
                planType = "profit_loss",
              )
            unwrapResponseNullable(resp, "orders-plan-pending")?.entrustedList.orEmpty()
          }.getOrDefault(emptyList())
        }
        posDeferred.await() to planDeferred.await()
      }

    // Build SL/TP lookup by symbol + holdSide (or symbol wildcard if holdSide absent)
    val slByKey = mutableMapOf<String, Double>()
    val tpByKey = mutableMapOf<String, Double>()
    for (plan in planDtos) {
      val sym = plan.symbol ?: continue
      val planSide =
        (plan.holdSide ?: plan.posSide ?: "").lowercase().takeIf { it == "long" || it == "short" }
      val key = if (planSide != null) "${sym}_$planSide" else sym
      val type = plan.planType.orEmpty().lowercase()
      val trig = plan.triggerPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
      val slDirect = plan.stopLossTriggerPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }
      val tpDirect = plan.stopSurplusTriggerPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }

      if (slDirect != null) slByKey[key] = slDirect
      if (tpDirect != null) tpByKey[key] = tpDirect
      if (trig != null) {
        when {
          type.contains("loss") -> slByKey[key] = trig
          type.contains("profit") || type.contains("surplus") -> tpByKey[key] = trig
        }
      }
    }

    posDtos.mapNotNull { dto ->
      val size = dto.total?.toDoubleOrNull() ?: 0.0
      if (size <= 0.0) return@mapNotNull null

      val direction =
        if (dto.holdSide.equals("short", ignoreCase = true)) TradeDirection.SHORT
        else TradeDirection.LONG
      val entryPrice =
        dto.openPriceAvg?.toDoubleOrNull()
          ?: dto.avgPrice?.toDoubleOrNull()
          ?: dto.openAvgPrice?.toDoubleOrNull()
          ?: return@mapNotNull null
      val unrealizedPnl =
        dto.unrealizedPL?.toDoubleOrNull()
          ?: dto.unrealizedProfit?.toDoubleOrNull()
          ?: 0.0
      val marginUsed =
        dto.marginSize?.toDoubleOrNull()
          ?: dto.positionMargin?.toDoubleOrNull()
          ?: 0.0
      val leverage = dto.leverage?.toDoubleOrNull()?.toInt() ?: 1
      val liqPrice =
        (dto.liquidationPrice?.toDoubleOrNull() ?: dto.liqPrice?.toDoubleOrNull())?.takeIf {
          it > 0.0
        }
      val markPrice = dto.markPrice?.toDoubleOrNull()
      // Real native breakEvenPrice returned directly by Bitget API
      val nativeBreakEven = dto.breakEvenPrice?.toDoubleOrNull()?.takeIf { it > 0.0 }

      val lookupKey = "${dto.symbol}_${direction.holdSide}"
      val slPrice =
        (dto.stopLoss?.toDoubleOrNull() ?: dto.presetStopLossPrice?.toDoubleOrNull())?.takeIf {
          it > 0.0
        } ?: slByKey[lookupKey] ?: slByKey[dto.symbol]
      val tpPrice =
        (dto.takeProfit?.toDoubleOrNull() ?: dto.presetStopSurplusPrice?.toDoubleOrNull())
          ?.takeIf { it > 0.0 } ?: tpByKey[lookupKey] ?: tpByKey[dto.symbol]

      val spec = contractMap[dto.symbol]

      OpenPosition(
        id = "${dto.symbol}_${direction.holdSide}",
        symbol = dto.symbol,
        direction = direction,
        size = size,
        entryPrice = entryPrice,
        markPrice = markPrice,
        unrealizedPnl = unrealizedPnl,
        marginUsed = marginUsed,
        leverage = leverage,
        liquidationPrice = liqPrice,
        breakEvenPrice = nativeBreakEven,
        isBreakEvenExchangeNative = nativeBreakEven != null,
        stopLossPrice = slPrice,
        takeProfitPrice = tpPrice,
        openedAtMillis = dto.cTime?.toLongOrNull() ?: dto.uTime?.toLongOrNull() ?: 0L,
        pricePlace = spec?.pricePlace ?: 2,
        volumePlace = spec?.volumePlace ?: 3,
      )
    }
  }

  override suspend fun fetchPendingOrders(
    contractMap: Map<String, ContractSpec>
  ): Result<List<PendingOrder>> = runCatching {
    requireCredentials()
    val response = api.getPendingOrders(BitgetApiService.PRODUCT_TYPE_USDT_FUTURES)
    val data = unwrapResponseNullable(response, "orders-pending")
    val list = data?.entrustedList.orEmpty()
    list.mapNotNull { dto ->
      val orderId = dto.orderId ?: return@mapNotNull null
      val symbol = dto.symbol ?: return@mapNotNull null
      val price = dto.price?.toDoubleOrNull() ?: return@mapNotNull null
      val qty =
        (dto.size?.toDoubleOrNull() ?: dto.baseVolume?.toDoubleOrNull()) ?: return@mapNotNull null
      if (qty <= 0.0) return@mapNotNull null

      val direction =
        when {
          dto.posSide.equals("short", ignoreCase = true) -> TradeDirection.SHORT
          dto.posSide.equals("long", ignoreCase = true) -> TradeDirection.LONG
          dto.side.equals("sell", ignoreCase = true) -> TradeDirection.SHORT
          else -> TradeDirection.LONG
        }
      val spec = contractMap[symbol]
      PendingOrder(
        orderId = orderId,
        symbol = symbol,
        direction = direction,
        price = price,
        qty = qty,
        filledQty = dto.filledQty?.toDoubleOrNull() ?: 0.0,
        leverage = dto.leverage?.toDoubleOrNull()?.toInt(),
        stopLossPrice = dto.presetStopLossPrice?.toDoubleOrNull()?.takeIf { it > 0.0 },
        takeProfitPrice = dto.presetStopSurplusPrice?.toDoubleOrNull()?.takeIf { it > 0.0 },
        pricePlace = spec?.pricePlace ?: 2,
        volumePlace = spec?.volumePlace ?: 3,
        status = dto.status ?: "LIVE",
      )
    }
  }

  override suspend fun cancelPendingOrder(symbol: String, orderId: String): Result<Unit> =
    runCatching {
      requireCredentials()
      val response =
        api.cancelOrder(
          BitgetCancelOrderRequest(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
            orderId = orderId,
          )
        )
      unwrapRawPost(response, "cancel_order")
    }

  override suspend fun closeOpenPosition(position: OpenPosition, posMode: String): Result<Unit> =
    runCatching {
      requireCredentials()
      val holdSide =
        if (posMode.equals("hedge_mode", ignoreCase = true)) position.direction.holdSide else null
      val response =
        api.closePositions(
          BitgetClosePositionRequest(
            symbol = position.symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            holdSide = holdSide,
          )
        )
      unwrapRawPost(response, "close_positions")
    }

  override suspend fun prepareAndSetLeverage(
    symbol: String,
    leverage: Int,
    direction: TradeDirection,
    posMode: String,
  ): Result<Unit> = setLeverage(symbol, leverage, direction, posMode)

  suspend fun setLeverage(
    symbol: String,
    leverage: Int,
    direction: TradeDirection,
    posMode: String,
  ): Result<Unit> = runCatching {
    requireCredentials()

    // 1. Read authoritative symbol account config (marginMode, posMode, current isolated leverage)
    val initialAccount =
      runCatching {
        unwrapResponse(
          api.getSingleAccount(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
          ),
          "single_account",
        )
      }.getOrNull()

    val effectivePosMode = initialAccount?.posMode ?: posMode
    val isHedge = effectivePosMode.equals("hedge_mode", ignoreCase = true)

    // 2. Explicitly switch margin mode to ISOLATED if not already isolated (required in Bitget V2!)
    val currentMarginMode = initialAccount?.marginMode
    if (!currentMarginMode.equals(BitgetApiService.MARGIN_MODE_ISOLATED, ignoreCase = true)) {
      val modeResp =
        api.setMarginMode(
          SetMarginModeRequest(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
            marginMode = BitgetApiService.MARGIN_MODE_ISOLATED,
          )
        )
      val modeData = unwrapResponse(modeResp, "set_margin_mode")
      if (
        modeData.marginMode != null &&
          !modeData.marginMode.equals(BitgetApiService.MARGIN_MODE_ISOLATED, ignoreCase = true)
      ) {
        throw ExchangeApiException(
          message =
            "Bitget no cambió $symbol a modo isolated (actual: ${modeData.marginMode}). Cierra posiciones u órdenes abiertas en ese par."
        )
      }
    }

    // 3. Apply target leverage for this symbol / side
    val holdSide = if (isHedge) direction.holdSide else null
    val request =
      SetLeverageRequest(
        symbol = symbol,
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        marginCoin = BitgetApiService.MARGIN_COIN_USDT,
        marginMode = BitgetApiService.MARGIN_MODE_ISOLATED,
        leverage = leverage.toString(),
        longLeverage =
          if (isHedge && direction == TradeDirection.LONG) leverage.toString() else null,
        shortLeverage =
          if (isHedge && direction == TradeDirection.SHORT) leverage.toString() else null,
        holdSide = holdSide,
      )
    val response = api.setLeverage(request)
    val levData = unwrapResponse(response, "set_leverage")

    // 4. Strictly verify Bitget actually applied BOTH isolated mode and target leverage
    val verifiedAccount =
      runCatching {
        unwrapResponse(
          api.getSingleAccount(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
          ),
          "verify_account",
        )
      }.getOrNull()

    val verifiedMode = verifiedAccount?.marginMode ?: levData.marginMode
    if (
      verifiedMode != null &&
        !verifiedMode.equals(BitgetApiService.MARGIN_MODE_ISOLATED, ignoreCase = true)
    ) {
      throw ExchangeApiException(
        message =
          "Bitget mantuvo $symbol en modo $verifiedMode en lugar de isolated. Orden abortada."
      )
    }

    val appliedLev =
      if (isHedge && direction == TradeDirection.SHORT) {
        verifiedAccount?.isolatedShortLever?.toDoubleOrNull()?.toInt()
          ?: levData.shortLeverage?.toDoubleOrNull()?.toInt()
      } else {
        verifiedAccount?.isolatedLongLever?.toDoubleOrNull()?.toInt()
          ?: levData.longLeverage?.toDoubleOrNull()?.toInt()
      }

    if (appliedLev != null && appliedLev != leverage) {
      throw ExchangeApiException(
        message =
          "Bitget mantuvo apalancamiento ${appliedLev}x (solicitado ${leverage}x) en $symbol. Cierra posiciones/órdenes pendientes en ese par o revisa el límite máximo."
      )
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
        unwrapResponse(
          api.getSingleAccount(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
          ),
          "single_account_order",
        ).posMode
      }.getOrNull() ?: posMode
    val tradeSide = if (livePosMode.equals("hedge_mode", ignoreCase = true)) "open" else null
    val forceMode = if (postOnly) "post_only" else "gtc"
    val request =
      PlaceOrderRequest(
        symbol = symbol,
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        marginMode = BitgetApiService.MARGIN_MODE_ISOLATED,
        marginCoin = BitgetApiService.MARGIN_COIN_USDT,
        size = formattedSize,
        price = formattedPrice,
        side = direction.apiSide,
        tradeSide = tradeSide,
        orderType = "limit",
        force = forceMode,
        presetStopLossPrice = formattedStopLoss,
      )
    val response = api.placeOrder(request)
    val data = unwrapResponse(response, if (postOnly) "place_order_post_only" else "place_order_gtc")
    val orderId =
      data.orderId?.takeIf { it.isNotBlank() }
        ?: throw ExchangeApiException(
          apiCode = if (postOnly) "POST_ONLY_CANCELED" else "LIMIT_GTC_FAILED",
          message = "Bitget no devolvió orderId (LIMIT ${forceMode.uppercase()} rechazada).",
        )
    verifyBitgetOrderAliveOrThrow(
      symbol = symbol,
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
        unwrapResponse(
          api.getSingleAccount(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            marginCoin = BitgetApiService.MARGIN_COIN_USDT,
          ),
          "single_account_market_order",
        ).posMode
      }.getOrNull() ?: posMode
    val tradeSide = if (livePosMode.equals("hedge_mode", ignoreCase = true)) "open" else null
    val request =
      PlaceOrderRequest(
        symbol = symbol,
        productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
        marginMode = BitgetApiService.MARGIN_MODE_ISOLATED,
        marginCoin = BitgetApiService.MARGIN_COIN_USDT,
        size = formattedSize,
        price = null,
        side = direction.apiSide,
        tradeSide = tradeSide,
        orderType = "market",
        force = null,
        presetStopLossPrice = formattedStopLoss,
      )
    val response = api.placeOrder(request)
    val data = unwrapResponse(response, "place_market_order")
    val orderId =
      data.orderId?.takeIf { it.isNotBlank() }
        ?: throw ExchangeApiException(
          apiCode = "MARKET_FAILED",
          message = "Bitget no devolvió orderId en orden MARKET.",
        )
    verifyBitgetOrderAliveOrThrow(
      symbol = symbol,
      orderId = orderId,
      orderKind = "MARKET",
    )
    orderId
  }

  private suspend fun verifyBitgetOrderAliveOrThrow(
    symbol: String,
    orderId: String,
    orderKind: String,
  ) {
    val isPostOnlyLimit = orderKind == "POST_ONLY"
    delay(220L)
    var lastApiErr: ExchangeApiException? = null
    suspend fun fetchDetail(): com.example.data.network.BitgetOrderDetailDto? =
      try {
        unwrapResponse(
          api.getOrderDetail(
            symbol = symbol,
            productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
            orderId = orderId,
          ),
          "order_detail",
        )
      } catch (e: ExchangeApiException) {
        lastApiErr = e
        null
      } catch (_: Throwable) {
        null
      }

    var detail = fetchDetail()
    var stateLower = (detail?.state ?: detail?.status)?.lowercase().orEmpty()
    if (detail == null || stateLower == "init") {
      delay(200L)
      detail = fetchDetail() ?: detail
      stateLower = (detail?.state ?: detail?.status)?.lowercase().orEmpty()
    }

    if (detail == null && isPostOnlyLimit && lastApiErr != null && !lastApiErr!!.isRateLimit) {
      val stillPending =
        runCatching {
          unwrapResponseNullable(
            api.getPendingOrders(BitgetApiService.PRODUCT_TYPE_USDT_FUTURES),
            "orders_pending_verify",
          )?.entrustedList.orEmpty().any { it.orderId == orderId }
        }.getOrNull()
      if (stillPending == false) {
        throw ExchangeApiException(
          apiCode = "POST_ONLY_CANCELED",
          message =
            "Bitget rechazó o canceló LIMIT Post-Only automáticamente (${lastApiErr?.message}).",
        )
      }
    }

    val filledVol = detail?.baseVolume?.toDoubleOrNull() ?: 0.0
    if (stateLower in setOf("canceled", "cancelled", "rejected") && filledVol <= 0.0) {
      val reasonSuffix = detail?.cancelReason?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
      when (orderKind) {
        "POST_ONLY" ->
          throw ExchangeApiException(
            apiCode = "POST_ONLY_CANCELED",
            message = "Bitget canceló LIMIT Post-Only automáticamente ($stateLower)$reasonSuffix.",
          )
        "GTC" ->
          throw ExchangeApiException(
            apiCode = "LIMIT_GTC_CANCELED",
            message = "Bitget no dejó activa la orden LIMIT GTC ($stateLower)$reasonSuffix.",
          )
        else ->
          throw ExchangeApiException(
            apiCode = "MARKET_CANCELED",
            message = "Bitget no ejecutó la orden MARKET ($stateLower)$reasonSuffix.",
          )
      }
    }
  }

  override suspend fun fetchClosedPositionDeltas(limit: Int): Result<List<ClosedTradeDelta>> =
    runCatching {
      requireCredentials()
      val response =
        api.getHistoryPositions(
          productType = BitgetApiService.PRODUCT_TYPE_USDT_FUTURES,
          limit = limit.coerceIn(1, 100),
        )
      val list = unwrapResponseNullable(response, "history-position")?.list.orEmpty()
      list.mapNotNull { dto ->
        val net =
          (dto.netProfit?.toDoubleOrNull() ?: dto.pnl?.toDoubleOrNull()) ?: return@mapNotNull null
        val ts =
          (dto.utime?.toLongOrNull()
            ?: dto.uTime?.toLongOrNull()
            ?: dto.ctime?.toLongOrNull()
            ?: dto.cTime?.toLongOrNull()) ?: return@mapNotNull null
        ClosedTradeDelta(
          closedAtMillis = ts,
          netProfitUsdt = net,
          symbol = dto.symbol ?: "FUTURES",
        )
      }
    }

  private fun requireCredentials() {
    if (!BitgetSigner.hasValidCredentials()) {
      throw ExchangeApiException(
        message =
          "Credenciales Bitget no configuradas. Agrégalas en Configuración (⚙)."
      )
    }
  }

  private fun <T> unwrapResponse(
    response: Response<BitgetApiResponse<T>>,
    endpointTag: String,
  ): T {
    return unwrapResponseNullable(response, endpointTag)
      ?: throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = response.body()?.code,
        message = "[$endpointTag] Campo 'data' nulo en respuesta.",
      )
  }

  private fun <T> unwrapResponseNullable(
    response: Response<BitgetApiResponse<T>>,
    endpointTag: String,
  ): T? {
    if (!response.isSuccessful) {
      val rawErr = response.errorBody()?.string()
      val parsed =
        rawErr?.let { runCatching { errorAdapter.fromJson(it) }.getOrNull() }
      val code = parsed?.code
      val msg = parsed?.msg ?: response.message().ifBlank { "HTTP ${response.code()}" }
      val isRateLimit = response.code() == 429 || code == "429" || code == "40014"
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = code,
        message = "[$endpointTag] HTTP ${response.code()}${code?.let { " ($it)" } ?: ""}: $msg",
        isRateLimit = isRateLimit,
      )
    }

    val body =
      response.body()
        ?: throw ExchangeApiException(message = "[$endpointTag] Respuesta vacía del servidor.")
    if (body.code != "00000") {
      val isRateLimit = body.code == "429" || body.code == "40014"
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = body.code,
        message = "[$endpointTag] Error Bitget ${body.code}: ${body.msg ?: "Desconocido"}",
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
        apiCode = code,
        message = "[$endpointTag] HTTP ${response.code()}${code?.let { " ($it)" } ?: ""}: $msg",
        isRateLimit = response.code() == 429 || code == "429" || code == "40014",
      )
    }
    if (parsed?.code != null && parsed.code != "00000") {
      throw ExchangeApiException(
        httpCode = response.code(),
        apiCode = parsed.code,
        message = "[$endpointTag] Error Bitget ${parsed.code}: ${parsed.msg ?: "Desconocido"}",
        isRateLimit = parsed.code == "429" || parsed.code == "40014",
      )
    }
  }
}
