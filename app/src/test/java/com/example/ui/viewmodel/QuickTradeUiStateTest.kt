package com.example.ui.viewmodel

import com.example.domain.model.AppIconStyle
import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickTradeUiStateTest {

  private fun samplePosition(
    pnl: Double,
    tp: Double? = null,
  ) =
    OpenPosition(
      id = "BTCUSDT_long",
      symbol = "BTCUSDT",
      direction = TradeDirection.LONG,
      size = 0.01,
      entryPrice = 90_000.0,
      markPrice = 90_500.0,
      unrealizedPnl = pnl,
      marginUsed = 50.0,
      leverage = 18,
      liquidationPrice = 85_500.0,
      breakEvenPrice = 90_090.0,
      isBreakEvenExchangeNative = true,
      stopLossPrice = 89_000.0,
      takeProfitPrice = tp,
      pricePlace = 1,
      volumePlace = 3,
    )

  @Test
  fun `displayedBalanceUsdt reflects real-time open position unrealized PnL`() {
    val base = 500.0
    val winningState =
      QuickTradeUiState(
        availableBalanceUsdt = base,
        openPositions = listOf(samplePosition(pnl = 18.45)),
      )
    assertEquals(518.45, winningState.displayedBalanceUsdt ?: 0.0, 1e-6)

    val losingState =
      QuickTradeUiState(
        availableBalanceUsdt = base,
        openPositions = listOf(samplePosition(pnl = -7.25)),
      )
    assertEquals(492.75, losingState.displayedBalanceUsdt ?: 0.0, 1e-6)
  }

  @Test
  fun `displayedBalanceUsdt falls back to accountUnrealizedPnl when non-zero`() {
    val state =
      QuickTradeUiState(
        availableBalanceUsdt = 250.0,
        accountUnrealizedPnl = -4.10,
        openPositions = emptyList(),
      )
    assertEquals(245.90, state.displayedBalanceUsdt ?: 0.0, 1e-6)
  }

  @Test
  fun `takeProfitPrice is optional on OpenPosition`() {
    val withoutTp = samplePosition(pnl = 2.0, tp = null)
    val withTp = samplePosition(pnl = 2.0, tp = 94_000.0)
    assertNull(withoutTp.takeProfitPrice)
    assertEquals(94_000.0, withTp.takeProfitPrice ?: 0.0, 1e-6)
  }

  @Test
  fun `latestOpenPosition selects position with highest openedAtMillis`() {
    val older = samplePosition(pnl = 5.0).copy(id = "ETHUSDT_long", symbol = "ETHUSDT", openedAtMillis = 1_000L)
    val newest = samplePosition(pnl = -2.0).copy(id = "SOLUSDT_short", symbol = "SOLUSDT", openedAtMillis = 5_000L)
    val middle = samplePosition(pnl = 1.0).copy(id = "BTCUSDT_long", symbol = "BTCUSDT", openedAtMillis = 3_000L)

    val state = QuickTradeUiState(openPositions = listOf(older, newest, middle))
    assertEquals("SOLUSDT_short", state.latestOpenPosition?.id)
    assertNull(QuickTradeUiState(openPositions = emptyList()).latestOpenPosition)
  }

  @Test
  fun `appIconStyle exposes four distinct launcher aliases and safe fallback`() {
    assertEquals(4, AppIconStyle.entries.size)
    assertEquals(4, AppIconStyle.entries.map { it.id }.distinct().size)
    assertEquals(4, AppIconStyle.entries.map { it.aliasClassName }.distinct().size)
    assertEquals(AppIconStyle.OBSIDIAN, AppIconStyle.fromId("unknown_style"))
    assertEquals(AppIconStyle.AMOLED_NEON, AppIconStyle.fromId("amoled"))
  }
}
