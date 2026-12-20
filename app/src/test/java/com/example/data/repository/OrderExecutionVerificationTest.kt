package com.example.data.repository

import com.example.data.network.AccountBalanceDto
import com.example.data.network.BitgetApiResponse
import com.example.data.network.BitgetApiService
import com.example.data.network.BitgetCancelOrderRequest
import com.example.data.network.BitgetClosePositionRequest
import com.example.data.network.BitgetHistoryPositionListDto
import com.example.data.network.BitgetOrderDetailDto
import com.example.data.network.BitgetPendingOrderDto
import com.example.data.network.BitgetPendingOrdersDataDto
import com.example.data.network.BitgetPendingPlanOrdersDataDto
import com.example.data.network.BitgetPositionDto
import com.example.data.network.BitgetSigner
import com.example.data.network.BitgetSingleAccountDto
import com.example.data.network.BitunixAccountDto
import com.example.data.network.BitunixApiResponse
import com.example.data.network.BitunixApiService
import com.example.data.network.BitunixCancelOrdersRequest
import com.example.data.network.BitunixChangeLeverageRequest
import com.example.data.network.BitunixChangeMarginModeRequest
import com.example.data.network.BitunixFlashCloseRequest
import com.example.data.network.BitunixHistoryPositionListDto
import com.example.data.network.BitunixKlineDto
import com.example.data.network.BitunixOrderDetailDto
import com.example.data.network.BitunixPendingOrderDto
import com.example.data.network.BitunixPendingOrdersDataDto
import com.example.data.network.BitunixPendingPositionDto
import com.example.data.network.BitunixPlaceOrderDataDto
import com.example.data.network.BitunixPlaceOrderRequest
import com.example.data.network.BitunixPositionTierDto
import com.example.data.network.BitunixSigner
import com.example.data.network.BitunixTickerDto
import com.example.data.network.BitunixTpSlOrdersDataDto
import com.example.data.network.BitunixTradingPairDto
import com.example.data.network.ContractSpecDto
import com.example.data.network.PlaceOrderDataDto
import com.example.data.network.PlaceOrderRequest
import com.example.data.network.RiskTierDto
import com.example.data.network.SetLeverageDataDto
import com.example.data.network.SetLeverageRequest
import com.example.data.network.SetMarginModeDataDto
import com.example.data.network.SetMarginModeRequest
import com.example.data.network.TickerDto
import com.example.domain.model.TradeDirection
import com.squareup.moshi.Moshi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class OrderExecutionVerificationTest {

  private val moshi = Moshi.Builder().build()

  @Before
  fun setUp() {
    BitgetSigner.updateManualCredentials("test_key", "test_secret", "test_pass")
    BitunixSigner.updateCredentials("test_key", "test_secret")
  }

  @After
  fun tearDown() {
    BitgetSigner.updateManualCredentials("", "", "")
    BitunixSigner.updateCredentials("", "")
  }

  @Test
  fun `Bitget placeLimitOrder throws POST_ONLY_CANCELED when exchange auto-cancels after init`() =
    runTest {
      val detailResponses =
        ArrayDeque(
          listOf(
            Response.success(
              BitgetApiResponse(
                code = "00000",
                msg = "success",
                data = BitgetOrderDetailDto(orderId = "bg-1", state = "init", baseVolume = "0"),
              )
            ),
            Response.success(
              BitgetApiResponse(
                code = "00000",
                msg = "success",
                data =
                  BitgetOrderDetailDto(
                    orderId = "bg-1",
                    state = "canceled",
                    baseVolume = "0",
                    cancelReason = "post_only_cancel",
                  ),
              )
            ),
          )
        )
      val fakeApi =
        FakeBitgetApiService(
          placeOrderHandler = {
            Response.success(
              BitgetApiResponse(
                code = "00000",
                msg = "success",
                data = PlaceOrderDataDto(orderId = "bg-1"),
              )
            )
          },
          orderDetailHandler = { detailResponses.removeFirst() },
        )
      val repo = BitgetRepository(api = fakeApi, moshi = moshi)

      val result =
        repo.placeLimitOrder(
          symbol = "HYPEUSDT",
          direction = TradeDirection.LONG,
          formattedPrice = "61.058",
          formattedSize = "0.14",
          formattedStopLoss = "60.195",
          posMode = "one_way_mode",
        )

      assertTrue(result.isFailure)
      val err = result.exceptionOrNull() as ExchangeApiException
      assertEquals("POST_ONLY_CANCELED", err.apiCode)
      assertEquals("post_only", fakeApi.placedOrders.single().force)
      assertEquals("limit", fakeApi.placedOrders.single().orderType)
    }

  @Test
  fun `Bitget placeLimitOrder throws POST_ONLY_CANCELED when order detail errors and pending list omits order`() =
    runTest {
      val fakeApi =
        FakeBitgetApiService(
          placeOrderHandler = {
            Response.success(
              BitgetApiResponse(
                code = "00000",
                msg = "success",
                data = PlaceOrderDataDto(orderId = "bg-gone"),
              )
            )
          },
          orderDetailHandler = {
            Response.error(
              400,
              """{"code":"40768","msg":"Order does not exist"}"""
                .toResponseBody("application/json".toMediaType()),
            )
          },
          pendingOrders = emptyList(),
        )
      val repo = BitgetRepository(api = fakeApi, moshi = moshi)

      val result =
        repo.placeLimitOrder(
          symbol = "HYPEUSDT",
          direction = TradeDirection.LONG,
          formattedPrice = "61.058",
          formattedSize = "0.14",
          formattedStopLoss = "60.195",
          posMode = "one_way_mode",
        )

      assertTrue(result.isFailure)
      val err = result.exceptionOrNull() as ExchangeApiException
      assertEquals("POST_ONLY_CANCELED", err.apiCode)
    }

  @Test
  fun `Bitget placeLimitOrder succeeds when order rests live in book`() = runTest {
    val fakeApi =
      FakeBitgetApiService(
        placeOrderHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data = PlaceOrderDataDto(orderId = "bg-live"),
            )
          )
        },
        orderDetailHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data = BitgetOrderDetailDto(orderId = "bg-live", state = "live", baseVolume = "0"),
            )
          )
        },
      )
    val repo = BitgetRepository(api = fakeApi, moshi = moshi)

    val result =
      repo.placeLimitOrder(
        symbol = "HYPEUSDT",
        direction = TradeDirection.LONG,
        formattedPrice = "59.500",
        formattedSize = "0.14",
        formattedStopLoss = "58.900",
        posMode = "one_way_mode",
      )

    assertTrue(result.isSuccess)
    assertEquals("bg-live", result.getOrNull())
  }

  @Test
  fun `Bitget placeMarketOrder sends null force and price and succeeds when filled`() = runTest {
    val fakeApi =
      FakeBitgetApiService(
        placeOrderHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data = PlaceOrderDataDto(orderId = "bg-mkt-1"),
            )
          )
        },
        orderDetailHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data =
                BitgetOrderDetailDto(
                  orderId = "bg-mkt-1",
                  state = "filled",
                  baseVolume = "0.14",
                ),
            )
          )
        },
      )
    val repo = BitgetRepository(api = fakeApi, moshi = moshi)

    val result =
      repo.placeMarketOrder(
        symbol = "HYPEUSDT",
        direction = TradeDirection.LONG,
        formattedSize = "0.14",
        formattedStopLoss = "60.195",
        posMode = "one_way_mode",
      )

    assertTrue(result.isSuccess)
    assertEquals("bg-mkt-1", result.getOrNull())
    val sent = fakeApi.placedOrders.single()
    assertEquals("market", sent.orderType)
    assertNull(sent.force)
    assertNull(sent.price)
    assertEquals("60.195", sent.presetStopLossPrice)
  }

  @Test
  fun `Bitunix placeLimitOrder detects CANCELED post-only and placeMarketOrder omits price and effect`() =
    runTest {
      val detailResponses =
        ArrayDeque(
          listOf(
            Response.success(
              BitunixApiResponse(
                code = 0,
                msg = "Success",
                data =
                  BitunixOrderDetailDto(
                    orderId = "bx-1",
                    status = "CANCELED",
                    tradeQty = "0",
                  ),
              )
            ),
            Response.success(
              BitunixApiResponse(
                code = 0,
                msg = "Success",
                data =
                  BitunixOrderDetailDto(
                    orderId = "bx-mkt-1",
                    status = "FILLED",
                    tradeQty = "0.14",
                  ),
              )
            ),
          )
        )
      var nextId = 0
      val ids = listOf("bx-1", "bx-mkt-1")
      val fakeApi =
        FakeBitunixApiService(
          placeOrderHandler = {
            Response.success(
              BitunixApiResponse(
                code = 0,
                msg = "Success",
                data = BitunixPlaceOrderDataDto(orderId = ids[nextId++]),
              )
            )
          },
          orderDetailHandler = { detailResponses.removeFirst() },
        )
      val repo = BitunixRepository(api = fakeApi, moshi = moshi)

      val limitRes =
        repo.placeLimitOrder(
          symbol = "HYPEUSDT",
          direction = TradeDirection.LONG,
          formattedPrice = "61.058",
          formattedSize = "0.14",
          formattedStopLoss = "60.195",
          posMode = "ONE_WAY",
        )
      assertTrue(limitRes.isFailure)
      assertEquals(
        "POST_ONLY_CANCELED",
        (limitRes.exceptionOrNull() as ExchangeApiException).apiCode,
      )

      val mktRes =
        repo.placeMarketOrder(
          symbol = "HYPEUSDT",
          direction = TradeDirection.LONG,
          formattedSize = "0.14",
          formattedStopLoss = "60.195",
          posMode = "ONE_WAY",
        )
      assertTrue(mktRes.isSuccess)
      assertEquals("bx-mkt-1", mktRes.getOrNull())
      val mktReq = fakeApi.placedOrders.last()
      assertEquals("MARKET", mktReq.orderType)
      assertNull(mktReq.price)
      assertNull(mktReq.effect)
      assertEquals("60.195", mktReq.slPrice)
    }

  @Test
  fun `Bitget and Bitunix placeLimitOrder with postOnly=false send GTC limit orders`() = runTest {
    val bgApi =
      FakeBitgetApiService(
        placeOrderHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data = PlaceOrderDataDto(orderId = "bg-gtc-1"),
            )
          )
        },
        orderDetailHandler = {
          Response.success(
            BitgetApiResponse(
              code = "00000",
              msg = "success",
              data = BitgetOrderDetailDto(orderId = "bg-gtc-1", state = "live", baseVolume = "0"),
            )
          )
        },
      )
    val bgRepo = BitgetRepository(api = bgApi, moshi = moshi)
    val bgGtc =
      bgRepo.placeLimitOrder(
        symbol = "HYPEUSDT",
        direction = TradeDirection.LONG,
        formattedPrice = "60.000",
        formattedSize = "0.14",
        formattedStopLoss = "59.100",
        posMode = "one_way_mode",
        postOnly = false,
      )
    assertTrue(bgGtc.isSuccess)
    assertEquals("gtc", bgApi.placedOrders.single().force)
    assertEquals("limit", bgApi.placedOrders.single().orderType)

    val bxApi =
      FakeBitunixApiService(
        placeOrderHandler = {
          Response.success(
            BitunixApiResponse(
              code = 0,
              msg = "Success",
              data = BitunixPlaceOrderDataDto(orderId = "bx-gtc-1"),
            )
          )
        },
        orderDetailHandler = {
          Response.success(
            BitunixApiResponse(
              code = 0,
              msg = "Success",
              data = BitunixOrderDetailDto(orderId = "bx-gtc-1", status = "NEW", tradeQty = "0"),
            )
          )
        },
      )
    val bxRepo = BitunixRepository(api = bxApi, moshi = moshi)
    val bxGtc =
      bxRepo.placeLimitOrder(
        symbol = "HYPEUSDT",
        direction = TradeDirection.LONG,
        formattedPrice = "60.000",
        formattedSize = "0.14",
        formattedStopLoss = "59.100",
        posMode = "ONE_WAY",
        postOnly = false,
      )
    assertTrue(bxGtc.isSuccess)
    assertEquals("GTC", bxApi.placedOrders.single().effect)
    assertEquals("LIMIT", bxApi.placedOrders.single().orderType)
  }

  private class FakeBitgetApiService(
    private val placeOrderHandler: (PlaceOrderRequest) -> Response<BitgetApiResponse<PlaceOrderDataDto>>,
    private val orderDetailHandler: (String) -> Response<BitgetApiResponse<BitgetOrderDetailDto>>,
    private val pendingOrders: List<BitgetPendingOrderDto> = emptyList(),
  ) : BitgetApiService {
    val placedOrders = mutableListOf<PlaceOrderRequest>()

    override suspend fun getAccounts(
      productType: String
    ): Response<BitgetApiResponse<List<AccountBalanceDto>>> =
      throw UnsupportedOperationException()

    override suspend fun getContracts(
      productType: String
    ): Response<BitgetApiResponse<List<ContractSpecDto>>> =
      throw UnsupportedOperationException()

    override suspend fun getRiskTiers(
      productType: String,
      symbol: String,
    ): Response<BitgetApiResponse<List<RiskTierDto>>> = throw UnsupportedOperationException()

    override suspend fun getTicker(
      productType: String,
      symbol: String,
    ): Response<BitgetApiResponse<List<TickerDto>>> = throw UnsupportedOperationException()

    override suspend fun getCandles(
      symbol: String,
      productType: String,
      granularity: String,
      limit: Int,
    ): Response<BitgetApiResponse<List<List<String>>>> = throw UnsupportedOperationException()

    override suspend fun getSingleAccount(
      symbol: String,
      productType: String,
      marginCoin: String,
    ): Response<BitgetApiResponse<BitgetSingleAccountDto>> =
      Response.success(
        BitgetApiResponse(
          code = "00000",
          msg = "success",
          data = BitgetSingleAccountDto(marginMode = "isolated", posMode = "one_way_mode"),
        )
      )

    override suspend fun setMarginMode(
      request: SetMarginModeRequest
    ): Response<BitgetApiResponse<SetMarginModeDataDto>> = throw UnsupportedOperationException()

    override suspend fun setLeverage(
      request: SetLeverageRequest
    ): Response<BitgetApiResponse<SetLeverageDataDto>> = throw UnsupportedOperationException()

    override suspend fun placeOrder(
      request: PlaceOrderRequest
    ): Response<BitgetApiResponse<PlaceOrderDataDto>> {
      placedOrders += request
      return placeOrderHandler(request)
    }

    override suspend fun getOrderDetail(
      symbol: String,
      productType: String,
      orderId: String,
    ): Response<BitgetApiResponse<BitgetOrderDetailDto>> = orderDetailHandler(orderId)

    override suspend fun getAllPositions(
      productType: String,
      marginCoin: String,
    ): Response<BitgetApiResponse<List<BitgetPositionDto>>> = throw UnsupportedOperationException()

    override suspend fun getPendingOrders(
      productType: String
    ): Response<BitgetApiResponse<BitgetPendingOrdersDataDto>> =
      Response.success(
        BitgetApiResponse(
          code = "00000",
          msg = "success",
          data = BitgetPendingOrdersDataDto(entrustedList = pendingOrders),
        )
      )

    override suspend fun getPendingPlanOrders(
      productType: String,
      planType: String,
    ): Response<BitgetApiResponse<BitgetPendingPlanOrdersDataDto>> =
      throw UnsupportedOperationException()

    override suspend fun cancelOrder(request: BitgetCancelOrderRequest): Response<ResponseBody> =
      throw UnsupportedOperationException()

    override suspend fun closePositions(
      request: BitgetClosePositionRequest
    ): Response<ResponseBody> = throw UnsupportedOperationException()

    override suspend fun getHistoryPositions(
      productType: String,
      limit: Int,
    ): Response<BitgetApiResponse<BitgetHistoryPositionListDto>> =
      throw UnsupportedOperationException()
  }

  private class FakeBitunixApiService(
    private val placeOrderHandler:
      (BitunixPlaceOrderRequest) -> Response<BitunixApiResponse<BitunixPlaceOrderDataDto>>,
    private val orderDetailHandler: (String) -> Response<BitunixApiResponse<BitunixOrderDetailDto>>,
    private val pendingOrders: List<BitunixPendingOrderDto> = emptyList(),
  ) : BitunixApiService {
    val placedOrders = mutableListOf<BitunixPlaceOrderRequest>()

    override suspend fun getAccount(
      marginCoin: String
    ): Response<BitunixApiResponse<BitunixAccountDto>> =
      Response.success(
        BitunixApiResponse(
          code = 0,
          msg = "Success",
          data = BitunixAccountDto(available = "100", positionMode = "ONE_WAY"),
        )
      )

    override suspend fun getTradingPairs(): Response<BitunixApiResponse<List<BitunixTradingPairDto>>> =
      throw UnsupportedOperationException()

    override suspend fun getPositionTiers(
      symbol: String
    ): Response<BitunixApiResponse<List<BitunixPositionTierDto>>> =
      throw UnsupportedOperationException()

    override suspend fun getTickers(
      symbols: String
    ): Response<BitunixApiResponse<List<BitunixTickerDto>>> = throw UnsupportedOperationException()

    override suspend fun getKlines(
      symbol: String,
      interval: String,
      limit: Int,
    ): Response<BitunixApiResponse<List<BitunixKlineDto>>> = throw UnsupportedOperationException()

    override suspend fun getPendingPositions(
      symbol: String?
    ): Response<BitunixApiResponse<List<BitunixPendingPositionDto>>> =
      throw UnsupportedOperationException()

    override suspend fun changeMarginMode(
      request: BitunixChangeMarginModeRequest
    ): Response<ResponseBody> = throw UnsupportedOperationException()

    override suspend fun changeLeverage(
      request: BitunixChangeLeverageRequest
    ): Response<ResponseBody> = throw UnsupportedOperationException()

    override suspend fun placeOrder(
      request: BitunixPlaceOrderRequest
    ): Response<BitunixApiResponse<BitunixPlaceOrderDataDto>> {
      placedOrders += request
      return placeOrderHandler(request)
    }

    override suspend fun getOrderDetail(
      orderId: String
    ): Response<BitunixApiResponse<BitunixOrderDetailDto>> = orderDetailHandler(orderId)

    override suspend fun getPendingOrders(
      limit: Int
    ): Response<BitunixApiResponse<BitunixPendingOrdersDataDto>> =
      Response.success(
        BitunixApiResponse(
          code = 0,
          msg = "Success",
          data = BitunixPendingOrdersDataDto(orderList = pendingOrders),
        )
      )

    override suspend fun getPendingTpSlOrders(
      limit: Int
    ): Response<BitunixApiResponse<BitunixTpSlOrdersDataDto>> =
      throw UnsupportedOperationException()

    override suspend fun cancelOrders(request: BitunixCancelOrdersRequest): Response<ResponseBody> =
      throw UnsupportedOperationException()

    override suspend fun flashClosePosition(
      request: BitunixFlashCloseRequest
    ): Response<ResponseBody> = throw UnsupportedOperationException()

    override suspend fun getHistoryPositions(
      limit: Int
    ): Response<BitunixApiResponse<BitunixHistoryPositionListDto>> =
      throw UnsupportedOperationException()
  }
}
