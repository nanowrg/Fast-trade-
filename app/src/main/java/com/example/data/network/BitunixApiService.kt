package com.example.data.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface BitunixApiService {

  @GET("/api/v1/futures/account")
  suspend fun getAccount(
    @Query("marginCoin") marginCoin: String = MARGIN_COIN_USDT
  ): Response<BitunixApiResponse<BitunixAccountDto>>

  @GET("/api/v1/futures/market/trading_pairs")
  suspend fun getTradingPairs(): Response<BitunixApiResponse<List<BitunixTradingPairDto>>>

  @GET("/api/v1/futures/position/get_position_tiers")
  suspend fun getPositionTiers(
    @Query("symbol") symbol: String
  ): Response<BitunixApiResponse<List<BitunixPositionTierDto>>>

  @GET("/api/v1/futures/market/tickers")
  suspend fun getTickers(
    @Query("symbols") symbols: String
  ): Response<BitunixApiResponse<List<BitunixTickerDto>>>

  @GET("/api/v1/futures/market/kline")
  suspend fun getKlines(
    @Query("symbol") symbol: String,
    @Query("interval") interval: String,
    @Query("limit") limit: Int = 60,
  ): Response<BitunixApiResponse<List<BitunixKlineDto>>>

  @GET("/api/v1/futures/position/get_pending_positions")
  suspend fun getPendingPositions(
    @Query("symbol") symbol: String? = null
  ): Response<BitunixApiResponse<List<BitunixPendingPositionDto>>>

  @POST("/api/v1/futures/account/change_margin_mode")
  suspend fun changeMarginMode(
    @Body request: BitunixChangeMarginModeRequest
  ): Response<ResponseBody>

  @POST("/api/v1/futures/account/change_leverage")
  suspend fun changeLeverage(
    @Body request: BitunixChangeLeverageRequest
  ): Response<ResponseBody>

  @POST("/api/v1/futures/trade/place_order")
  suspend fun placeOrder(
    @Body request: BitunixPlaceOrderRequest
  ): Response<BitunixApiResponse<BitunixPlaceOrderDataDto>>

  @GET("/api/v1/futures/trade/get_order_detail")
  suspend fun getOrderDetail(
    @Query("orderId") orderId: String
  ): Response<BitunixApiResponse<BitunixOrderDetailDto>>

  @GET("/api/v1/futures/trade/get_pending_orders")
  suspend fun getPendingOrders(
    @Query("limit") limit: Int = 100
  ): Response<BitunixApiResponse<BitunixPendingOrdersDataDto>>

  @GET("/api/v1/futures/tpsl/get_pending_orders")
  suspend fun getPendingTpSlOrders(
    @Query("limit") limit: Int = 100
  ): Response<BitunixApiResponse<BitunixTpSlOrdersDataDto>>

  @POST("/api/v1/futures/trade/cancel_orders")
  suspend fun cancelOrders(
    @Body request: BitunixCancelOrdersRequest
  ): Response<ResponseBody>

  @POST("/api/v1/futures/trade/flash_close_position")
  suspend fun flashClosePosition(
    @Body request: BitunixFlashCloseRequest
  ): Response<ResponseBody>

  @GET("/api/v1/futures/position/get_history_positions")
  suspend fun getHistoryPositions(
    @Query("limit") limit: Int = 40
  ): Response<BitunixApiResponse<BitunixHistoryPositionListDto>>

  companion object {
    const val BASE_URL = "https://fapi.bitunix.com"
    const val MARGIN_COIN_USDT = "USDT"
    const val MARGIN_MODE_ISOLATION = "ISOLATION"
  }
}
