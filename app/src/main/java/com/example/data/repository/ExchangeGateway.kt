package com.example.data.repository

import com.example.domain.model.CandlePoint
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.ClosedTradeDelta
import com.example.domain.model.ContractSpec
import com.example.domain.model.ExchangeId
import com.example.domain.model.OpenPosition
import com.example.domain.model.PendingOrder
import com.example.domain.model.RiskTier
import com.example.domain.model.TradeDirection

data class AccountSummary(
  val availableUsdt: Double,
  val posMode: String,
  val liveEquityUsdt: Double? = null,
  val unrealizedPnlSum: Double = 0.0,
)

data class LiveTicker(
  val symbol: String,
  val lastPrice: Double,
  val change24hPct: Double?,
  val bestBid: Double? = null,
  val bestAsk: Double? = null,
)

class ExchangeApiException(
  val httpCode: Int? = null,
  val apiCode: String? = null,
  override val message: String,
  val isRateLimit: Boolean = false,
) : Exception(message)

interface ExchangeGateway {
  val exchangeId: ExchangeId

  fun hasValidCredentials(): Boolean

  suspend fun fetchAccountBalance(): Result<AccountSummary>

  suspend fun fetchContracts(): Result<List<ContractSpec>>

  suspend fun fetchRiskTiers(symbol: String): Result<List<RiskTier>>

  suspend fun fetchTicker(symbol: String): Result<LiveTicker>

  suspend fun fetchKlines(
    symbol: String,
    timeframe: ChartTimeframe,
    limit: Int = 60,
  ): Result<List<CandlePoint>> = Result.success(emptyList())

  suspend fun fetchOpenPositions(contractMap: Map<String, ContractSpec>): Result<List<OpenPosition>>

  suspend fun fetchPendingOrders(contractMap: Map<String, ContractSpec>): Result<List<PendingOrder>>

  suspend fun cancelPendingOrder(symbol: String, orderId: String): Result<Unit>

  suspend fun closeOpenPosition(position: OpenPosition, posMode: String): Result<Unit>

  suspend fun prepareAndSetLeverage(
    symbol: String,
    leverage: Int,
    direction: TradeDirection,
    posMode: String,
  ): Result<Unit>

  suspend fun placeLimitOrder(
    symbol: String,
    direction: TradeDirection,
    formattedPrice: String,
    formattedSize: String,
    formattedStopLoss: String,
    posMode: String,
    postOnly: Boolean = true,
  ): Result<String>

  suspend fun placeMarketOrder(
    symbol: String,
    direction: TradeDirection,
    formattedSize: String,
    formattedStopLoss: String,
    posMode: String,
  ): Result<String>

  suspend fun fetchClosedPositionDeltas(limit: Int = 40): Result<List<ClosedTradeDelta>> =
    Result.success(emptyList())
}
