package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.assets.SpriteBank
import com.example.game.logic.GameManager
import com.example.game.model.BuildCategory
import com.example.game.model.DecorCatalog
import com.example.game.model.GameUiState
import com.example.game.model.PlotBrush
import com.example.ui.theme.BerryRed
import com.example.ui.theme.BerryRedDark
import com.example.ui.theme.CoinGold
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MeadowGreenLight
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentDeep
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodLight

@Composable
fun OrdersPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Header banner with order board sprite
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ParchmentDeep)
                .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpriteImage(sprites, "ui/order_board", "Orders Board", Modifier.size(36.dp))
                Column {
                    Text(
                        text = "${state.time.season.label} Delivery Board • Day ${state.time.day}",
                        style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Orders pay 1.6×–1.9× bonus coins + XP! Refreshes every morning.",
                        style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFEAB0))
                    .border(1.5.dp, CoinGold, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Done: ${state.ordersCompletedTotal}",
                    style = MaterialTheme.typography.labelMedium.copy(color = WoodDark, fontWeight = FontWeight.Bold),
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(state.orders, key = { it.id }) { order ->
                val owned = state.cropStorage[order.cropType] ?: 0
                val ready = !order.claimed && owned >= order.requiredCount
                val frac = (owned.toFloat() / order.requiredCount.coerceAtLeast(1)).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                order.claimed -> Color(0xFFE7F5DF)
                                ready -> Color(0xFFFFF4CC)
                                else -> ParchmentCard
                            }
                        )
                        .border(
                            2.dp,
                            when {
                                order.claimed -> MeadowGreen
                                ready -> CoinGold
                                else -> WoodLight
                            },
                            RoundedCornerShape(14.dp),
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ParchmentDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        SpriteImage(sprites, "crops/${order.cropType.id}", order.cropType.displayName, Modifier.size(40.dp))
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Deliver ${order.requiredCount}× ${order.cropType.displayName}",
                            style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk, fontWeight = FontWeight.Bold),
                        )
                        LinearProgressIndicator(
                            progress = { if (order.claimed) 1f else frac },
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (order.claimed || ready) MeadowGreen else CoinGold,
                            trackColor = WoodLight.copy(alpha = 0.35f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (order.claimed) "Completed!" else "In Storage: $owned / ${order.requiredCount}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (order.claimed || ready) MeadowGreenDark else ParchmentMuted,
                                ),
                            )
                            Text(
                                text = "Reward: ${order.rewardCoins}g • +${order.rewardXp} XP",
                                style = MaterialTheme.typography.labelSmall.copy(color = WoodDark, fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    if (order.claimed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Order completed",
                            tint = MeadowGreenDark,
                            modifier = Modifier.size(34.dp),
                        )
                    } else {
                        WoodButton(
                            onClick = { gameManager.claimOrder(order.id) },
                            enabled = ready,
                            topColor = if (ready) Color(0xFFF6C244) else MeadowGreenLight,
                            bottomColor = if (ready) Color(0xFFB57C14) else MeadowGreenDark,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            testTag = "claim_order_${order.id}",
                        ) {
                            Text(
                                text = if (ready) "Claim ${order.rewardCoins}g" else "Need ${order.requiredCount - owned}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (ready) WoodDark else Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DecorPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    var selectedCategory by remember { mutableStateOf(BuildCategory.PLOT) }
    val customPlotCount = remember(state.plots) { state.plots.count { it.isCustom } }
    val itemsForCategory = remember(selectedCategory) {
        DecorCatalog.entries.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Category Tabs + Remove Mode + Clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BuildCategory.entries.forEach { cat ->
                WoodButton(
                    onClick = { selectedCategory = cat },
                    active = selectedCategory == cat,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    testTag = "build_tab_${cat.name.lowercase()}",
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            WoodButton(
                onClick = { gameManager.toggleRemoveMode() },
                active = state.removeModeEnabled,
                topColor = Color(0xFFD64545),
                bottomColor = Color(0xFF8F2222),
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                testTag = "toggle_remove_mode",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Remove (50%)", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                }
            }
        }

        // Info strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ParchmentDeep)
                .border(1.5.dp, WoodLight, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = when (selectedCategory) {
                    BuildCategory.PLOT -> "Custom plots: $customPlotCount • Tap open grass to build fields anywhere!"
                    BuildCategory.BUILDING -> "Built items: ${state.placedDecor.size} • Tap placed barns/stalls to open them!"
                    BuildCategory.DECOR -> "Built items: ${state.placedDecor.size} • Place fences, trees, trellis & lamps anywhere!"
                },
                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selectedCategory == BuildCategory.PLOT && customPlotCount > 0) {
                WoodButton(
                    onClick = { gameManager.clearAllCustomPlots() },
                    topColor = BerryRed,
                    bottomColor = BerryRedDark,
                    cornerRadius = 8.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    testTag = "clear_custom_plots",
                ) {
                    Text("Clear Plots", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                }
            } else if (selectedCategory != BuildCategory.PLOT && state.placedDecor.isNotEmpty()) {
                WoodButton(
                    onClick = { gameManager.clearAllDecor() },
                    topColor = BerryRed,
                    bottomColor = BerryRedDark,
                    cornerRadius = 8.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    testTag = "clear_decor_button",
                ) {
                    Text("Clear All", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                }
            }
        }

        // Content Grid
        if (selectedCategory == BuildCategory.PLOT) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 210.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(PlotBrush.entries, key = { it.id }) { brush ->
                    val affordable = state.money >= brush.cost
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ParchmentCard)
                            .border(1.5.dp, WoodLight, RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ParchmentDeep),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpriteImage(sprites, "soil/soil_dry", brush.title, Modifier.size(40.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(brush.title, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk), maxLines = 1)
                            Text(brush.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted), maxLines = 2)
                        }
                        WoodButton(
                            onClick = { gameManager.startPlacingPlots(brush) },
                            enabled = affordable,
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            testTag = "place_${brush.id}",
                        ) {
                            Text("Build ${brush.cost}g", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 195.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(itemsForCategory, key = { it.id }) { decor ->
                    val affordable = state.money >= decor.cost
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ParchmentCard)
                            .border(1.5.dp, WoodLight, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ParchmentDeep),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpriteImage(sprites, decor.spriteKey, decor.title, Modifier.size(40.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                decor.title,
                                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                when {
                                    decor.interactivePanel != com.example.game.model.ActivePanel.NONE -> "Interactive • ${decor.cost}g"
                                    decor.isLightSource -> "Glows at night"
                                    else -> "${decor.cost}g"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                                maxLines = 1,
                            )
                        }
                        WoodButton(
                            onClick = { gameManager.startPlacingDecor(decor) },
                            enabled = affordable,
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                            testTag = "place_${decor.id}",
                        ) {
                            Text("Place", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
