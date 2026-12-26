package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.assets.SpriteBank
import com.example.game.logic.GameManager
import com.example.game.model.ActivePanel
import com.example.game.model.AnimalFeed
import com.example.game.model.GameUiState
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.ui.theme.CoinGold
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MeadowGreenLight
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentDeep
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodLight

private fun safeUnit(value: Float): Float = if (value.isFinite()) value.coerceIn(0f, 1f) else 0f

@Composable
private fun SafeFarmBar(
    fraction: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val clamped = safeUnit(fraction)
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(RoundedCornerShape(height / 2))
                    .background(color),
            )
        }
    }
}

@Composable
fun LivestockPanelContent(
    state: GameUiState,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    var tab by remember { mutableStateOf(0) } // 0 = Cow Farm, 1 = Chicken Farm
    val isCowTab = tab == 0
    val kind = if (isCowTab) LivestockKind.COW else LivestockKind.CHICKEN
    val herd = remember(state.livestock, kind) { state.livestock.filter { it.kind == kind } }
    val capacity = if (isCowTab) state.cowCapacity else state.chickenCapacity
    val farmLevel = if (isCowTab) state.cowFarmLevel else state.chickenFarmLevel
    val rawTrough = if (isCowTab) state.cowTroughFood else state.chickenTroughFood
    val troughLevel = if (rawTrough.isFinite()) rawTrough.coerceIn(0f, 100f) else 0f
    val feedTypes = if (isCowTab) AnimalFeed.cowFeeds else AnimalFeed.chickenFeeds
    val assignedWorkers = if (isCowTab) state.cowWorkerCount else state.chickenWorkerCount
    val readyCount = herd.count { it.productReady }
    val upgradeCost = if (isCowTab) {
        when (farmLevel) { 1 -> 380; 2 -> 760; else -> 0 }
    } else {
        when (farmLevel) { 1 -> 280; 2 -> 560; else -> 0 }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Tabs + Quick Actions row (horizontally scrollable on narrow screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cowReady = state.livestock.count { it.kind == LivestockKind.COW && it.productReady }
            val chickReady = state.livestock.count { it.kind == LivestockKind.CHICKEN && it.productReady }
            WoodButton(
                onClick = { tab = 0 },
                active = isCowTab,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                testTag = "tab_cow_farm",
            ) {
                Text(
                    if (cowReady > 0) "Cow Farm (${state.cowCount}/${state.cowCapacity}) • $cowReady!" else "Cow Farm (${state.cowCount}/${state.cowCapacity})",
                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                    maxLines = 1,
                )
            }
            WoodButton(
                onClick = { tab = 1 },
                active = !isCowTab,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                testTag = "tab_chicken_farm",
            ) {
                Text(
                    if (chickReady > 0) "Chicken Farm (${state.chickenCount}/${state.chickenCapacity}) • $chickReady!" else "Chicken Farm (${state.chickenCount}/${state.chickenCapacity})",
                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(4.dp))
            WoodButton(
                onClick = { if (isCowTab) gameManager.jumpCameraToCowFarm() else gameManager.jumpCameraToChickenFarm() },
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                testTag = "jump_livestock_farm",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Visit", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
                }
            }
            WoodButton(
                onClick = { gameManager.openPanel(ActivePanel.WORKERS) },
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text("Crew: $assignedWorkers", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
            }
        }

        // Farm status card: Trough bar, Fill Trough, Collect all, Upgrade Barn/Coop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ParchmentDeep)
                .border(1.5.dp, WoodLight, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpriteImage(
                sprites,
                if (isCowTab) "buildings/cow_barn" else "buildings/chicken_coop",
                kind.pluralLabel,
                Modifier.size(40.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "${if (isCowTab) "Cow Barn" else "Chicken Coop"} Lv.$farmLevel • ${if (isCowTab) "Milk" else "Eggs"}: ${state.productStorage[kind.product] ?: 0}",
                    style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Trough: ${troughLevel.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (troughLevel < 30f) Color(0xFFB33A22) else MeadowGreenDark,
                        ),
                        maxLines = 1,
                    )
                    SafeFarmBar(
                        fraction = troughLevel / 100f,
                        color = if (troughLevel < 30f) Color(0xFFE05232) else MeadowGreen,
                        trackColor = Color(0xFFD6C29F),
                        modifier = Modifier.weight(1f),
                        height = 8.dp,
                    )
                }
            }
            WoodButton(
                onClick = { gameManager.refillTrough(isCowTab) },
                enabled = troughLevel < 98f && feedTypes.any { (state.feedInventory[it] ?: 0) > 0 },
                topColor = MeadowGreenLight,
                bottomColor = MeadowGreenDark,
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                testTag = "refill_trough_button",
            ) {
                Text("Fill", style = MaterialTheme.typography.labelSmall.copy(color = Color.White), maxLines = 1)
            }
            WoodButton(
                onClick = { gameManager.collectAllLivestockProducts(isCowOnly = isCowTab) },
                enabled = readyCount > 0,
                topColor = Color(0xFFF6C244),
                bottomColor = Color(0xFFB57C14),
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                testTag = "collect_all_livestock",
            ) {
                Text("Collect ($readyCount)", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark), maxLines = 1)
            }
            WoodButton(
                onClick = { if (isCowTab) gameManager.upgradeCowFarm() else gameManager.upgradeChickenFarm() },
                enabled = farmLevel < 3 && state.money >= upgradeCost,
                cornerRadius = 8.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                testTag = "upgrade_livestock_farm",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ArrowUpward, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        if (farmLevel >= 3) "MAX" else "${upgradeCost}g",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        maxLines = 1,
                    )
                }
            }
        }

        // Feed stock & Buy animal strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            feedTypes.forEach { feed ->
                val owned = state.feedInventory[feed] ?: 0
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ParchmentCard)
                        .border(1.5.dp, WoodLight, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SpriteImage(sprites, feed.spriteKey, feed.displayName, Modifier.size(28.dp))
                    Column {
                        Text(
                            feed.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(color = ParchmentInk),
                            maxLines = 1,
                        )
                        Text(
                            "Stock: $owned",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (owned > 0) MeadowGreenDark else Color(0xFFB33A22),
                            ),
                            maxLines = 1,
                        )
                    }
                    WoodButton(
                        onClick = { gameManager.buyFeed(feed, 5) },
                        enabled = state.money >= feed.buyPrice * 5,
                        topColor = Color(0xFFF6C244),
                        bottomColor = Color(0xFFB57C14),
                        cornerRadius = 7.dp,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                        testTag = "quick_buy_${feed.id}",
                    ) {
                        Text(
                            "+5 • ${feed.buyPrice * 5}g",
                            style = MaterialTheme.typography.labelSmall.copy(color = WoodDark, fontSize = 10.sp),
                            maxLines = 1,
                        )
                    }
                }
            }

            WoodButton(
                onClick = { gameManager.buyLivestock(kind) },
                enabled = herd.size < capacity && state.money >= kind.buyCost,
                topColor = MeadowGreenLight,
                bottomColor = MeadowGreenDark,
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                testTag = "buy_${kind.id}",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        if (herd.size >= capacity) "Full" else "Buy ${if (isCowTab) "Cow" else "Hen"} ${kind.buyCost}g",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        maxLines = 1,
                    )
                }
            }
        }

        // Individual animals grid (bounded via weight(1f) + unique composite keys)
        if (herd.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ParchmentDeep),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No ${kind.pluralLabel.lowercase()} yet. Buy one above to start!",
                    style = MaterialTheme.typography.bodyMedium.copy(color = ParchmentMuted),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 210.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                itemsIndexed(
                    items = herd,
                    key = { index, animal -> "${animal.kind.id}_${animal.id}_$index" },
                ) { _, animal ->
                    LivestockCard(animal, sprites, gameManager)
                }
            }
        }
    }
}

@Composable
private fun LivestockCard(
    animal: LivestockEntity,
    sprites: SpriteBank,
    gameManager: GameManager,
) {
    val isCow = animal.kind == LivestockKind.COW
    val safeHunger = safeUnit(animal.hunger)
    val safeProd = safeUnit(animal.productProgress)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (animal.productReady) Color(0xFFFFF3CE) else ParchmentCard)
            .border(
                if (animal.productReady) 2.dp else 1.5.dp,
                if (animal.productReady) CoinGold else WoodLight,
                RoundedCornerShape(12.dp),
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SpriteImage(sprites, animal.displaySprite, animal.name, Modifier.size(40.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                animal.name,
                style = MaterialTheme.typography.titleSmall.copy(color = ParchmentInk),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Food", style = MaterialTheme.typography.labelSmall.copy(color = ParchmentMuted, fontSize = 9.sp), maxLines = 1)
                SafeFarmBar(
                    fraction = safeHunger,
                    color = if (animal.isHungry) Color(0xFFE05232) else MeadowGreen,
                    trackColor = Color(0xFFE3D2B2),
                    modifier = Modifier.weight(1f),
                    height = 6.dp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (isCow) "Milk" else "Egg", style = MaterialTheme.typography.labelSmall.copy(color = ParchmentMuted, fontSize = 9.sp), maxLines = 1)
                SafeFarmBar(
                    fraction = safeProd,
                    color = if (animal.isStarving) Color(0xFF9E9E9E) else CoinGold,
                    trackColor = Color(0xFFE3D2B2),
                    modifier = Modifier.weight(1f),
                    height = 6.dp,
                )
            }
            if (animal.isStarving) {
                Text(
                    "Hungry! Paused",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFB33A22), fontSize = 9.sp),
                    maxLines = 1,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (animal.productReady) {
                WoodButton(
                    onClick = { gameManager.collectLivestockProduct(animal.id) },
                    topColor = Color(0xFFF6C244),
                    bottomColor = Color(0xFFB57C14),
                    cornerRadius = 7.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Collect", style = MaterialTheme.typography.labelSmall.copy(color = WoodDark, fontSize = 10.sp), maxLines = 1)
                }
            }
            if (safeHunger < 0.85f) {
                WoodButton(
                    onClick = { gameManager.feedLivestock(animal.id) },
                    topColor = if (animal.isHungry) WaterBlue else MeadowGreenLight,
                    bottomColor = MeadowGreenDark,
                    cornerRadius = 7.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Feed", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp), maxLines = 1)
                }
            }
        }
    }
}
