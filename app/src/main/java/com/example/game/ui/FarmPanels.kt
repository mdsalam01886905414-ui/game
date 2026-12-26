package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.game.assets.SpriteBank
import com.example.game.logic.GameManager
import com.example.game.logic.WorkerAI
import com.example.game.model.ActivePanel
import com.example.game.model.AnimalFeed
import com.example.game.model.AnimalProduct
import com.example.game.model.CropType
import com.example.game.model.GameUiState
import com.example.game.model.LandZone
import com.example.game.model.WorkerRoleMode
import com.example.game.model.WorkerStyle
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
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodLight

@Composable
fun FarmPanelOverlay(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    AnimatedVisibility(
        visible = state.activePanel != ActivePanel.NONE,
        enter = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.72f)),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x991E1006))
                .clickable(onClick = { gameManager.closePanel() })
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            WoodPanel(
                cornerRadius = 20.dp,
                parchmentInner = true,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxHeight(0.94f)
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 760.dp)
                    .clickable(enabled = false) {},
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    val title = when (state.activePanel) {
                        ActivePanel.SHOP -> "Shop (20 Crops & Feed)"
                        ActivePanel.MARKET -> "Harvest Market"
                        ActivePanel.WORKERS -> "Workers (${state.workers.size}/${WorkerAI.MAX_WORKERS})"
                        ActivePanel.LIVESTOCK -> "Livestock Farms"
                        ActivePanel.UPGRADES -> "Expand & Upgrades"
                        ActivePanel.ORDERS -> "Daily Orders"
                        ActivePanel.DECOR -> "Build & Decorate"
                        ActivePanel.INVENTORY -> "Farm Storage"
                        ActivePanel.SETTINGS -> "Settings"
                        ActivePanel.NONE -> ""
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WoodBorder)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFFFFF6DF)),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WoodDark)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SpriteImage(sprites, "ui/coin", null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${state.money}g",
                                        style = MaterialTheme.typography.labelMedium.copy(color = CoinGold),
                                    )
                                }
                            }
                        }
                        WoodButton(
                            onClick = { gameManager.closePanel() },
                            topColor = BerryRed,
                            bottomColor = BerryRedDark,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(6.dp),
                            testTag = "close_panel_button",
                            contentDesc = "Close panel",
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Body
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                    ) {
                        when (state.activePanel) {
                            ActivePanel.SHOP -> ShopPanelContent(state, sprites, gameManager)
                            ActivePanel.MARKET -> MarketPanelContent(state, sprites, gameManager)
                            ActivePanel.WORKERS -> WorkersPanelContent(state, sprites, gameManager)
                            ActivePanel.LIVESTOCK -> LivestockPanelContent(state, sprites, gameManager)
                            ActivePanel.UPGRADES -> UpgradesPanelContent(state, sprites, gameManager)
                            ActivePanel.ORDERS -> OrdersPanelContent(state, sprites, gameManager)
                            ActivePanel.DECOR -> DecorPanelContent(state, sprites, gameManager)
                            ActivePanel.INVENTORY -> StoragePanelContent(state, sprites, gameManager)
                            ActivePanel.SETTINGS -> SettingsPanelContent(state, gameManager)
                            ActivePanel.NONE -> {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    var shopTab by remember { mutableStateOf(0) } // 0 = Seeds, 1 = Animal Feed
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WoodButton(
                    onClick = { shopTab = 0 },
                    active = shopTab == 0,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    testTag = "shop_tab_seeds",
                ) {
                    Text("Seeds (20 Crops)", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
                }
                WoodButton(
                    onClick = { shopTab = 1 },
                    active = shopTab == 1,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    testTag = "shop_tab_feed",
                ) {
                    Text("Animal Feed (${state.totalFeedCount})", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
                }
            }
            if (shopTab == 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFEAB0))
                        .border(1.5.dp, CoinGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SpriteImage(sprites, "crops/${state.time.hotCrop.id}", null, Modifier.size(18.dp))
                    Text(
                        text = "Hot: ${state.time.hotCrop.displayName} 1.5× (${state.effectiveSellPrice(state.time.hotCrop)}g)",
                        style = MaterialTheme.typography.labelSmall.copy(color = WoodDark),
                    )
                }
            }
        }
        if (shopTab == 0) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 210.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(CropType.entries, key = { it.id }) { crop ->
                    val owned = state.seedInventory[crop] ?: 0
                    val isHot = crop == state.time.hotCrop
                    val sellPrice = state.effectiveSellPrice(crop)
                    val profit = sellPrice - crop.seedPrice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isHot) Color(0xFFFFF3CE) else ParchmentCard)
                            .border(if (isHot) 2.dp else 1.5.dp, if (isHot) CoinGold else WoodLight, RoundedCornerShape(14.dp))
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
                            SpriteImage(sprites, "crops/seed_${crop.id}", crop.displayName, Modifier.size(40.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isHot) "${crop.displayName} ★ 1.5×" else crop.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                            )
                            val seasonMark = if (crop.preferredSeason == state.time.season) " • ${crop.preferredSeason.label} ★" else " • ${crop.preferredSeason.label}"
                            Text(
                                text = "${crop.growthDurationSec.toInt()}s • Sells ${sellPrice}g (+${profit}g)$seasonMark",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                            Text(
                                text = "Owned: $owned",
                                style = MaterialTheme.typography.labelSmall.copy(color = MeadowGreenDark),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            WoodButton(
                                onClick = { gameManager.buySeeds(crop, 1) },
                                enabled = state.money >= crop.seedPrice,
                                topColor = MeadowGreenLight,
                                bottomColor = MeadowGreenDark,
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "buy_1_${crop.id}",
                            ) {
                                Text("+1 • ${crop.seedPrice}g", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                            }
                            WoodButton(
                                onClick = { gameManager.buySeeds(crop, 5) },
                                enabled = state.money >= crop.seedPrice * 5,
                                topColor = Color(0xFFF6C244),
                                bottomColor = Color(0xFFB57C14),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "buy_5_${crop.id}",
                            ) {
                                Text("+5 • ${crop.seedPrice * 5}g", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 240.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(AnimalFeed.entries, key = { it.id }) { feed ->
                    val owned = state.feedInventory[feed] ?: 0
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
                            SpriteImage(sprites, feed.spriteKey, feed.displayName, Modifier.size(40.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feed.displayName, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                            Text(
                                text = if (feed.isCowFeed) "For Cows • +${feed.troughFill.toInt()}% trough" else "For Chickens • +${feed.troughFill.toInt()}% trough",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                            Text(
                                text = "Owned: $owned",
                                style = MaterialTheme.typography.labelSmall.copy(color = MeadowGreenDark),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            WoodButton(
                                onClick = { gameManager.buyFeed(feed, 1) },
                                enabled = state.money >= feed.buyPrice,
                                topColor = MeadowGreenLight,
                                bottomColor = MeadowGreenDark,
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "buy_1_${feed.id}",
                            ) {
                                Text("+1 • ${feed.buyPrice}g", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                            }
                            WoodButton(
                                onClick = { gameManager.buyFeed(feed, 5) },
                                enabled = state.money >= feed.buyPrice * 5,
                                topColor = Color(0xFFF6C244),
                                bottomColor = Color(0xFFB57C14),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "buy_5_${feed.id}",
                            ) {
                                Text("+5 • ${feed.buyPrice * 5}g", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Summary bar with Sell All & optional Auto-Sell toggle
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
            Column {
                Text(
                    text = "Stored Items: ${state.totalStoredItems}  •  Value: ${state.totalStorageValue}g",
                    style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                )
                val millBonus = ((state.upgrades.marketPriceMultiplier - 1f) * 100).toInt()
                Text(
                    text = if (millBonus > 0) "Windmill bonus active: +$millBonus% sell prices!" else "Crops & farm animal products stored here",
                    style = MaterialTheme.typography.bodySmall.copy(color = if (millBonus > 0) MeadowGreenDark else ParchmentMuted),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-Sell", style = MaterialTheme.typography.labelMedium.copy(color = ParchmentInk))
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = state.settings.autoSellEnabled,
                        onCheckedChange = { enabled ->
                            gameManager.updateSettings { it.copy(autoSellEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = MeadowGreen),
                    )
                }
                WoodButton(
                    onClick = { gameManager.sellAllCrops() },
                    enabled = state.totalStorageValue > 0,
                    topColor = Color(0xFFF6C244),
                    bottomColor = Color(0xFFB57C14),
                    testTag = "sell_all_button",
                ) {
                    Text(
                        text = "Sell All (${state.totalStorageValue}g)",
                        style = MaterialTheme.typography.labelLarge.copy(color = WoodDark),
                    )
                }
            }
        }

        val itemsList = CropType.entries.filter { (state.cropStorage[it] ?: 0) > 0 }
        val productList = AnimalProduct.entries.filter { (state.productStorage[it] ?: 0) > 0 }
        val feedList = AnimalFeed.entries.filter { (state.feedInventory[it] ?: 0) > 0 }
        if (itemsList.isEmpty() && productList.isEmpty() && feedList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SpriteImage(sprites, "decorations/harvest_basket", null, Modifier.size(64.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "No harvested crops or animal products yet!",
                        style = MaterialTheme.typography.titleMedium.copy(color = ParchmentInk),
                    )
                    Text(
                        "Harvest mature crops, tap ready animals, or hire workers to collect them.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ParchmentMuted),
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(productList, key = { "prod_${it.id}" }) { prod ->
                    val qty = state.productStorage[prod] ?: 0
                    val unitPrice = state.effectiveProductPrice(prod)
                    val total = qty * unitPrice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF8E8))
                            .border(1.5.dp, CoinGold, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpriteImage(sprites, prod.spriteKey, prod.displayName, Modifier.size(38.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${prod.displayName}  ×$qty",
                                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                            )
                            Text(
                                "${unitPrice}g each • Total ${total}g",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                        }
                        WoodButton(
                            onClick = { gameManager.sellProduct(prod, 1) },
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Sell 1", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                        }
                        WoodButton(
                            onClick = { gameManager.sellProduct(prod, qty) },
                            topColor = Color(0xFFF6C244),
                            bottomColor = Color(0xFFB57C14),
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            testTag = "sell_all_${prod.id}",
                        ) {
                            Text("Sell $qty (${total}g)", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
                        }
                    }
                }
                items(itemsList, key = { it.id }) { crop ->
                    val qty = state.cropStorage[crop] ?: 0
                    val isHot = crop == state.time.hotCrop
                    val unitPrice = state.effectiveSellPrice(crop)
                    val total = qty * unitPrice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isHot) Color(0xFFFFF3CE) else ParchmentCard)
                            .border(if (isHot) 2.dp else 1.5.dp, if (isHot) CoinGold else WoodLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpriteImage(sprites, "crops/${crop.id}", crop.displayName, Modifier.size(38.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isHot) "${crop.displayName}  ×$qty  ★ HOT 1.5×" else "${crop.displayName}  ×$qty",
                                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                            )
                            Text(
                                "${unitPrice}g each • Total ${total}g",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                        }
                        WoodButton(
                            onClick = { gameManager.sellCrop(crop, 1) },
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Sell 1", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                        }
                        WoodButton(
                            onClick = { gameManager.sellCrop(crop, qty) },
                            topColor = Color(0xFFF6C244),
                            bottomColor = Color(0xFFB57C14),
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            testTag = "sell_all_${crop.id}",
                        ) {
                            Text("Sell $qty (${total}g)", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
                        }
                    }
                }
                items(feedList, key = { "feed_${it.id}" }) { feed ->
                    val qty = state.feedInventory[feed] ?: 0
                    val total = qty * feed.sellPrice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ParchmentDeep)
                            .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpriteImage(sprites, feed.spriteKey, feed.displayName, Modifier.size(34.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${feed.displayName}  ×$qty  (Animal Feed)",
                                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                            )
                            Text(
                                "${feed.sellPrice}g each • Surplus feed",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                        }
                        WoodButton(
                            onClick = { gameManager.sellFeed(feed, 1) },
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Sell 1", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkersPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Left: Hire New Workers
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Hire Automatic Workers",
                style = MaterialTheme.typography.titleMedium.copy(color = ParchmentInk),
            )
            val maxWorkers = WorkerAI.maxWorkersFor(state.unlockedZones)
            Text(
                "1 worker per unlocked field + 1 Cow + 1 Chicken. No salaries!",
                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(WorkerStyle.entries, key = { it.id }) { style ->
                    val cost = gameManager.workerHireCost(style, state.workers.size)
                    val canBuy = state.money >= cost && state.workers.size < maxWorkers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ParchmentCard)
                            .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpriteImage(sprites, style.idleSprite, style.roleLabel, Modifier.size(40.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.roleLabel, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                            Text(
                                "Speed ${(style.walkSpeed).toInt()} • Auto-spreads across fields",
                                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                            )
                        }
                        WoodButton(
                            onClick = { gameManager.hireWorker(style) },
                            enabled = canBuy,
                            topColor = MeadowGreenLight,
                            bottomColor = MeadowGreenDark,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            testTag = "hire_${style.id}",
                        ) {
                            Text(
                                text = if (state.workers.size >= maxWorkers) "Unlock Land" else "Hire ${cost}g",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            )
                        }
                    }
                }
            }
        }

        // Right: Active Workers Status + Field Distribution + Zone/Role Toggles
        val zoneAssignments = WorkerAI.computeZoneAssignments(state.workers, state.unlockedZones)
        val zoneCounts = LandZone.entries
            .filter { it in state.unlockedZones }
            .associateWith { z -> zoneAssignments.values.count { it == z } }

        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Active Crew (${state.workers.size}/${WorkerAI.maxWorkersFor(state.unlockedZones)})",
                    style = MaterialTheme.typography.titleMedium.copy(color = ParchmentInk),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WoodButton(
                        onClick = { gameManager.updateSettings { it.copy(autoReplantEnabled = !it.autoReplantEnabled) } },
                        active = state.settings.autoReplantEnabled,
                        cornerRadius = 8.dp,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                        testTag = "toggle_auto_replant",
                    ) {
                        Text(
                            if (state.settings.autoReplantEnabled) "Replant ON" else "Replant OFF",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        )
                    }
                    WoodButton(
                        onClick = { gameManager.updateSettings { it.copy(autoBuySeedsEnabled = !it.autoBuySeedsEnabled) } },
                        active = state.settings.autoBuySeedsEnabled,
                        cornerRadius = 8.dp,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                        testTag = "toggle_auto_buy",
                    ) {
                        Text(
                            if (state.settings.autoBuySeedsEnabled) "AutoBuy ON" else "AutoBuy OFF",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        )
                    }
                }
            }
            // Live field balance summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ParchmentDeep)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                zoneCounts.forEach { (zone, count) ->
                    Text(
                        text = "${zone.shortTitle}:$count",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (count >= 2) MeadowGreenDark else ParchmentInk,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Text(
                    text = "Cows:${state.cowWorkerCount} Chicks:${state.chickenWorkerCount}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFFB56900),
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            if (state.workers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ParchmentDeep),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Workers automatically spread 2–3 per unlocked field! Tap a worker's field button to pin them.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ParchmentMuted),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(state.workers, key = { idx, w -> "${w.id}_$idx" }) { _, w ->
                        val effZone = zoneAssignments[w.id] ?: LandZone.STARTER
                        val zoneLabel = when (w.roleMode) {
                            WorkerRoleMode.COW_CARE -> "Cow Barn"
                            WorkerRoleMode.CHICKEN_CARE -> "Coop"
                            else -> if (w.assignedZone == null) "Auto:${effZone.shortTitle}" else effZone.shortTitle
                        }
                        val roleColor = when (w.roleMode) {
                            WorkerRoleMode.WATER -> WaterBlue
                            WorkerRoleMode.HARVEST -> Color(0xFFD49218)
                            WorkerRoleMode.PLANT -> MeadowGreenDark
                            WorkerRoleMode.COW_CARE -> Color(0xFFE07A00)
                            WorkerRoleMode.CHICKEN_CARE -> Color(0xFFB89600)
                            WorkerRoleMode.ALL -> WoodBorder
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ParchmentCard)
                                .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SpriteImage(sprites, w.style.idleSprite, w.name, Modifier.size(34.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${w.name} • ${w.style.roleLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                                )
                                Text(
                                    w.statusText,
                                    style = MaterialTheme.typography.bodySmall.copy(color = WaterBlue),
                                    maxLines = 1,
                                )
                            }
                            WoodButton(
                                onClick = { if (!w.roleMode.isLivestockRole) gameManager.cycleWorkerZone(w.id) else gameManager.openPanel(ActivePanel.LIVESTOCK) },
                                topColor = when {
                                    w.roleMode == WorkerRoleMode.COW_CARE -> Color(0xFFD67800)
                                    w.roleMode == WorkerRoleMode.CHICKEN_CARE -> Color(0xFFB59600)
                                    w.assignedZone == null -> MeadowGreen
                                    else -> Color(0xFF6B8E23)
                                },
                                bottomColor = WoodDark,
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp),
                                testTag = "worker_zone_${w.id}",
                            ) {
                                Text(
                                    text = zoneLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                )
                            }
                            WoodButton(
                                onClick = { gameManager.cycleWorkerRole(w.id) },
                                topColor = roleColor,
                                bottomColor = WoodDark,
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp),
                                testTag = "worker_role_${w.id}",
                            ) {
                                Text(
                                    text = w.roleMode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradesPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    var tab by remember { mutableStateOf(0) } // 0 = Farm Upgrades, 1 = Land Expansion

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WoodButton(
                onClick = { tab = 0 },
                active = tab == 0,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                testTag = "tab_tool_upgrades",
            ) {
                Text("Tools & Buildings", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
            }
            WoodButton(
                onClick = { tab = 1 },
                active = tab == 1,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                testTag = "tab_land_expansion",
            ) {
                Text("Land Expansion (${state.unlockedZones.size}/${LandZone.entries.size})", style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
            }
        }

        if (tab == 0) {
            val u = state.upgrades
            val canCost = when (u.wateringCanLevel) { 1 -> 140; 2 -> 340; else -> 0 }
            val basketCost = when (u.harvestBasketLevel) { 1 -> 180; 2 -> 420; else -> 0 }
            val bootsCost = when (u.bootsLevel) { 1 -> 120; 2 -> 280; else -> 0 }
            val trainCost = when (u.workerTrainingLevel) { 1 -> 220; 2 -> 480; else -> 0 }
            val ghCost = when (u.greenhouseLevel) { 1 -> 260; 2 -> 560; else -> 0 }
            val millCost = when (u.windmillLevel) { 1 -> 280; 2 -> 600; else -> 0 }
            val barnCost = when (u.barnLevel) { 1 -> 240; 2 -> 520; else -> 0 }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 250.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    UpgradeCard(
                        title = "Greenhouse Lv.${u.greenhouseLevel}",
                        desc = "+${((u.growthSpeedMultiplier - 1f) * 100).toInt()}% crop growth speed everywhere",
                        cost = ghCost,
                        maxed = u.greenhouseLevel >= 3,
                        affordable = state.money >= ghCost,
                        sprites = sprites,
                        spriteKey = "buildings/greenhouse",
                        onBuy = { gameManager.upgradeGreenhouse() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Windmill Lv.${u.windmillLevel}",
                        desc = "+${((u.marketPriceMultiplier - 1f) * 100).toInt()}% Market sell prices",
                        cost = millCost,
                        maxed = u.windmillLevel >= 3,
                        affordable = state.money >= millCost,
                        sprites = sprites,
                        spriteKey = "buildings/windmill",
                        onBuy = { gameManager.upgradeWindmill() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Barn Lv.${u.barnLevel}",
                        desc = "+${((u.animalSpeedMultiplier - 1f) * 100).toInt()}% faster Egg/Milk/Wool + double chance",
                        cost = barnCost,
                        maxed = u.barnLevel >= 3,
                        affordable = state.money >= barnCost,
                        sprites = sprites,
                        spriteKey = "buildings/barn",
                        onBuy = { gameManager.upgradeBarn() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Watering Can Lv.${u.wateringCanLevel}",
                        desc = if (u.wateringCanLevel >= 3) "Splashes up to 5 nearby dry plots!" else "Splash-waters nearby dry crops automatically",
                        cost = canCost,
                        maxed = u.wateringCanLevel >= 3,
                        affordable = state.money >= canCost,
                        sprites = sprites,
                        spriteKey = "tools/water_icon",
                        onBuy = { gameManager.upgradeWateringCan() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Lucky Basket Lv.${u.harvestBasketLevel}",
                        desc = "${(u.doubleHarvestChance * 100).toInt()}% chance for 2× double crop harvest!",
                        cost = basketCost,
                        maxed = u.harvestBasketLevel >= 3,
                        affordable = state.money >= basketCost,
                        sprites = sprites,
                        spriteKey = "decorations/harvest_basket",
                        onBuy = { gameManager.upgradeHarvestBasket() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Swift Boots Lv.${u.bootsLevel}",
                        desc = "Walk speed ${u.playerWalkSpeed.toInt()} across your expanded farm",
                        cost = bootsCost,
                        maxed = u.bootsLevel >= 3,
                        affordable = state.money >= bootsCost,
                        onBuy = { gameManager.upgradeBoots() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Worker Training Lv.${u.workerTrainingLevel}",
                        desc = "All workers move & farm ${((u.workerSpeedBonus - 1f) * 100).toInt()}% faster",
                        cost = trainCost,
                        maxed = u.workerTrainingLevel >= 3,
                        affordable = state.money >= trainCost,
                        onBuy = { gameManager.upgradeWorkerTraining() },
                    )
                }
                item {
                    UpgradeCard(
                        title = "Auto-Sprinkler",
                        desc = "Keeps every unlocked plot continuously watered",
                        cost = 520,
                        maxed = u.sprinklerUnlocked,
                        affordable = state.money >= 520,
                        onBuy = { gameManager.unlockSprinkler() },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(LandZone.entries, key = { it.id }) { zone ->
                    val unlocked = zone in state.unlockedZones
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (unlocked) Color(0xFFE7F5DF) else ParchmentCard)
                            .border(
                                2.dp,
                                if (unlocked) MeadowGreen else WoodLight,
                                RoundedCornerShape(14.dp),
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) MeadowGreenDark else WoodBorder,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(zone.title, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                            Text(zone.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted))
                            Text(
                                zone.plotCountLabel,
                                style = MaterialTheme.typography.labelSmall.copy(color = MeadowGreenDark),
                            )
                        }
                        if (unlocked) {
                            WoodButton(
                                onClick = { gameManager.jumpCameraToZone(zone) },
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("View", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                }
                            }
                        } else {
                            WoodButton(
                                onClick = { gameManager.unlockZone(zone) },
                                enabled = state.money >= zone.unlockCost,
                                topColor = Color(0xFFF6C244),
                                bottomColor = Color(0xFFB57C14),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                testTag = "unlock_${zone.id}",
                            ) {
                                Text("${zone.unlockCost}g", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    desc: String,
    cost: Int,
    maxed: Boolean,
    affordable: Boolean,
    sprites: SpriteBank? = null,
    spriteKey: String? = null,
    onBuy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (maxed) Color(0xFFE7F5DF) else ParchmentCard)
            .border(2.dp, if (maxed) MeadowGreen else WoodLight, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (sprites != null && spriteKey != null) {
            SpriteImage(sprites, spriteKey, title, Modifier.size(36.dp))
        } else {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (maxed) MeadowGreenDark else CoinGold,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
            Text(desc, style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted))
        }
        WoodButton(
            onClick = onBuy,
            enabled = !maxed && affordable,
            topColor = if (maxed) MeadowGreen else Color(0xFFF6C244),
            bottomColor = if (maxed) MeadowGreenDark else Color(0xFFB57C14),
            cornerRadius = 8.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = if (maxed) "MAX" else "${cost}g",
                style = MaterialTheme.typography.labelSmall.copy(color = if (maxed) Color.White else WoodDark),
            )
        }
    }
}

@Composable
private fun StoragePanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Seeds: ${state.totalSeeds}  •  Items: ${state.totalStoredItems} (${state.totalStorageValue}g)",
                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
            )
            WoodButton(
                onClick = { gameManager.openPanel(ActivePanel.MARKET) },
                topColor = Color(0xFFF6C244),
                bottomColor = Color(0xFFB57C14),
            ) {
                Text("Go to Market", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark))
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AnimalProduct.entries, key = { "inv_prod_${it.id}" }) { prod ->
                val count = state.productStorage[prod] ?: 0
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF8E8))
                        .border(1.5.dp, CoinGold, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpriteImage(sprites, prod.spriteKey, prod.displayName, Modifier.size(34.dp))
                    Column {
                        Text(prod.displayName, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                        Text(
                            "Stored: $count • ${state.effectiveProductPrice(prod)}g ea",
                            style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                        )
                    }
                }
            }
            items(AnimalFeed.entries, key = { "inv_feed_${it.id}" }) { feed ->
                val count = state.feedInventory[feed] ?: 0
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF3F8E9))
                        .border(1.5.dp, MeadowGreen, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpriteImage(sprites, feed.spriteKey, feed.displayName, Modifier.size(34.dp))
                    Column {
                        Text(feed.displayName, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                        Text(
                            "Feed stock: $count",
                            style = MaterialTheme.typography.bodySmall.copy(color = MeadowGreenDark),
                        )
                    }
                }
            }
            items(CropType.entries, key = { it.id }) { crop ->
                val seedCount = state.seedInventory[crop] ?: 0
                val cropCount = state.cropStorage[crop] ?: 0
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ParchmentCard)
                        .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpriteImage(sprites, "crops/${crop.id}", crop.displayName, Modifier.size(34.dp))
                    Column {
                        Text(crop.displayName, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk))
                        Text(
                            "Seeds: $seedCount • Crop: $cropCount",
                            style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPanelContent(
    state: GameUiState,
    gameManager: GameManager,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                SettingRow(
                    title = "Auto-Replant After Harvest",
                    subtitle = "Automatically replant the same crop when seeds are owned",
                    checked = state.settings.autoReplantEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(autoReplantEnabled = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Auto-Buy Missing Seeds",
                    subtitle = "When Auto-Replant is on, buy seeds directly from coins",
                    checked = state.settings.autoBuySeedsEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(autoBuySeedsEnabled = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Sound Effects (SFX)",
                    subtitle = "Cozy planting, watering, harvest, and coin chimes",
                    checked = state.settings.sfxEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(sfxEnabled = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Haptic Feedback",
                    subtitle = "Gentle vibration when planting, harvesting, or upgrading",
                    checked = state.settings.hapticsEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(hapticsEnabled = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Day / Night Cycle",
                    subtitle = "Golden sunset and glowing lantern twilight",
                    checked = state.settings.dayNightCycleEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(dayNightCycleEnabled = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Virtual Walk Joystick",
                    subtitle = "Show thumbstick in bottom-left corner",
                    checked = state.settings.showJoystick,
                    onToggle = { v -> gameManager.updateSettings { it.copy(showJoystick = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Plot Water & Harvest Hints",
                    subtitle = "Show droplet icons and mature crop sparkles",
                    checked = state.settings.showPlotHints,
                    onToggle = { v -> gameManager.updateSettings { it.copy(showPlotHints = v) } },
                )
            }
            item {
                SettingRow(
                    title = "Auto-Sell Harvested Crops",
                    subtitle = "Off by default so workers deposit into storage",
                    checked = state.settings.autoSellEnabled,
                    onToggle = { v -> gameManager.updateSettings { it.copy(autoSellEnabled = v) } },
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Lifetime earned: ${state.totalEarned}g • Harvested: ${state.totalHarvested} • ${state.lastSavedLabel}",
                style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WoodButton(
                    onClick = { gameManager.saveNow(silent = false) },
                    topColor = MeadowGreenLight,
                    bottomColor = MeadowGreenDark,
                    testTag = "save_now_button",
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Save, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Now", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                    }
                }
                WoodButton(
                    onClick = {
                        if (confirmReset) {
                            confirmReset = false
                            gameManager.resetFarm()
                        } else {
                            confirmReset = true
                        }
                    },
                    topColor = BerryRed,
                    bottomColor = BerryRedDark,
                    testTag = "reset_farm_button",
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (confirmReset) "Confirm Reset" else "New Farm",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ParchmentCard)
            .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk, fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = ParchmentMuted))
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = MeadowGreen),
        )
    }
}
