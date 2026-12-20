package com.example.data.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BitunixApiResponse<T>(
  val code: Int,
  val msg: String?,
  val data: T? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixErrorBody(
  val code: Int? = null,
  val msg: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixAccountDto(
  val marginCoin: String? = null,
  val available: String? = null,
  val frozen: String? = null,
  val margin: String? = null,
  val transfer: String? = null,
  val positionMode: String? = null,
  val crossUnrealizedPNL: String? = null,
  val isolationUnrealizedPNL: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixTradingPairDto(
  val symbol: String,
  val base: String,
  val quote: String,
  val minTradeVolume: String? = null,
  val maxLimitOrderVolume: String? = null,
  val maxMarketOrderVolume: String? = null,
  val basePrecision: Int? = null,
  val quotePrecision: Int? = null,
  val maxLeverage: Int? = null,
  val minLeverage: Int? = null,
  val defaultLeverage: Int? = null,
  val defaultMarginMode: String? = null,
  val symbolStatus: String? = null,
  val isApiSupported: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixPositionTierDto(
  val symbol: String? = null,
  val level: Int? = null,
  val startValue: String? = null,
  val endValue: String? = null,
  val leverage: Int? = null,
  val maintenanceMarginRate: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixTickerDto(
  val symbol: String,
  val markPrice: String? = null,
  val lastPrice: String? = null,
  val last: String? = null,
  val open: String? = null,
  val quoteVol: String? = null,
  val baseVol: String? = null,
  val bidPrice: String? = null,
  val askPrice: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixPendingPositionDto(
  val positionId: String? = null,
  val symbol: String,
  val qty: String? = null,
  val side: String? = null,
  val leverage: Int? = null,
  val marginMode: String? = null,
  val positionMode: String? = null,
  val avgOpenPrice: String? = null,
  val fee: String? = null,
  val funding: String? = null,
  val realizedPNL: String? = null,
  val unrealizedPNL: String? = null,
  val liqPrice: String? = null,
  val margin: String? = null,
  val markPrice: String? = null,
  val ctime: String? = null,
  val mtime: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixChangeMarginModeRequest(
  val symbol: String,
  val marginCoin: String,
  val marginMode: String,
)

@JsonClass(generateAdapter = true)
data class BitunixChangeLeverageRequest(
  val symbol: String,
  val marginCoin: String,
  val leverage: Int,
)

@JsonClass(generateAdapter = true)
data class BitunixPlaceOrderRequest(
  val symbol: String,
  val side: String,
  val tradeSide: String? = null,
  val orderType: String,
  val qty: String,
  val price: String? = null,
  val effect: String? = "POST_ONLY",
  val slPrice: String,
  val slOrderType: String = "MARKET",
  val slStopType: String = "MARK_PRICE",
)

@JsonClass(generateAdapter = true)
data class BitunixPlaceOrderDataDto(
  val orderId: String? = null,
  val clientId: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixOrderDetailDto(
  val orderId: String? = null,
  val symbol: String? = null,
  val qty: String? = null,
  val tradeQty: String? = null,
  val price: String? = null,
  val orderType: String? = null,
  val effect: String? = null,
  val status: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixPendingOrdersDataDto(
  val orderList: List<BitunixPendingOrderDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixPendingOrderDto(
  val orderId: String? = null,
  val symbol: String? = null,
  val qty: String? = null,
  val tradeQty: String? = null,
  val price: String? = null,
  val side: String? = null,
  val tradeSide: String? = null,
  val positionMode: String? = null,
  val marginMode: String? = null,
  val leverage: Int? = null,
  val orderType: String? = null,
  val status: String? = null,
  val tpPrice: String? = null,
  val slPrice: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixTpSlOrdersDataDto(
  val orderList: List<BitunixTpSlOrderDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixTpSlOrderDto(
  val id: String? = null,
  val positionId: String? = null,
  val symbol: String? = null,
  val tpPrice: String? = null,
  val slPrice: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixCancelOrderItem(
  val orderId: String,
)

@JsonClass(generateAdapter = true)
data class BitunixCancelOrdersRequest(
  val symbol: String,
  val orderList: List<BitunixCancelOrderItem>,
)

@JsonClass(generateAdapter = true)
data class BitunixFlashCloseRequest(
  val positionId: String,
)

@JsonClass(generateAdapter = true)
data class BitunixHistoryPositionListDto(
  val positionList: List<BitunixHistoryPositionDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixHistoryPositionDto(
  val positionId: String? = null,
  val symbol: String? = null,
  val realizedPNL: String? = null,
  val fee: String? = null,
  val funding: String? = null,
  val ctime: String? = null,
  val mtime: String? = null,
)

@JsonClass(generateAdapter = true)
data class BitunixKlineDto(
  val open: String? = null,
  val high: String? = null,
  val low: String? = null,
  val close: String? = null,
  val baseVol: String? = null,
  val quoteVol: String? = null,
  val time: Long? = null,
)



