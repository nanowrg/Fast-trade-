package com.example.data.network

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface BitgetApiService {

  @GET("/api/v2/mix/account/accounts")
  suspend fun getAccounts(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES
  ): Response<BitgetApiResponse<List<AccountBalanceDto>>>

  @GET("/api/v2/mix/market/contracts")
  suspend fun getContracts(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES
  ): Response<BitgetApiResponse<List<ContractSpecDto>>>

  @GET("/api/v2/mix/market/query-position-lever")
  suspend fun getRiskTiers(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("symbol") symbol: String,
  ): Response<BitgetApiResponse<List<RiskTierDto>>>

  @GET("/api/v2/mix/market/ticker")
  suspend fun getTicker(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("symbol") symbol: String,
  ): Response<BitgetApiResponse<List<TickerDto>>>

  @GET("/api/v2/mix/market/candles")
  suspend fun getCandles(
    @Query("symbol") symbol: String,
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("granularity") granularity: String,
    @Query("limit") limit: Int = 60,
  ): Response<BitgetApiResponse<List<List<String>>>>

  @GET("/api/v2/mix/account/account")
  suspend fun getSingleAccount(
    @Query("symbol") symbol: String,
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("marginCoin") marginCoin: String = MARGIN_COIN_USDT,
  ): Response<BitgetApiResponse<BitgetSingleAccountDto>>

  @POST("/api/v2/mix/account/set-margin-mode")
  suspend fun setMarginMode(
    @Body request: SetMarginModeRequest
  ): Response<BitgetApiResponse<SetMarginModeDataDto>>

  @POST("/api/v2/mix/account/set-leverage")
  suspend fun setLeverage(
    @Body request: SetLeverageRequest
  ): Response<BitgetApiResponse<SetLeverageDataDto>>

  @POST("/api/v2/mix/order/place-order")
  suspend fun placeOrder(
    @Body request: PlaceOrderRequest
  ): Response<BitgetApiResponse<PlaceOrderDataDto>>

  @GET("/api/v2/mix/order/detail")
  suspend fun getOrderDetail(
    @Query("symbol") symbol: String,
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("orderId") orderId: String,
  ): Response<BitgetApiResponse<BitgetOrderDetailDto>>

  @GET("/api/v2/mix/position/all-position")
  suspend fun getAllPositions(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("marginCoin") marginCoin: String = MARGIN_COIN_USDT,
  ): Response<BitgetApiResponse<List<BitgetPositionDto>>>

  @GET("/api/v2/mix/order/orders-pending")
  suspend fun getPendingOrders(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
  ): Response<BitgetApiResponse<BitgetPendingOrdersDataDto>>

  @GET("/api/v2/mix/order/orders-plan-pending")
  suspend fun getPendingPlanOrders(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("planType") planType: String = "profit_loss",
  ): Response<BitgetApiResponse<BitgetPendingPlanOrdersDataDto>>

  @POST("/api/v2/mix/order/cancel-order")
  suspend fun cancelOrder(
    @Body request: BitgetCancelOrderRequest
  ): Response<ResponseBody>

  @POST("/api/v2/mix/order/close-positions")
  suspend fun closePositions(
    @Body request: BitgetClosePositionRequest
  ): Response<ResponseBody>

  @GET("/api/v2/mix/position/history-position")
  suspend fun getHistoryPositions(
    @Query("productType") productType: String = PRODUCT_TYPE_USDT_FUTURES,
    @Query("limit") limit: Int = 40,
  ): Response<BitgetApiResponse<BitgetHistoryPositionListDto>>

  companion object {
    const val BASE_URL = "https://api.bitget.com"
    const val PRODUCT_TYPE_USDT_FUTURES = "USDT-FUTURES"
    const val MARGIN_COIN_USDT = "USDT"
    const val MARGIN_MODE_ISOLATED = "isolated"
  }
}
