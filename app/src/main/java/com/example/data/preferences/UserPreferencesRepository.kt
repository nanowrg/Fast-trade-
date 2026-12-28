package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.math.EquityHistoryTracker
import com.example.domain.model.AppIconStyle
import com.example.domain.model.EquityPoint
import com.example.domain.model.ExchangeId
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.quickTradeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "bitget_quicktrade_prefs")

data class StoredCredentials(
  val apiKey: String = "",
  val secretKey: String = "",
  val passphrase: String = "",
)

data class StoredBitunixCredentials(
  val apiKey: String = "",
  val secretKey: String = "",
)

data class BootstrapPreferences(
  val selectedExchange: ExchangeId,
  val selectedThemeId: String,
  val selectedIconStyleId: String,
  val tradeAlertsEnabled: Boolean,
  val backgroundEquitySyncEnabled: Boolean,
  val riskPresets: List<String>,
  val safetyBufferOffsetPct: Double,
  val favoritePairs: Set<String>,
  val selectedPair: String,
  val equityHistory: List<EquityPoint>,
  val bitgetCredentials: StoredCredentials,
  val bitunixCredentials: StoredBitunixCredentials,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELECTED_EXCHANGE = stringPreferencesKey("selected_exchange")
    val SELECTED_THEME = stringPreferencesKey("selected_theme")
    val SELECTED_ICON_STYLE = stringPreferencesKey("selected_icon_style")
    val BITGET_FAVORITE_PAIRS = stringSetPreferencesKey("bitget_favorite_pairs")
    val BITUNIX_FAVORITE_PAIRS = stringSetPreferencesKey("bitunix_favorite_pairs")
    val BITGET_SELECTED_PAIR = stringPreferencesKey("bitget_selected_pair")
    val BITUNIX_SELECTED_PAIR = stringPreferencesKey("bitunix_selected_pair")
    val TRADE_ALERTS_ENABLED = booleanPreferencesKey("trade_alerts_enabled")
    val BACKGROUND_EQUITY_SYNC_ENABLED = booleanPreferencesKey("background_equity_sync_enabled")
    val RISK_PRESETS = stringPreferencesKey("risk_presets")
    val SAFETY_BUFFER_OFFSET_PCT = doublePreferencesKey("safety_buffer_offset_pct")
    val OBSIDIAN_UI_DEFAULT_APPLIED = booleanPreferencesKey("obsidian_ui_default_applied")
    val BITGET_API_KEY = stringPreferencesKey("bitget_api_key")
    val BITGET_SECRET_KEY = stringPreferencesKey("bitget_secret_key")
    val BITGET_PASSPHRASE = stringPreferencesKey("bitget_passphrase")
    val BITUNIX_API_KEY = stringPreferencesKey("bitunix_api_key")
    val BITUNIX_SECRET_KEY = stringPreferencesKey("bitunix_secret_key")
    val BITGET_EQUITY_HISTORY = stringPreferencesKey("bitget_equity_history")
    val BITUNIX_EQUITY_HISTORY = stringPreferencesKey("bitunix_equity_history")
    val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
  }

  val selectedExchange: Flow<ExchangeId> =
    context.quickTradeDataStore.data.map { prefs ->
      ExchangeId.fromId(prefs[Keys.SELECTED_EXCHANGE])
    }

  val selectedThemeId: Flow<String> =
    context.quickTradeDataStore.data.map { prefs -> prefs[Keys.SELECTED_THEME] ?: DEFAULT_THEME_ID }

  val selectedIconStyle: Flow<AppIconStyle> =
    context.quickTradeDataStore.data.map { prefs ->
      AppIconStyle.fromId(prefs[Keys.SELECTED_ICON_STYLE])
    }

  val tradeAlertsEnabled: Flow<Boolean> =
    context.quickTradeDataStore.data.map { prefs -> prefs[Keys.TRADE_ALERTS_ENABLED] ?: true }

  val backgroundEquitySyncEnabled: Flow<Boolean> =
    context.quickTradeDataStore.data.map { prefs ->
      prefs[Keys.BACKGROUND_EQUITY_SYNC_ENABLED] ?: true
    }

  val riskPresets: Flow<List<String>> =
    context.quickTradeDataStore.data.map { prefs -> parseRiskPresets(prefs[Keys.RISK_PRESETS]) }

  val safetyBufferOffsetPct: Flow<Double> =
    context.quickTradeDataStore.data.map { prefs ->
      sanitizeSafetyBufferOffsetPct(prefs[Keys.SAFETY_BUFFER_OFFSET_PCT] ?: 0.0)
    }

  val lastUpdateCheckMs: Flow<Long> =
    context.quickTradeDataStore.data.map { prefs -> prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L }

  val credentials: Flow<StoredCredentials> =
    context.quickTradeDataStore.data.map { prefs -> extractBitgetCreds(prefs) }

  val bitunixCredentials: Flow<StoredBitunixCredentials> =
    context.quickTradeDataStore.data.map { prefs -> extractBitunixCreds(prefs) }

  fun favoritePairsFor(exchange: ExchangeId): Flow<Set<String>> =
    context.quickTradeDataStore.data.map { prefs -> extractFavoritesFor(prefs, exchange) }

  fun equityHistoryFor(exchange: ExchangeId): Flow<List<EquityPoint>> =
    context.quickTradeDataStore.data.map { prefs -> parseEquityHistory(prefs[equityKeyFor(exchange)]) }

  /**
   * Reads all bootstrap state in a single DataStore transaction on cold start.
   */
  suspend fun loadBootstrapPreferences(): BootstrapPreferences {
    var prefs = context.quickTradeDataStore.data.first()
    if (prefs[Keys.OBSIDIAN_UI_DEFAULT_APPLIED] != true) {
      context.quickTradeDataStore.edit { editable ->
        editable[Keys.SELECTED_THEME] = DEFAULT_THEME_ID
        editable[Keys.OBSIDIAN_UI_DEFAULT_APPLIED] = true
      }
      prefs = context.quickTradeDataStore.data.first()
    }
    val exchange = ExchangeId.fromId(prefs[Keys.SELECTED_EXCHANGE])
    return BootstrapPreferences(
      selectedExchange = exchange,
      selectedThemeId = prefs[Keys.SELECTED_THEME] ?: DEFAULT_THEME_ID,
      selectedIconStyleId = prefs[Keys.SELECTED_ICON_STYLE] ?: AppIconStyle.DEFAULT.id,
      tradeAlertsEnabled = prefs[Keys.TRADE_ALERTS_ENABLED] ?: true,
      backgroundEquitySyncEnabled = prefs[Keys.BACKGROUND_EQUITY_SYNC_ENABLED] ?: true,
      riskPresets = parseRiskPresets(prefs[Keys.RISK_PRESETS]),
      safetyBufferOffsetPct = sanitizeSafetyBufferOffsetPct(prefs[Keys.SAFETY_BUFFER_OFFSET_PCT] ?: 0.0),
      favoritePairs = extractFavoritesFor(prefs, exchange),
      selectedPair = extractSelectedPairFor(prefs, exchange),
      equityHistory = parseEquityHistory(prefs[equityKeyFor(exchange)]),
      bitgetCredentials = extractBitgetCreds(prefs),
      bitunixCredentials = extractBitunixCreds(prefs),
    )
  }

  suspend fun getSelectedPairFor(exchange: ExchangeId): String {
    val prefs = context.quickTradeDataStore.data.first()
    return extractSelectedPairFor(prefs, exchange)
  }

  suspend fun getEquityHistoryFor(exchange: ExchangeId): List<EquityPoint> {
    val prefs = context.quickTradeDataStore.data.first()
    return parseEquityHistory(prefs[equityKeyFor(exchange)])
  }

  /**
   * Atomically appends an equity point inside DataStore.edit and applies 7-day multi-resolution
   * compaction so foreground polling and WorkManager background sync never overwrite each other.
   */
  suspend fun appendEquityPointFor(exchange: ExchangeId, point: EquityPoint): List<EquityPoint> {
    var compacted: List<EquityPoint> = emptyList()
    val key = equityKeyFor(exchange)
    context.quickTradeDataStore.edit { prefs ->
      val current = parseEquityHistory(prefs[key])
      val updated = EquityHistoryTracker.compactSnapshots(current + point, nowMillis = point.timestampMillis)
      compacted = updated
      prefs[key] = serializeEquityHistory(updated)
    }
    return compacted
  }

  suspend fun clearEquityHistoryFor(exchange: ExchangeId) {
    context.quickTradeDataStore.edit { prefs -> prefs.remove(equityKeyFor(exchange)) }
  }

  suspend fun setSelectedExchange(exchange: ExchangeId) {
    context.quickTradeDataStore.edit { prefs -> prefs[Keys.SELECTED_EXCHANGE] = exchange.id }
  }

  suspend fun setThemeId(themeId: String) {
    context.quickTradeDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId }
  }

  suspend fun setIconStyle(style: AppIconStyle) {
    context.quickTradeDataStore.edit { prefs -> prefs[Keys.SELECTED_ICON_STYLE] = style.id }
  }

  suspend fun setTradeAlertsEnabled(enabled: Boolean) {
    context.quickTradeDataStore.edit { prefs -> prefs[Keys.TRADE_ALERTS_ENABLED] = enabled }
  }

  suspend fun setBackgroundEquitySyncEnabled(enabled: Boolean) {
    context.quickTradeDataStore.edit { prefs -> prefs[Keys.BACKGROUND_EQUITY_SYNC_ENABLED] = enabled }
  }

  suspend fun setRiskPresets(presets: List<String>) {
    val normalized = normalizeRiskPresets(presets)
    context.quickTradeDataStore.edit { prefs ->
      prefs[Keys.RISK_PRESETS] = normalized.joinToString(",")
    }
  }

  suspend fun setSafetyBufferOffsetPct(offsetPct: Double) {
    val safeValue = sanitizeSafetyBufferOffsetPct(offsetPct)
    context.quickTradeDataStore.edit { prefs ->
      prefs[Keys.SAFETY_BUFFER_OFFSET_PCT] = safeValue
    }
  }

  suspend fun setLastUpdateCheckMs(timestampMs: Long) {
    context.quickTradeDataStore.edit { prefs ->
      prefs[Keys.LAST_UPDATE_CHECK_MS] = timestampMs.coerceAtLeast(0L)
    }
  }

  suspend fun toggleFavoritePairFor(exchange: ExchangeId, symbol: String) {
    context.quickTradeDataStore.edit { prefs ->
      val key =
        when (exchange) {
          ExchangeId.BITGET -> Keys.BITGET_FAVORITE_PAIRS
          ExchangeId.BITUNIX -> Keys.BITUNIX_FAVORITE_PAIRS
        }
      val defaults =
        when (exchange) {
          ExchangeId.BITGET -> DEFAULT_BITGET_FAVORITES
          ExchangeId.BITUNIX -> DEFAULT_BITUNIX_FAVORITES
        }
      val current = prefs[key] ?: defaults
      prefs[key] = if (symbol in current) current - symbol else current + symbol
    }
  }

  suspend fun setSelectedPairFor(exchange: ExchangeId, symbol: String) {
    context.quickTradeDataStore.edit { prefs ->
      val key =
        when (exchange) {
          ExchangeId.BITGET -> Keys.BITGET_SELECTED_PAIR
          ExchangeId.BITUNIX -> Keys.BITUNIX_SELECTED_PAIR
        }
      prefs[key] = symbol
    }
  }

  suspend fun saveCredentials(apiKey: String, secretKey: String, passphrase: String) {
    context.quickTradeDataStore.edit { prefs ->
      prefs[Keys.BITGET_API_KEY] = apiKey.trim()
      prefs[Keys.BITGET_SECRET_KEY] = secretKey.trim()
      prefs[Keys.BITGET_PASSPHRASE] = passphrase.trim()
    }
  }

  suspend fun clearCredentials() {
    context.quickTradeDataStore.edit { prefs ->
      prefs.remove(Keys.BITGET_API_KEY)
      prefs.remove(Keys.BITGET_SECRET_KEY)
      prefs.remove(Keys.BITGET_PASSPHRASE)
    }
  }

  suspend fun saveBitunixCredentials(apiKey: String, secretKey: String) {
    context.quickTradeDataStore.edit { prefs ->
      prefs[Keys.BITUNIX_API_KEY] = apiKey.trim()
      prefs[Keys.BITUNIX_SECRET_KEY] = secretKey.trim()
    }
  }

  suspend fun clearBitunixCredentials() {
    context.quickTradeDataStore.edit { prefs ->
      prefs.remove(Keys.BITUNIX_API_KEY)
      prefs.remove(Keys.BITUNIX_SECRET_KEY)
    }
  }

  private fun equityKeyFor(exchange: ExchangeId): Preferences.Key<String> =
    when (exchange) {
      ExchangeId.BITGET -> Keys.BITGET_EQUITY_HISTORY
      ExchangeId.BITUNIX -> Keys.BITUNIX_EQUITY_HISTORY
    }

  private fun extractBitgetCreds(prefs: Preferences): StoredCredentials =
    StoredCredentials(
      apiKey = prefs[Keys.BITGET_API_KEY] ?: "",
      secretKey = prefs[Keys.BITGET_SECRET_KEY] ?: "",
      passphrase = prefs[Keys.BITGET_PASSPHRASE] ?: "",
    )

  private fun extractBitunixCreds(prefs: Preferences): StoredBitunixCredentials =
    StoredBitunixCredentials(
      apiKey = prefs[Keys.BITUNIX_API_KEY] ?: "",
      secretKey = prefs[Keys.BITUNIX_SECRET_KEY] ?: "",
    )

  private fun extractFavoritesFor(prefs: Preferences, exchange: ExchangeId): Set<String> =
    when (exchange) {
      ExchangeId.BITGET -> prefs[Keys.BITGET_FAVORITE_PAIRS] ?: DEFAULT_BITGET_FAVORITES
      ExchangeId.BITUNIX -> prefs[Keys.BITUNIX_FAVORITE_PAIRS] ?: DEFAULT_BITUNIX_FAVORITES
    }

  private fun extractSelectedPairFor(prefs: Preferences, exchange: ExchangeId): String =
    when (exchange) {
      ExchangeId.BITGET -> prefs[Keys.BITGET_SELECTED_PAIR] ?: "BTCUSDT"
      ExchangeId.BITUNIX -> prefs[Keys.BITUNIX_SELECTED_PAIR] ?: "BTCUSDT"
    }

  private fun parseEquityHistory(raw: String?): List<EquityPoint> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(';').mapNotNull { token ->
      val parts = token.split(':')
      if (parts.size < 2) return@mapNotNull null
      val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
      val bal = parts[1].toDoubleOrNull() ?: return@mapNotNull null
      EquityPoint(timestampMillis = ts, balanceUsdt = bal)
    }
  }

  private fun serializeEquityHistory(points: List<EquityPoint>): String =
    points.joinToString(";") {
      "${it.timestampMillis}:${String.format(Locale.US, "%.4f", it.balanceUsdt)}"
    }

  private fun parseRiskPresets(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return DEFAULT_RISK_PRESETS
    val parsed =
      raw.split(',').mapNotNull { token ->
        val clean = token.trim().replace(',', '.')
        val num = clean.toDoubleOrNull()
        if (num != null && num > 0.0 && num <= 100.0) clean else null
      }
    return if (parsed.size == 3) parsed else DEFAULT_RISK_PRESETS
  }

  private fun normalizeRiskPresets(presets: List<String>): List<String> {
    val clean =
      presets.take(3).mapIndexed { idx, raw ->
        val token = raw.trim().replace(',', '.')
        val num = token.toDoubleOrNull()
        if (num != null && num > 0.0 && num <= 100.0) token else DEFAULT_RISK_PRESETS[idx]
      }
    return if (clean.size == 3) clean else DEFAULT_RISK_PRESETS
  }

  private fun sanitizeSafetyBufferOffsetPct(value: Double): Double =
    if (value.isFinite()) value else 0.0

  companion object {
    const val DEFAULT_THEME_ID = "obsidian_pulse"
    val DEFAULT_RISK_PRESETS = listOf("0.5", "1", "2")
    val DEFAULT_BITGET_FAVORITES = setOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "XRPUSDT")
    val DEFAULT_BITUNIX_FAVORITES = setOf("BTCUSDT", "BNBUSDT", "DOGEUSDT", "SUIUSDT")
  }
}
