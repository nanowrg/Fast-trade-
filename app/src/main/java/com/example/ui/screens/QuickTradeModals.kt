package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.math.QuickTradeCalculator
import com.example.domain.model.ContractSpec
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrderCalculationResult
import com.example.domain.model.TradeDirection
import com.example.ui.components.SafetyDistanceBar
import com.example.ui.components.pressScale
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTradingColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun OrderConfirmationModal(
  symbol: String,
  contract: ContractSpec?,
  livePrice: Double?,
  liveBestBid: Double? = null,
  liveBestAsk: Double? = null,
  executionWarning: String? = null,
  result: OrderCalculationResult,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val pricePlace = contract?.pricePlace ?: 2
  val priceEndStep = contract?.priceEndStep ?: 1
  val liqFormatted =
    QuickTradeCalculator.formatPrice(result.liquidationPrice, pricePlace, priceEndStep)
  val isLong = result.direction == TradeDirection.LONG
  val dirColor = if (isLong) tradingColors.longAccent else tradingColors.shortAccent
  val entryD = result.formattedEntryPrice.toDoubleOrNull()
  val liveCrossWarning =
    entryD?.let {
      QuickTradeCalculator.validatePassiveLimitPrice(
        direction = result.direction,
        entryPrice = it,
        livePrice = livePrice,
        bestBid = liveBestBid,
        bestAsk = liveBestAsk,
        pricePlace = pricePlace,
        priceEndStep = priceEndStep,
      )
    } ?: executionWarning
  val willCrossToMarket = liveCrossWarning != null

  val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(32.dp),
    containerColor = tradingColors.cardElevated.copy(alpha = 0.94f),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color =
              (if (willCrossToMarket) tradingColors.consoleWarn else tradingColors.executeRed)
                .copy(alpha = 0.16f),
            shape = CircleShape,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = if (willCrossToMarket) tradingColors.consoleWarn else tradingColors.executeRed,
              modifier = Modifier.padding(8.dp).size(22.dp),
            )
          }
          Column {
            Text(
              text = stringResource(R.string.modal_confirm_title),
              style = MaterialTheme.typography.titleLarge,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = symbol,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Surface(
                color =
                  (if (willCrossToMarket) tradingColors.consoleWarn else dirColor).copy(
                    alpha = 0.18f
                  ),
                shape = CircleShape,
              ) {
                Text(
                  text =
                    if (willCrossToMarket) "${result.direction.label} · LIMIT → MARKET"
                    else "${result.direction.label} · LIMIT POST-ONLY",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (willCrossToMarket) tradingColors.consoleWarn else dirColor,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (willCrossToMarket) {
          Surface(
            color = tradingColors.consoleWarn.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("modal_market_warning_banner"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = "Se abrirá a mercado",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tradingColors.consoleWarn,
              )
              Text(
                text =
                  "Se intentará LIMIT Post-Only primero; si el mercado sigue en zona favorable para tu SL se abrirá a MARKET como 2ª opción, y si no quedará en LIMIT GTC.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
        val modalGlass = com.example.ui.theme.LocalLiquidGlassPalette.current
        Surface(
          color = modalGlass.tertiaryFill.copy(alpha = if (modalGlass.isLight) 0.58f else 0.40f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
          ) {
            ConfirmMetricRow(
              label = stringResource(R.string.modal_size_label),
              value = "${result.formattedSize} ${contract?.baseCoin ?: ""}".trim(),
            )
            HorizontalDivider(thickness = 0.5.dp, color = modalGlass.separator.copy(alpha = 0.45f))
            ConfirmMetricRow(
              label = stringResource(R.string.modal_leverage_label),
              value = "${result.leverage}x (Isolated)",
              valueColor = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider(thickness = 0.5.dp, color = modalGlass.separator.copy(alpha = 0.45f))
            ConfirmMetricRow(
              label = stringResource(R.string.modal_margin_label),
              value = "${QuickTradeCalculator.formatUsdt(result.marginUsed)} USDT",
            )
            HorizontalDivider(thickness = 0.5.dp, color = modalGlass.separator.copy(alpha = 0.45f))
            ConfirmMetricRow(
              label = stringResource(R.string.modal_max_loss_label),
              value =
                "${QuickTradeCalculator.formatUsdt(result.maxLossAtSl)} USDT (${String.format(Locale.US, "%.2f", result.riskPct)}%)",
              valueColor = tradingColors.shortAccent,
            )
            HorizontalDivider(thickness = 0.7.dp, color = modalGlass.separator.copy(alpha = 0.65f))
            ConfirmMetricRow(
              label = stringResource(R.string.modal_liquidation_label),
              value = liqFormatted,
              valueColor = tradingColors.consoleWarn,
            )
            ConfirmMetricRow(
              label = "Entry / Stop Loss",
              value = "${result.formattedEntryPrice} / ${result.formattedStopLossPrice}",
            )
            if (livePrice != null && livePrice > 0.0) {
              val liveFmt = QuickTradeCalculator.formatPrice(livePrice, pricePlace, priceEndStep)
              val distSuffix =
                entryD?.let { e ->
                  val pct = ((e - livePrice) / livePrice) * 100.0
                  val sign = if (pct >= 0.0) "+" else ""
                  " ($sign${String.format(Locale.US, "%.2f", pct)}%)"
                }.orEmpty()
              ConfirmMetricRow(
                label = "Mercado en vivo",
                value = "$liveFmt$distSuffix",
                valueColor =
                  if (willCrossToMarket) tradingColors.consoleWarn
                  else MaterialTheme.colorScheme.primary,
              )
            }
            val slD = result.formattedStopLossPrice.toDoubleOrNull()
            if (entryD != null && slD != null) {
              SafetyDistanceBar(
                direction = result.direction,
                entryPrice = entryD,
                stopLossPrice = slD,
                liquidationPrice = result.liquidationPrice,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
      val confirmInteraction = remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
      }
      Button(
        onClick = {
          haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
          onConfirm()
        },
        interactionSource = confirmInteraction,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tradingColors.executeRed,
            contentColor = tradingColors.onExecuteRed,
          ),
        modifier =
          Modifier.heightIn(min = 48.dp)
            .pressScale(confirmInteraction)
            .testTag("confirm_submit_button"),
      ) {
        Text(
          text = stringResource(R.string.action_confirm),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_cancel_button"),
      ) {
        Text(
          text = stringResource(R.string.action_cancel),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}

@Composable
fun ClosePositionConfirmDialog(
  position: OpenPosition,
  onDismiss: () -> Unit,
  onConfirmClose: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val isLong = position.direction == TradeDirection.LONG
  val dirColor = if (isLong) tradingColors.longAccent else tradingColors.shortAccent
  val isPnlPos = position.unrealizedPnl >= 0.0
  val pnlColor = if (isPnlPos) tradingColors.longAccent else tradingColors.shortAccent
  val pnlSign = if (isPnlPos) "+" else "-"
  val entryFmt = QuickTradeCalculator.formatPrice(position.entryPrice, position.pricePlace)

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(30.dp),
    containerColor = tradingColors.cardElevated,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Cerrar operación",
          style = MaterialTheme.typography.titleLarge,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = position.symbol,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(color = dirColor.copy(alpha = 0.16f), shape = CircleShape) {
            Text(
              text = "${position.direction.label} ${position.leverage}x",
              style = MaterialTheme.typography.labelSmall,
              color = dirColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
    },
    text = {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ConfirmMetricRow(label = "Entry", value = entryFmt)
          ConfirmMetricRow(
            label = "PnL estimado",
            value = "$pnlSign$${QuickTradeCalculator.formatUsdt(abs(position.unrealizedPnl))} USDT",
            valueColor = pnlColor,
          )
          Text(
            text = "Se enviará orden de cierre a mercado para toda la posición.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      val closeHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
      Button(
        onClick = {
          closeHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
          onConfirmClose()
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = tradingColors.shortAccent,
            contentColor = MaterialTheme.colorScheme.surface,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_close_position_button"),
      ) {
        Text(
          text = "Cerrar ahora",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(
          text = stringResource(R.string.action_cancel),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}

@Composable
private fun ConfirmMetricRow(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = valueColor,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairSelectorBottomSheet(
  contracts: List<ContractSpec>,
  selectedPair: String,
  favoritePairs: Set<String>,
  onSelectPair: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  var favoritesOnly by remember { mutableStateOf(false) }

  val filtered =
    remember(contracts, query, favoritesOnly, favoritePairs) {
      val baseList =
        if (contracts.isNotEmpty()) contracts
        else
          favoritePairs.sorted().map { sym ->
            ContractSpec(
              symbol = sym,
              baseCoin = sym.removeSuffix("USDT"),
              quoteCoin = "USDT",
              minTradeNum = 0.0,
              minTradeUSDT = 5.0,
              sizeMultiplier = 0.001,
              sizeMultiplierStr = "0.001",
              pricePlace = 2,
              volumePlace = 3,
              takerFeeRate = 0.0006,
              maxLever = 125,
              symbolStatus = "normal",
            )
          }

      baseList
        .filter { spec ->
          val matchesQuery =
            query.isBlank() ||
              spec.symbol.contains(query.trim(), ignoreCase = true) ||
              spec.baseCoin.contains(query.trim(), ignoreCase = true)
          val matchesFav = !favoritesOnly || spec.symbol in favoritePairs
          matchesQuery && matchesFav
        }
        .sortedWith(
          compareByDescending<ContractSpec> { it.symbol in favoritePairs }.thenBy { it.symbol }
        )
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tradingColors.cardElevated.copy(alpha = 0.94f),
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Pares USDT-FUTURES",
          style = MaterialTheme.typography.titleLarge,
        )
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = "Cerrar")
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(stringResource(R.string.search_pair_placeholder)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
            }
          }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().testTag("pair_search_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = !favoritesOnly,
          onClick = { favoritesOnly = false },
          label = { Text("Todos (${contracts.size.coerceAtLeast(favoritePairs.size)})") },
          shape = CircleShape,
        )
        FilterChip(
          selected = favoritesOnly,
          onClick = { favoritesOnly = true },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = tradingColors.goldFavorite,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text("Favoritos (${favoritePairs.size})") },
          shape = CircleShape,
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(filtered, key = { it.symbol }) { spec ->
          val isFav = spec.symbol in favoritePairs
          val isSelected = spec.symbol == selectedPair
          Surface(
            color =
              if (isSelected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onSelectPair(spec.symbol) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                IconButton(
                  onClick = { onToggleFavorite(spec.symbol) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isFav) "Quitar favorito" else "Agregar favorito",
                    tint =
                      if (isFav) tradingColors.goldFavorite
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column {
                  Text(
                    text = spec.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Max ${spec.maxLever}x · Min ${spec.minTradeNum}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Seleccionado",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}
