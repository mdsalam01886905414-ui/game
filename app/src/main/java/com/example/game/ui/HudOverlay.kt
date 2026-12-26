package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.assets.SpriteBank
import com.example.game.model.ActivePanel
import com.example.game.model.CropType
import com.example.game.model.GameUiState
import com.example.game.model.ToolType
import com.example.game.model.WeatherType
import com.example.ui.theme.CoinGold
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenDark
import com.example.ui.theme.MeadowGreenLight
import com.example.ui.theme.ParchmentCard
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.SunAmber
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterBlueDark
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodHighlight
import com.example.ui.theme.WoodLight
import com.example.ui.theme.WoodMedium

@Composable
fun HudOverlay(
    state: GameUiState,
    sprites: SpriteBank,
    onOpenPanel: (ActivePanel) -> Unit,
    onSelectTool: (ToolType) -> Unit,
    onSelectSeed: (CropType) -> Unit,
    onTogglePause: () -> Unit,
    onSetSpeed: (Int) -> Unit,
    onZoom: (Float) -> Unit,
    onRecenter: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onQuickAction: () -> Unit,
    onCancelDecor: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // ---------- TOP BAR: Left (Avatar/Money), Center (Framed Menu Tray), Right (Clock/Controls) ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Left: Avatar + Money + Level + Daily Hot Crop
            Column(
                modifier = Modifier.zIndex(2f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WoodPanel(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4E8C3B))
                                .border(2.dp, WoodDark, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpriteImage(
                                sprites = sprites,
                                key = "ui/avatar_farmer",
                                contentDescription = "Farmer avatar",
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SpriteImage(
                                    sprites = sprites,
                                    key = "ui/coin",
                                    contentDescription = "Coins",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${state.money}g",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFF3C2),
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Text(
                                text = "Lv.${state.player.level} • ${state.workers.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFFF6DFB8),
                                    fontSize = 10.sp,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                WoodPanel(
                    cornerRadius = 11.dp,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                    modifier = Modifier.clickable { onOpenPanel(ActivePanel.MARKET) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        SpriteImage(sprites, "crops/${state.time.hotCrop.id}", null, Modifier.size(14.dp))
                        Text(
                            text = "${state.time.hotCrop.displayName} 1.5×",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = CoinGold,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Center: Framed recessed tray with clipped horizontal menu chips (never collides with clock!)
            val livestockAlert = state.readyLivestockCount + state.hungryLivestockCount
            Box(
                modifier = Modifier
                    .weight(1f)
                    .zIndex(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(WoodDark.copy(alpha = 0.42f))
                    .border(1.5.dp, WoodDark.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .clipToBounds()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds(),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "nav_shop") {
                        MenuNavChip(
                            label = "Shop",
                            icon = Icons.Rounded.Storefront,
                            active = state.activePanel == ActivePanel.SHOP,
                            badge = null,
                            testTag = "nav_shop",
                            onClick = { onOpenPanel(ActivePanel.SHOP) },
                        )
                    }
                    item(key = "nav_workers") {
                        MenuNavChip(
                            label = "Crew",
                            icon = Icons.Rounded.Groups,
                            active = state.activePanel == ActivePanel.WORKERS,
                            badge = if (state.workers.isNotEmpty()) "${state.workers.size}" else null,
                            testTag = "nav_workers",
                            onClick = { onOpenPanel(ActivePanel.WORKERS) },
                        )
                    }
                    item(key = "nav_livestock") {
                        MenuNavChip(
                            label = "Animals",
                            icon = Icons.Rounded.Eco,
                            active = state.activePanel == ActivePanel.LIVESTOCK,
                            badge = if (livestockAlert > 0) "$livestockAlert" else null,
                            testTag = "nav_livestock",
                            onClick = { onOpenPanel(ActivePanel.LIVESTOCK) },
                        )
                    }
                    item(key = "nav_market") {
                        MenuNavChip(
                            label = "Market",
                            icon = Icons.Rounded.Inventory2,
                            active = state.activePanel == ActivePanel.MARKET,
                            badge = if (state.totalStoredItems > 0) "${state.totalStoredItems}" else null,
                            testTag = "nav_market",
                            onClick = { onOpenPanel(ActivePanel.MARKET) },
                        )
                    }
                    item(key = "nav_orders") {
                        MenuNavChip(
                            label = "Orders",
                            icon = Icons.Rounded.Assignment,
                            active = state.activePanel == ActivePanel.ORDERS,
                            badge = if (state.readyOrderCount > 0) "${state.readyOrderCount}" else null,
                            testTag = "nav_orders",
                            onClick = { onOpenPanel(ActivePanel.ORDERS) },
                        )
                    }
                    item(key = "nav_decor") {
                        MenuNavChip(
                            label = "Build",
                            icon = Icons.Rounded.Build,
                            active = state.activePanel == ActivePanel.DECOR,
                            badge = null,
                            testTag = "nav_decor",
                            onClick = { onOpenPanel(ActivePanel.DECOR) },
                        )
                    }
                    item(key = "nav_upgrades") {
                        MenuNavChip(
                            label = "Expand",
                            icon = Icons.Rounded.Landscape,
                            active = state.activePanel == ActivePanel.UPGRADES,
                            badge = null,
                            testTag = "nav_upgrades",
                            onClick = { onOpenPanel(ActivePanel.UPGRADES) },
                        )
                    }
                }
            }

            // Right: Clock, Weather, Pause, Speed, Settings
            Row(
                modifier = Modifier.zIndex(2f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                WoodPanel(
                    cornerRadius = 13.dp,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val weatherIcon = when {
                            state.time.nightStrength > 0.35f -> Icons.Rounded.NightsStay
                            state.time.weather == WeatherType.RAINY -> Icons.Rounded.Grain
                            state.time.weather == WeatherType.BREEZE -> Icons.Rounded.Air
                            else -> Icons.Rounded.WbSunny
                        }
                        val iconTint = when {
                            state.time.nightStrength > 0.35f -> Color(0xFFAAD4FF)
                            state.time.weather == WeatherType.RAINY -> Color(0xFF7CD6FF)
                            else -> CoinGold
                        }
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = state.time.weather.label,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Column {
                            Text(
                                text = "${state.time.season.label.take(3)} • D${state.time.day}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFFF6DFB8),
                                    fontSize = 9.5.sp,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = if (state.time.isPaused) "PAUSED" else state.time.formattedClock,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (state.time.isPaused) Color(0xFFFFB4A2) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                WoodButton(
                    onClick = onTogglePause,
                    active = state.time.isPaused,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    testTag = "pause_button",
                    contentDesc = if (state.time.isPaused) "Resume game" else "Pause game",
                ) {
                    Icon(
                        imageVector = if (state.time.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                WoodButton(
                    onClick = {
                        val next = when (state.time.speedMultiplier) {
                            0, 1 -> 2
                            2 -> 4
                            else -> 1
                        }
                        onSetSpeed(next)
                    },
                    active = state.time.speedMultiplier > 1,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    testTag = "speed_button",
                    contentDesc = "Game speed ${state.time.speedMultiplier}x",
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${state.time.speedMultiplier.coerceAtLeast(1)}x",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                WoodButton(
                    onClick = { onOpenPanel(ActivePanel.SETTINGS) },
                    active = state.activePanel == ActivePanel.SETTINGS,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    testTag = "settings_button",
                    contentDesc = "Settings",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // ---------- TOP CENTER: Stacked Status + Active Build/Remove Mode Banners ----------
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 62.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
            ) {
                state.statusBanner?.let { banner ->
                    WoodPanel(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFFFF8E8)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Active Remove / Plot Brush / Building & Decor Placement Bar
            when {
                state.removeModeEnabled -> {
                    WoodPanel(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove mode",
                                tint = Color(0xFFFFB4A2),
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Tap placed house, decor, or custom plot to remove (50% refund)",
                                style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFFFE5DC)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WoodButton(
                                onClick = onCancelDecor,
                                topColor = Color(0xFFD64545),
                                bottomColor = Color(0xFF8F2222),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "cancel_decor_button",
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Done", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                }
                            }
                        }
                    }
                }

                state.pendingPlotBrush != null -> {
                    val brush = state.pendingPlotBrush
                    WoodPanel(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SpriteImage(sprites, "soil/soil_dry", brush.title, Modifier.size(24.dp))
                            Text(
                                text = "Tap open grass to place ${brush.title} (${brush.cost}g)",
                                style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFFFF3C2)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WoodButton(
                                onClick = onCancelDecor,
                                topColor = Color(0xFFD64545),
                                bottomColor = Color(0xFF8F2222),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "cancel_decor_button",
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Cancel", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                }
                            }
                        }
                    }
                }

                state.pendingDecor != null -> {
                    val pending = state.pendingDecor
                    WoodPanel(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SpriteImage(sprites, pending.spriteKey, pending.title, Modifier.size(26.dp))
                            Text(
                                text = "Tap meadow to place ${pending.title} (${pending.cost}g)",
                                style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFFFF3C2)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            WoodButton(
                                onClick = onCancelDecor,
                                topColor = Color(0xFFD64545),
                                bottomColor = Color(0xFF8F2222),
                                cornerRadius = 8.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                testTag = "cancel_decor_button",
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Cancel", style = MaterialTheme.typography.labelSmall.copy(color = Color.White))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- RIGHT EDGE: Camera Zoom & Follow Controls ----------
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            WoodButton(
                onClick = { onZoom(1.18f) },
                contentPadding = PaddingValues(6.dp),
                testTag = "zoom_in_button",
                contentDesc = "Zoom in",
            ) {
                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            WoodButton(
                onClick = { onZoom(0.84f) },
                contentPadding = PaddingValues(6.dp),
                testTag = "zoom_out_button",
                contentDesc = "Zoom out",
            ) {
                Icon(Icons.Rounded.Remove, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            WoodButton(
                onClick = onRecenter,
                active = state.camera.followPlayer,
                contentPadding = PaddingValues(6.dp),
                testTag = "recenter_button",
                contentDesc = "Follow player",
            ) {
                Icon(Icons.Rounded.CenterFocusStrong, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        // ---------- BOTTOM LEFT: Optional Virtual Joystick ----------
        if (state.settings.showJoystick) {
            FarmJoystick(
                onMove = onMove,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 4.dp),
            )
        }

        // ---------- BOTTOM CENTER: Warm Wooden Hotbar (Tools + 20 Seed Picker) ----------
        WoodPanel(
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 128.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolButton(
                    icon = Icons.Rounded.TouchApp,
                    label = "Auto",
                    selected = state.player.selectedTool == ToolType.SMART,
                    onClick = { onSelectTool(ToolType.SMART) },
                    testTag = "tool_auto",
                )
                ToolButton(
                    icon = Icons.Rounded.Eco,
                    label = "Plant",
                    selected = state.player.selectedTool == ToolType.PLANT,
                    onClick = { onSelectTool(ToolType.PLANT) },
                    testTag = "tool_plant",
                )
                ToolButton(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Water",
                    selected = state.player.selectedTool == ToolType.WATER,
                    onClick = { onSelectTool(ToolType.WATER) },
                    testTag = "tool_water",
                )

                // Divider bar
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(38.dp)
                        .background(WoodDark.copy(alpha = 0.55f))
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(CropType.entries, key = { it.id }) { crop ->
                        val count = state.seedInventory[crop] ?: 0
                        val selected = state.player.selectedSeed == crop
                        SeedSlot(
                            crop = crop,
                            count = count,
                            selected = selected,
                            sprites = sprites,
                            onClick = { onSelectSeed(crop) },
                        )
                    }
                }
            }
        }

        // ---------- BOTTOM RIGHT: Quick Action Button ----------
        WoodButton(
            onClick = onQuickAction,
            topColor = MeadowGreenLight,
            bottomColor = MeadowGreenDark,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            testTag = "action_button",
            contentDesc = "Farm nearest plot",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 8.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SpriteImage(
                    sprites = sprites,
                    key = when (state.player.selectedTool) {
                        ToolType.WATER -> "tools/water_icon"
                        ToolType.PLANT -> "tools/seed_icon"
                        else -> "tools/hand_icon"
                    },
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = when {
                        state.matureCount > 0 -> "Pick (${state.matureCount})"
                        state.readyAnimalCount > 0 -> "Collect (${state.readyAnimalCount})"
                        state.dryCount > 0 -> "Water (${state.dryCount})"
                        else -> "Act"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                )
            }
        }
    }
}

@Composable
private fun MenuNavChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    badge: String?,
    testTag: String,
    onClick: () -> Unit,
) {
    WoodButton(
        onClick = onClick,
        active = active,
        cornerRadius = 10.dp,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
        modifier = Modifier.widthIn(min = 48.dp),
        testTag = testTag,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.padding(top = if (badge != null) 2.dp else 0.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else Color(0xFFFFF1CE),
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(CoinGold)
                        .border(1.dp, WoodDark, CircleShape)
                        .padding(horizontal = 3.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = WoodDark,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val bg = if (selected) MeadowGreenLight else Color(0xFFEEDAB0)
    val borderCol = if (selected) MeadowGreenDark else WoodDark
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.dp, borderCol, RoundedCornerShape(10.dp))
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else ParchmentInk,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (selected) Color.White else ParchmentInk,
                    fontSize = 9.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeedSlot(
    crop: CropType,
    count: Int,
    selected: Boolean,
    sprites: SpriteBank,
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> Color(0xFFFFE590)
        count > 0 -> Color(0xFFFDF3D8)
        else -> Color(0xFFD9C7A3)
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.dp, if (selected) CoinGold else WoodDark.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .testTag("seed_${crop.id}")
            .clickable(onClick = onClick),
    ) {
        SpriteImage(
            sprites = sprites,
            key = "crops/seed_${crop.id}",
            contentDescription = "${crop.displayName} seeds ($count)",
            modifier = Modifier
                .size(34.dp)
                .align(Alignment.Center),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (count > 0) WoodDark.copy(alpha = 0.88f) else Color(0xAA8E2A22))
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontSize = 9.sp,
                ),
            )
        }
    }
}
