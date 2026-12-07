package com.example.data.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BitgetApiResponse<T>(
  val code: String,
  val msg: String?,
  val requestTime: Long? = null,
  val data: T? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetErrorBody(
  val code: String? = null,
  val msg: String? = null,
)

@JsonClass(generateAdapter = true)
data class AccountBalanceDto(
  val marginCoin: String,
  val locked: String? = null,
  val available: String? = null,
  val crossedMaxAvailable: String? = null,
  val isolatedMaxAvailable: String? = null,
  val usdtEquity: String? = null,
  val posMode: String? = null,
)

@JsonClass(generateAdapter = true)
data class ContractSpecDto(
  val symbol: String,
  val baseCoin: String,
  val quoteCoin: String,
  val minTradeNum: String? = null,
  val minTradeUSDT: String? = null,
  val sizeMultiplier: String? = null,
  val pricePlace: String? = null,
  val priceEndStep: String? = null,
  val volumePlace: String? = null,
  val takerFeeRate: String? = null,
  val maxLever: String? = null,
  val symbolStatus: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetSingleAccountDto(
  val marginCoin: String? = null,
  val available: String? = null,
  val isolatedMaxAvailable: String? = null,
  val crossedMaxAvailable: String? = null,
  val usdtEquity: String? = null,
  val marginMode: String? = null,
  val crossedMarginLeverage: String? = null,
  val isolatedLongLever: String? = null,
  val isolatedShortLever: String? = null,
  val posMode: String? = null,
)

@JsonClass(generateAdapter = true)
data class SetMarginModeRequest(
  val symbol: String,
  val productType: String,
  val marginCoin: String,
  val marginMode: String,
)

@JsonClass(generateAdapter = true)
data class SetMarginModeDataDto(
  val symbol: String? = null,
  val marginCoin: String? = null,
  val marginMode: String? = null,
)

@JsonClass(generateAdapter = true)
data class RiskTierDto(
  val symbol: String? = null,
  val level: String? = null,
  val startUnit: String? = null,
  val endUnit: String? = null,
  val keepMarginRate: String? = null,
  val leverage: String? = null,
)

@JsonClass(generateAdapter = true)
data class TickerDto(
  val symbol: String,
  val lastPr: String? = null,
  val markPrice: String? = null,
  val bidPr: String? = null,
  val askPr: String? = null,
  val high24h: String? = null,
  val low24h: String? = null,
  val change24h: String? = null,
)

@JsonClass(generateAdapter = true)
data class SetLeverageRequest(
  val symbol: String,
  val productType: String,
  val marginCoin: String,
  val marginMode: String? = null,
  val leverage: String,
  val longLeverage: String? = null,
  val shortLeverage: String? = null,
  val holdSide: String? = null,
)

@JsonClass(generateAdapter = true)
data class SetLeverageDataDto(
  val symbol: String? = null,
  val marginCoin: String? = null,
  val longLeverage: String? = null,
  val shortLeverage: String? = null,
  val crossMarginLeverage: String? = null,
  val marginMode: String? = null,
)

@JsonClass(generateAdapter = true)
data class PlaceOrderRequest(
  val symbol: String,
  val productType: String,
  val marginMode: String,
  val marginCoin: String,
  val size: String,
  val price: String? = null,
  val side: String,
  val tradeSide: String? = null,
  val orderType: String,
  val force: String? = null,
  val presetStopLossPrice: String,
)

@JsonClass(generateAdapter = true)
data class PlaceOrderDataDto(
  val orderId: String? = null,
  val clientOid: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetOrderDetailDto(
  val orderId: String? = null,
  val clientOid: String? = null,
  val symbol: String? = null,
  val size: String? = null,
  val baseVolume: String? = null,
  val price: String? = null,
  val priceAvg: String? = null,
  val state: String? = null,
  val status: String? = null,
  val cancelReason: String? = null,
  val force: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetPositionDto(
  val symbol: String,
  val marginCoin: String? = null,
  val holdSide: String? = null,
  val total: String? = null,
  val openPriceAvg: String? = null,
  val avgPrice: String? = null,
  val openAvgPrice: String? = null,
  val markPrice: String? = null,
  val unrealizedPL: String? = null,
  val unrealizedProfit: String? = null,
  val marginSize: String? = null,
  val positionMargin: String? = null,
  val leverage: String? = null,
  val liquidationPrice: String? = null,
  val liqPrice: String? = null,
  val breakEvenPrice: String? = null,
  val totalFee: String? = null,
  val deductedFee: String? = null,
  val stopLoss: String? = null,
  val takeProfit: String? = null,
  val presetStopLossPrice: String? = null,
  val presetStopSurplusPrice: String? = null,
  val cTime: String? = null,
  val uTime: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetPendingOrdersDataDto(
  val entrustedList: List<BitgetPendingOrderDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetPendingOrderDto(
  val orderId: String? = null,
  val symbol: String? = null,
  val size: String? = null,
  val baseVolume: String? = null,
  val filledQty: String? = null,
  val price: String? = null,
  val side: String? = null,
  val posSide: String? = null,
  val tradeSide: String? = null,
  val leverage: String? = null,
  val status: String? = null,
  val orderType: String? = null,
  val presetStopSurplusPrice: String? = null,
  val presetStopLossPrice: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetPendingPlanOrdersDataDto(
  val entrustedList: List<BitgetPlanOrderDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetPlanOrderDto(
  val orderId: String? = null,
  val symbol: String? = null,
  val holdSide: String? = null,
  val posSide: String? = null,
  val side: String? = null,
  val planType: String? = null,
  val triggerPrice: String? = null,
  val executePrice: String? = null,
  val stopLossTriggerPrice: String? = null,
  val stopSurplusTriggerPrice: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetCancelOrderRequest(
  val symbol: String,
  val productType: String,
  val marginCoin: String,
  val orderId: String,
)

@JsonClass(generateAdapter = true)
data class BitgetClosePositionRequest(
  val symbol: String,
  val productType: String,
  val holdSide: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetHistoryPositionListDto(
  val list: List<BitgetHistoryPositionDto>? = null,
  val endId: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitgetHistoryPositionDto(
  val positionId: String? = null,
  val id: String? = null,
  val symbol: String? = null,
  val pnl: String? = null,
  val netProfit: String? = null,
  val ctime: String? = null,
  val utime: String? = null,
  val cTime: String? = null,
  val uTime: String? = null,
)

