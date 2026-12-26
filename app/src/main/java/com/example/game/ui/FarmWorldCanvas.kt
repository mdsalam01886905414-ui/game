package com.example.game.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.assets.SpriteBank
import com.example.game.logic.FarmManager
import com.example.game.model.AmbientAnimal
import com.example.game.model.DecorCatalog
import com.example.game.model.FarmPlot
import com.example.game.model.FeedbackKind
import com.example.game.model.GameUiState
import com.example.game.model.GrowthStage
import com.example.game.model.LandZone
import com.example.game.model.LivestockEntity
import com.example.game.model.LivestockKind
import com.example.game.model.ParticleKind
import com.example.game.model.PlacedDecor
import com.example.game.model.PlayerState
import com.example.game.model.PropCategory
import com.example.game.model.Season
import com.example.game.model.ToolType
import com.example.game.model.WeatherType
import com.example.game.model.WorkerRoleMode
import com.example.game.model.WorkerState
import com.example.game.model.WorkerTaskType
import com.example.game.model.WorldProp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private sealed class RenderEntry(val sortY: Float) {
    class PropEntry(val prop: WorldProp) : RenderEntry(prop.y)
    class DecorEntry(val placed: PlacedDecor, val catalog: DecorCatalog) : RenderEntry(placed.y)
    class CropEntry(val plot: FarmPlot) : RenderEntry(plot.y + 20f)
    class AnimalEntry(val animal: AmbientAnimal) : RenderEntry(animal.y)
    class LivestockEntry(val animal: LivestockEntity) : RenderEntry(animal.y)
    class WorkerEntry(val worker: WorkerState) : RenderEntry(worker.y)
    class PlayerEntry(val player: PlayerState) : RenderEntry(player.y)
}

@Composable
fun FarmWorldCanvas(
    state: GameUiState,
    sprites: SpriteBank,
    onWorldTap: (Float, Float) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
            color = android.graphics.Color.WHITE
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(200, 30, 15, 5))
        }
    }
    val subPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 14f
            color = android.graphics.Color.rgb(255, 232, 130)
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.argb(220, 30, 15, 5))
        }
    }
    val popupPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 21f
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(220, 20, 10, 5))
        }
    }

    val currentCamera = state.camera

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(zoom - 1f) > 0.005f) {
                        onZoom(zoom)
                    }
                    if (abs(pan.x) > 0.5f || abs(pan.y) > 0.5f) {
                        onPan(pan.x, pan.y)
                    }
                }
            }
            .pointerInput(currentCamera.x, currentCamera.y, currentCamera.zoom) {
                detectTapGestures { screenOffset ->
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    val z = currentCamera.zoom.coerceAtLeast(0.62f)
                    val maxCamX = (FarmManager.WORLD_WIDTH - halfW / z).coerceAtLeast(FarmManager.WORLD_WIDTH / 2f)
                    val minCamX = (halfW / z).coerceAtMost(FarmManager.WORLD_WIDTH / 2f)
                    val maxCamY = (FarmManager.WORLD_HEIGHT - halfH / z).coerceAtLeast(FarmManager.WORLD_HEIGHT / 2f)
                    val minCamY = (halfH / z).coerceAtMost(FarmManager.WORLD_HEIGHT / 2f)
                    val effX = currentCamera.x.coerceIn(minCamX, maxCamX)
                    val effY = currentCamera.y.coerceIn(minCamY, maxCamY)
                    val worldX = (screenOffset.x - halfW) / z + effX
                    val worldY = (screenOffset.y - halfH) / z + effY
                    onWorldTap(worldX, worldY)
                }
            }
    ) {
        val halfW = size.width / 2f
        val halfH = size.height / 2f
        val zoom = state.camera.zoom.coerceAtLeast(0.62f)
        val maxCamX = (FarmManager.WORLD_WIDTH - halfW / zoom).coerceAtLeast(FarmManager.WORLD_WIDTH / 2f)
        val minCamX = (halfW / zoom).coerceAtMost(FarmManager.WORLD_WIDTH / 2f)
        val maxCamY = (FarmManager.WORLD_HEIGHT - halfH / zoom).coerceAtLeast(FarmManager.WORLD_HEIGHT / 2f)
        val minCamY = (halfH / zoom).coerceAtMost(FarmManager.WORLD_HEIGHT / 2f)
        val camX = state.camera.x.coerceIn(minCamX, maxCamX)
        val camY = state.camera.y.coerceIn(minCamY, maxCamY)
        val timeSec = state.animTimeSec

        drawRect(color = Color(0xFF4F9A2F))

        withTransform({
            translate(left = halfW, top = halfH)
            scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            translate(left = -camX, top = -camY)
        }) {
            // Visible world bounds for culling
            val viewLeft = camX - halfW / zoom - 200f
            val viewRight = camX + halfW / zoom + 200f
            val viewTop = camY - halfH / zoom - 200f
            val viewBottom = camY + halfH / zoom + 200f

            // 1. Seamless grass tiles (extends cleanly past edges — zero flat bars ever!)
            drawTerrainLayer(sprites, viewLeft, viewRight, viewTop, viewBottom)

            // 2. Neat district lawn mats, Grand Crossroads roads & district plaques
            drawPathsLayer(sprites, labelPaint)

            // 3. Water features drawn under characters
            for (prop in state.props) {
                if (prop.category == PropCategory.WATER &&
                    prop.x in viewLeft..viewRight && prop.y in (viewTop - 160f)..(viewBottom + 160f)
                ) {
                    drawSpriteBottomCentered(sprites.get(prop.spriteKey), prop.x, prop.y, prop.width, prop.height)
                    val shimmerAlpha = (0.16f + 0.12f * sin(timeSec * 2.2f + prop.x)).coerceIn(0f, 0.35f)
                    drawOval(
                        color = Color.White.copy(alpha = shimmerAlpha),
                        topLeft = Offset(prop.x - 42f + sin(timeSec) * 8f, prop.y - prop.height * 0.52f),
                        size = Size(34f, 8f),
                    )
                }
            }

            // 4. Soil plots (base soil layer)
            drawSoilPlots(state, sprites, viewLeft, viewRight, viewTop, viewBottom, timeSec)

            // 5. Locked land zone signposts & gentle dashed wood borders
            drawLockedZoneOverlays(state, labelPaint, subPaint)

            // 6. Y-sorted entities (crops, buildings, trees, fences, custom decor, animals, workers, player)
            val entries = ArrayList<RenderEntry>(state.props.size + state.placedDecor.size + state.plots.size + state.workers.size + 12)
            for (prop in state.props) {
                if (prop.category != PropCategory.WATER &&
                    prop.x in (viewLeft - 140f)..(viewRight + 140f) &&
                    prop.y in (viewTop - 180f)..(viewBottom + 240f)
                ) {
                    entries += RenderEntry.PropEntry(prop)
                }
            }
            for (placed in state.placedDecor) {
                val cat = DecorCatalog.fromId(placed.decorId) ?: continue
                if (placed.x in (viewLeft - 140f)..(viewRight + 140f) &&
                    placed.y in (viewTop - 180f)..(viewBottom + 240f)
                ) {
                    entries += RenderEntry.DecorEntry(placed, cat)
                }
            }
            for (plot in state.plots) {
                if (plot.stage != GrowthStage.EMPTY &&
                    plot.zone in state.unlockedZones &&
                    plot.x in viewLeft..viewRight && plot.y in viewTop..viewBottom
                ) {
                    entries += RenderEntry.CropEntry(plot)
                }
            }
            for (animal in state.animals) {
                if (animal.x in viewLeft..viewRight && animal.y in viewTop..viewBottom) {
                    entries += RenderEntry.AnimalEntry(animal)
                }
            }
            for (animal in state.livestock) {
                if (animal.x in (viewLeft - 60f)..(viewRight + 60f) && animal.y in (viewTop - 60f)..(viewBottom + 60f)) {
                    entries += RenderEntry.LivestockEntry(animal)
                }
            }
            for (worker in state.workers) {
                if (worker.x in (viewLeft - 60f)..(viewRight + 60f) && worker.y in (viewTop - 60f)..(viewBottom + 60f)) {
                    entries += RenderEntry.WorkerEntry(worker)
                }
            }
            entries += RenderEntry.PlayerEntry(state.player)

            entries.sortBy { it.sortY }

            val season = state.time.season
            for (entry in entries) {
                when (entry) {
                    is RenderEntry.PropEntry -> {
                        val p = entry.prop
                        // Soft contact shadow under trees and buildings
                        if (p.category == PropCategory.TREE || p.category == PropCategory.BUILDING) {
                            drawOval(
                                color = Color(0x361E1108),
                                topLeft = Offset(p.x - p.width * 0.38f, p.y - 16f),
                                size = Size(p.width * 0.76f, 22f),
                            )
                        }
                        val spriteKey = if (p.category == PropCategory.TREE) {
                            FarmManager.seasonTreeSprite(p.spriteKey, season)
                        } else p.spriteKey
                        drawSpriteBottomCentered(sprites.get(spriteKey), p.x, p.y, p.width, p.height)
                        // Subtle floating badge on hero buildings
                        if (p.label != null && p.interactivePanel != com.example.game.model.ActivePanel.NONE) {
                            val badgeY = p.y - p.height + 8f
                            drawRoundRect(
                                color = Color(0xDD4A2811),
                                topLeft = Offset(p.x - 42f, badgeY - 22f),
                                size = Size(84f, 24f),
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                            drawRoundRect(
                                color = Color(0xFFE6B678),
                                topLeft = Offset(p.x - 42f, badgeY - 22f),
                                size = Size(84f, 24f),
                                cornerRadius = CornerRadius(12f, 12f),
                                style = Stroke(2f),
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                p.label,
                                p.x,
                                badgeY - 4f,
                                subPaint,
                            )
                        }
                    }

                    is RenderEntry.DecorEntry -> {
                        val d = entry.placed
                        val c = entry.catalog
                        val h = c.width * c.heightRatio
                        if (c.spriteKey != "water/pond_small") {
                            drawOval(
                                color = Color(0x321E1108),
                                topLeft = Offset(d.x - c.width * 0.36f, d.y - 12f),
                                size = Size(c.width * 0.72f, 18f),
                            )
                        }
                        drawSpriteBottomCentered(sprites.get(c.spriteKey), d.x, d.y, c.width, h)
                    }

                    is RenderEntry.CropEntry -> {
                        drawCropOnPlot(entry.plot, sprites, timeSec, state.settings.showPlotHints)
                    }

                    is RenderEntry.AnimalEntry -> {
                        val a = entry.animal
                        val hop = abs(sin(a.hopPhase)) * 3.5f
                        drawOval(
                            color = Color(0x331B0E06),
                            topLeft = Offset(a.x - a.width * 0.32f, a.y - 8f),
                            size = Size(a.width * 0.64f, 13f),
                        )
                        drawSpriteBottomCentered(
                            sprites.get(a.spriteKey),
                            a.x,
                            a.y - hop,
                            a.width,
                            a.width * 0.92f,
                            flipX = !a.facingRight,
                        )
                        // Floating ready-product bubble (Egg / Milk / Wool)
                        val prod = a.product
                        if (prod != null && a.productReady) {
                            val bob = sin(timeSec * 4.5f + a.id) * 5f
                            val by = a.y - a.width * 0.95f - 18f + bob
                            drawCircle(
                                color = Color(0xEE5A3315),
                                radius = 20f,
                                center = Offset(a.x, by),
                            )
                            drawCircle(
                                color = Color(0xFFFFF4CC),
                                radius = 17.5f,
                                center = Offset(a.x, by),
                            )
                            drawSpriteBottomCentered(
                                sprites.get(prod.spriteKey),
                                a.x,
                                by + 13f,
                                26f,
                                26f,
                            )
                        }
                    }

                    is RenderEntry.LivestockEntry -> {
                        val a = entry.animal
                        val isCow = a.kind == LivestockKind.COW
                        val w = if (a.spriteVariant == "animals/cow_calf") 62f else if (a.spriteVariant == "animals/chick_1" || a.spriteVariant == "animals/chick_2") 34f else a.kind.width
                        val hop = abs(sin(a.hopPhase)) * if (isCow) 3f else 4f
                        drawOval(
                            color = Color(0x361B0E06),
                            topLeft = Offset(a.x - w * 0.34f, a.y - 8f),
                            size = Size(w * 0.68f, 13f),
                        )
                        drawSpriteBottomCentered(
                            sprites.get(a.displaySprite),
                            a.x,
                            a.y - hop,
                            w,
                            w * 0.9f,
                            flipX = !a.facingRight,
                        )
                        val bob = sin(timeSec * 4.5f + a.id) * 4.5f
                        if (a.productReady) {
                            val by = a.y - w * 0.92f - 18f + bob
                            drawCircle(color = Color(0xEE5A3315), radius = 20f, center = Offset(a.x, by))
                            drawCircle(color = Color(0xFFFFF4CC), radius = 17.5f, center = Offset(a.x, by))
                            drawSpriteBottomCentered(sprites.get(a.kind.product.spriteKey), a.x, by + 13f, 26f, 26f)
                        } else if (a.isHungry) {
                            val by = a.y - w * 0.9f - 16f + bob
                            val feedIcon = if (isCow) "ui/feed_hay" else "ui/feed_wheat"
                            drawCircle(color = Color(0xEE8A2D19), radius = 17f, center = Offset(a.x, by))
                            drawCircle(color = Color(0xFFFFE4DC), radius = 14.5f, center = Offset(a.x, by))
                            drawSpriteBottomCentered(sprites.get(feedIcon), a.x, by + 11f, 22f, 22f)
                        }
                    }

                    is RenderEntry.WorkerEntry -> {
                        drawWorker(entry.worker, sprites, timeSec, subPaint)
                    }

                    is RenderEntry.PlayerEntry -> {
                        drawPlayer(entry.player, sprites)
                    }
                }
            }

            // 6b. Compact fill bars over Cow & Chicken feeding troughs
            drawTroughBar(FarmManager.COW_TROUGH_X, FarmManager.COW_TROUGH_Y + 10f, state.cowTroughFood, viewLeft, viewRight, viewTop, viewBottom)
            drawTroughBar(FarmManager.CHICKEN_TROUGH_X, FarmManager.CHICKEN_TROUGH_Y + 10f, state.chickenTroughFood, viewLeft, viewRight, viewTop, viewBottom)

            // 7. Tap-walk indicator ring
            val wx = state.player.walkTargetX
            val wy = state.player.walkTargetY
            if (wx != null && wy != null) {
                val pulse = 18f + sin(timeSec * 6f) * 4f
                drawCircle(
                    color = Color(0xFFFFF0A6).copy(alpha = 0.72f),
                    radius = pulse,
                    center = Offset(wx, wy),
                    style = Stroke(width = 3f),
                )
            }

            // 8. World particles (water splashes, sparkles, dirt puffs, coin bursts)
            for (pt in state.particles) {
                val alpha = (1f - pt.age / pt.maxAge).coerceIn(0f, 1f)
                val pColor = when (pt.kind) {
                    ParticleKind.WATER_DROP -> Color(0xFF66D1FF).copy(alpha = alpha)
                    ParticleKind.SPARKLE -> Color(0xFFFFE761).copy(alpha = alpha)
                    ParticleKind.COIN_DOT -> Color(0xFFFFC42E).copy(alpha = alpha)
                    ParticleKind.DIRT_PUFF -> Color(0xFF9C663F).copy(alpha = alpha * 0.85f)
                    ParticleKind.LEAF -> Color(0xFF7AD955).copy(alpha = alpha)
                }
                drawCircle(
                    color = pColor,
                    radius = pt.size * (0.55f + 0.45f * alpha),
                    center = Offset(pt.x, pt.y),
                )
            }

            // 8b. Gentle auto-sprinkler mist ring when unlocked
            if (state.upgrades.sprinklerUnlocked) {
                val mistPhase = (timeSec * 0.65f) % 1f
                drawCircle(
                    color = Color(0xFF8BE2FF).copy(alpha = (1f - mistPhase) * 0.30f),
                    radius = 60f + mistPhase * 150f,
                    center = Offset(1236f, 1411f),
                    style = Stroke(width = 3f),
                )
            }

            // 9. Floating feedback popups (+g, Watered!, Planted!, 2x BONUS!)
            for (fb in state.feedback) {
                val alpha = (1f - fb.age / fb.duration).coerceIn(0f, 1f)
                popupPaint.color = when (fb.kind) {
                    FeedbackKind.GOLD -> Color(0xFFFFDA47).copy(alpha = alpha).toArgb()
                    FeedbackKind.BONUS -> Color(0xFFFFAE2B).copy(alpha = alpha).toArgb()
                    FeedbackKind.HARVEST -> Color(0xFF9DF26E).copy(alpha = alpha).toArgb()
                    FeedbackKind.WATER -> Color(0xFF69CFFF).copy(alpha = alpha).toArgb()
                    FeedbackKind.PLANT -> Color(0xFFC8F79A).copy(alpha = alpha).toArgb()
                    FeedbackKind.INFO -> Color.White.copy(alpha = alpha).toArgb()
                }
                drawContext.canvas.nativeCanvas.drawText(fb.text, fb.x, fb.y, popupPaint)
            }

            // 10. Warm golden lantern pools during evening/night
            val nightAlpha = if (state.settings.dayNightCycleEnabled) state.time.nightStrength else 0f
            if (nightAlpha > 0.08f) {
                for (prop in state.props) {
                    if (prop.isLightSource) {
                        val glowRadius = if (prop.category == PropCategory.BUILDING) 190f else 115f
                        val center = Offset(prop.x, prop.y - prop.height * 0.48f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFC95C).copy(alpha = nightAlpha * 0.65f),
                                    Color(0xFFFFA538).copy(alpha = nightAlpha * 0.22f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = glowRadius,
                            ),
                            radius = glowRadius,
                            center = center,
                        )
                    }
                }
                for (placed in state.placedDecor) {
                    val cat = DecorCatalog.fromId(placed.decorId) ?: continue
                    if (cat.isLightSource) {
                        val glowRadius = 115f
                        val center = Offset(placed.x, placed.y - 52f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFC95C).copy(alpha = nightAlpha * 0.65f),
                                    Color(0xFFFFA538).copy(alpha = nightAlpha * 0.22f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = glowRadius,
                            ),
                            radius = glowRadius,
                            center = center,
                        )
                    }
                }
            }
        }

        // 11. Screen-space rain streaks when raining
        if (state.time.weather == WeatherType.RAINY) {
            drawRainOverlay(timeSec)
        }

        // 11b. Gentle seasonal mood tint (keeps pixel art rich & cohesive)
        when (state.time.season) {
            Season.AUTUMN -> drawRect(color = Color(0xFFFFB74D).copy(alpha = 0.08f))
            Season.WINTER -> drawRect(color = Color(0xFFD6EEFF).copy(alpha = 0.14f))
            else -> {}
        }

        // 11c. Subtle border cue when placing a custom decoration
        if (state.pendingDecor != null) {
            drawRoundRect(
                color = Color(0xFFFFE57F).copy(alpha = 0.55f + 0.25f * sin(timeSec * 6f)),
                topLeft = Offset(6f, 6f),
                size = Size(size.width - 12f, size.height - 12f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)),
            )
        }

        // 12. Screen-space cozy sunset / twilight atmosphere
        if (state.settings.dayNightCycleEnabled) {
            val sunset = state.time.sunsetStrength
            if (sunset > 0.01f) {
                drawRect(color = Color(0xFFFF8C3A).copy(alpha = sunset))
            }
            val night = state.time.nightStrength
            if (night > 0.01f) {
                drawRect(color = Color(0xFF152445).copy(alpha = night * 0.72f))
            }
        }
    }
}

private fun DrawScope.drawTerrainLayer(
    sprites: SpriteBank,
    viewLeft: Float,
    viewRight: Float,
    viewTop: Float,
    viewBottom: Float,
) {
    val tile = FarmManager.TILE_SIZE
    val grassClean = sprites.get("terrain/grass_clean") ?: return

    val startCol = (viewLeft / tile).toInt() - 2
    val endCol = (viewRight / tile).toInt() + 2
    val startRow = (viewTop / tile).toInt() - 2
    val endRow = (viewBottom / tile).toInt() + 2

    val tileInt = tile.roundToInt()
    for (r in startRow..endRow) {
        for (c in startCol..endCol) {
            drawImage(
                image = grassClean,
                dstOffset = IntOffset(c * tileInt, r * tileInt),
                dstSize = IntSize(tileInt + 2, tileInt + 2),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

private fun DrawScope.drawPathsLayer(sprites: SpriteBank, labelPaint: Paint) {
    val sand = sprites.get("terrain/path_sandstone")
    val cobble = sprites.get("terrain/path_cobble")
    val plaza = sprites.get("terrain/plaza_circle")

    // Subtle soft district mats so all 4 neighborhoods read immediately as clean, tidy zones!
    val districts = listOf(
        // NW: Village & Homes (warm golden meadow courtyard)
        Triple(Offset(250f, 340f), Size(1660f, 675f), Color(0x18F7D689)),
        // NE: Livestock Farms (soft pasture sage)
        Triple(Offset(2120f, 340f), Size(1510f, 675f), Color(0x168AD478)),
        // SW: Crop Fields (rich warm loam glow)
        Triple(Offset(195f, 1170f), Size(1735f, 1020f), Color(0x14A47C4A)),
        // SE: Orchard, Flowers & Pond Park (blossom garden tint)
        Triple(Offset(2120f, 1170f), Size(1510f, 1020f), Color(0x18F4B8D4)),
    )
    for ((topLeft, sz, col) in districts) {
        drawRoundRect(
            color = col,
            topLeft = topLeft,
            size = sz,
            cornerRadius = CornerRadius(26f, 26f),
        )
        drawRoundRect(
            color = Color(0x454A2811),
            topLeft = topLeft,
            size = sz,
            cornerRadius = CornerRadius(26f, 26f),
            style = Stroke(width = 3f),
        )
    }

    // Grand Horizontal Boulevard dividing North (Village + Farms) & South (Fields + Orchard Park)
    if (sand != null) {
        for (x in 160..3640 step 64) {
            drawImage(
                image = sand,
                dstOffset = IntOffset(x, 1045),
                dstSize = IntSize(66, 68),
                filterQuality = FilterQuality.None,
            )
        }
        // Village Main Street directly in front of Barn, Market, Farmhouse, Shed, Greenhouse & Windmill
        for (x in 310..1920 step 64) {
            drawImage(
                image = sand,
                dstOffset = IntOffset(x, 650),
                dstSize = IntSize(66, 58),
                filterQuality = FilterQuality.None,
            )
        }
    }

    // Grand Vertical Avenue dividing West (Village + Crop Fields) & East (Livestock + Orchard Park)
    if (cobble != null) {
        for (y in 280..2220 step 56) {
            drawImage(
                image = cobble,
                dstOffset = IntOffset(1962, y),
                dstSize = IntSize(76, 58),
                filterQuality = FilterQuality.None,
            )
        }
        // 3 separate bordered Village-to-Fields Roads (West Barn x=539, Center Farmhouse x=1180, East Shed x=1469!)
        // West Road: Storage Barn → West Terrace / North Field / Root Garden
        drawRoundRect(
            color = Color(0x554A2811),
            topLeft = Offset(505f, 650f),
            size = Size(68f, 430f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        for (y in 655..1060 step 56) {
            drawImage(
                image = if (sand != null && y < 745) sand else cobble,
                dstOffset = IntOffset(512, y),
                dstSize = IntSize(54, 58),
                filterQuality = FilterQuality.None,
            )
        }

        // Center Road: Farmhouse Front Door → Home Meadow & South Field
        drawRoundRect(
            color = Color(0x664A2811),
            topLeft = Offset(1134f, 610f),
            size = Size(92f, 622f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        for (y in 615..1225 step 56) {
            drawImage(
                image = if (sand != null && y < 745) sand else cobble,
                dstOffset = IntOffset(1142, y),
                dstSize = IntSize(76, 58),
                filterQuality = FilterQuality.None,
            )
        }

        // East Road: Worker Shed / Greenhouse → East Field, Berry Terrace & Melon Meadow
        drawRoundRect(
            color = Color(0x554A2811),
            topLeft = Offset(1435f, 650f),
            size = Size(68f, 430f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        for (y in 655..1060 step 56) {
            drawImage(
                image = if (sand != null && y < 745) sand else cobble,
                dstOffset = IntOffset(1442, y),
                dstSize = IntSize(54, 58),
                filterQuality = FilterQuality.None,
            )
        }

        // Neat cobblestone gate connector lanes from Grand Boulevard right into Cow Farm & Chicken Farm gates
        for (y in 915..1055 step 48) {
            drawImage(image = cobble, dstOffset = IntOffset(2520, y), dstSize = IntSize(60, 52), filterQuality = FilterQuality.None)
            drawImage(image = cobble, dstOffset = IntOffset(3320, y), dstSize = IntSize(60, 52), filterQuality = FilterQuality.None)
        }
        // Neat service lanes separating Row 1 & Row 2 of Crop Fields (SW)
        for (x in 220..1920 step 56) {
            drawImage(
                image = cobble,
                dstOffset = IntOffset(x, 1622),
                dstSize = IntSize(58, 52),
                filterQuality = FilterQuality.None,
            )
        }
        for (y in 1110..1640 step 56) {
            drawImage(image = cobble, dstOffset = IntOffset(515, y), dstSize = IntSize(48, 58), filterQuality = FilterQuality.None)
            drawImage(image = cobble, dstOffset = IntOffset(980, y), dstSize = IntSize(48, 58), filterQuality = FilterQuality.None)
            drawImage(image = cobble, dstOffset = IntOffset(1445, y), dstSize = IntSize(48, 58), filterQuality = FilterQuality.None)
        }
        // Clean divider lane separating Cow Farm & Chicken Farm (NE)
        for (y in 380..1045 step 56) {
            drawImage(
                image = cobble,
                dstOffset = IntOffset(2865, y),
                dstSize = IntSize(54, 58),
                filterQuality = FilterQuality.None,
            )
        }
        // Park promenade running down the middle of Orchard & Twin Ponds (SE)
        for (y in 1110..2130 step 56) {
            drawImage(
                image = cobble,
                dstOffset = IntOffset(2872, y),
                dstSize = IntSize(56, 58),
                filterQuality = FilterQuality.None,
            )
        }
    }

    // Twin Stone Plazas: Central Crossroads & Farmhouse Forecourt
    if (plaza != null) {
        drawSpriteBottomCentered(plaza, 2000f, 1138f, 178f, 116f)
        drawSpriteBottomCentered(plaza, 1180f, 772f, 158f, 100f)
    }

    // Crisp wooden district plaques near the grand crossroads so every zone reads effortlessly
    val plaques = listOf(
        Triple("VILLAGE & HOMES", 1180f, 1020f),
        Triple("LIVESTOCK FARMS", 2890f, 1020f),
        Triple("CROP FIELDS", 1180f, 1162f),
        Triple("ORCHARD & FLOWERS", 2890f, 1162f),
    )
    for ((title, cx, cy) in plaques) {
        val w = if (title.length > 14) 220f else 178f
        drawRoundRect(
            color = Color(0xDC4A2811),
            topLeft = Offset(cx - w / 2f, cy - 18f),
            size = Size(w, 30f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = Color(0xFFE6B678),
            topLeft = Offset(cx - w / 2f, cy - 18f),
            size = Size(w, 30f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 2.5f),
        )
        drawContext.canvas.nativeCanvas.drawText(title, cx, cy + 4f, labelPaint)
    }
}

private fun DrawScope.drawTroughBar(
    cx: Float,
    y: Float,
    level: Float,
    viewLeft: Float,
    viewRight: Float,
    viewTop: Float,
    viewBottom: Float,
) {
    if (cx !in viewLeft..viewRight || y !in viewTop..viewBottom) return
    val w = 78f
    val h = 10f
    drawRoundRect(
        color = Color(0xCC2E1809),
        topLeft = Offset(cx - w / 2f, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(5f, 5f),
    )
    drawRoundRect(
        color = if (level < 30f) Color(0xFFE55336) else Color(0xFF7BE34E),
        topLeft = Offset(cx - w / 2f + 2f, y + 2f),
        size = Size(((w - 4f) * (level / 100f)).coerceIn(2f, w - 4f), h - 4f),
        cornerRadius = CornerRadius(3f, 3f),
    )
}

private fun DrawScope.drawSoilPlots(
    state: GameUiState,
    sprites: SpriteBank,
    viewLeft: Float,
    viewRight: Float,
    viewTop: Float,
    viewBottom: Float,
    timeSec: Float,
) {
    val soilDry = sprites.get("soil/soil_dry")
    val soilWet = sprites.get("soil/soil_wet")
    val soilEmpty = sprites.get("soil/soil_empty")
    val size = FarmManager.PLOT_SIZE.roundToInt()
    val half = size / 2

    for (plot in state.plots) {
        if (plot.x !in viewLeft..viewRight || plot.y !in viewTop..viewBottom) continue
        val unlocked = plot.zone in state.unlockedZones
        val tileImg = when {
            !unlocked -> soilEmpty ?: soilDry
            plot.watered -> soilWet ?: soilDry
            else -> soilDry
        }
        if (tileImg != null) {
            drawImage(
                image = tileImg,
                dstOffset = IntOffset(plot.x.roundToInt() - half, plot.y.roundToInt() - half),
                dstSize = IntSize(size, size),
                alpha = if (unlocked) 1f else 0.42f,
                filterQuality = FilterQuality.None,
            )
        }
        // Subtle selection highlight or mature golden glow ring
        if (unlocked && plot.id == state.selectedPlotId) {
            drawRoundRect(
                color = Color(0xFFFFF0A6),
                topLeft = Offset(plot.x - half - 2f, plot.y - half - 2f),
                size = Size(size + 4f, size + 4f),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 3.5f),
            )
        } else if (unlocked && plot.stage == GrowthStage.MATURE) {
            val pulse = (0.45f + 0.35f * sin(timeSec * 5f + plot.swayOffset)).coerceIn(0f, 1f)
            drawRoundRect(
                color = Color(0xFFFFE15A).copy(alpha = pulse),
                topLeft = Offset(plot.x - half + 1f, plot.y - half + 1f),
                size = Size(size - 2f, size - 2f),
                cornerRadius = CornerRadius(9f, 9f),
                style = Stroke(width = 3f),
            )
        }
    }
}

private fun DrawScope.drawCropOnPlot(
    plot: FarmPlot,
    sprites: SpriteBank,
    timeSec: Float,
    showHints: Boolean,
) {
    val crop = plot.cropType ?: return
    val img = sprites.cropStage(crop, plot.stage) ?: return

    val sway = sin(timeSec * 2.2f + plot.swayOffset) * if (plot.stage == GrowthStage.MATURE) 2.5f else 1.2f
    val bounceScale = 1f + sin(plot.bounceAnim * Math.PI).toFloat() * 0.16f
    val baseW = when (plot.stage) {
        GrowthStage.SEED -> 42f
        GrowthStage.SMALL -> 54f
        GrowthStage.GROWING -> 68f
        GrowthStage.MATURE -> 76f
        GrowthStage.EMPTY -> 0f
    }
    val w = baseW * bounceScale
    val h = w * (img.height.toFloat() / img.width.coerceAtLeast(1))

    drawSpriteBottomCentered(img, plot.x + sway, plot.y + 24f, w, h)

    if (!showHints) return

    // Subtle growth progress bar under growing crops
    if (plot.stage != GrowthStage.MATURE && plot.stage != GrowthStage.EMPTY) {
        val barW = 48f
        val barH = 6f
        val bx = plot.x - barW / 2f
        val by = plot.y + 28f
        drawRoundRect(
            color = Color(0xAA2D1809),
            topLeft = Offset(bx, by),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = if (plot.watered) Color(0xFF7BE34E) else Color(0xFFFFB240),
            topLeft = Offset(bx + 1f, by + 1f),
            size = Size(((barW - 2f) * plot.progress).coerceAtLeast(2f), barH - 2f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    // Dry water droplet badge if crop needs watering
    if (!plot.watered && plot.stage != GrowthStage.MATURE) {
        val bob = sin(timeSec * 4.5f + plot.swayOffset) * 3f
        val bx = plot.x + 22f
        val by = plot.y - 26f + bob
        drawCircle(color = Color(0xEE185A8B), radius = 12f, center = Offset(bx, by))
        drawCircle(color = Color(0xFF7CD6FF), radius = 10f, center = Offset(bx, by))
        drawCircle(color = Color.White, radius = 3.2f, center = Offset(bx - 2.5f, by - 2.5f))
    } else if (plot.stage == GrowthStage.MATURE) {
        val bob = sin(timeSec * 5f + plot.swayOffset) * 4f
        val bx = plot.x
        val by = plot.y - h + 8f + bob
        drawCircle(color = Color(0xFFFFE566), radius = 7f, center = Offset(bx, by))
        drawCircle(color = Color.White, radius = 3.5f, center = Offset(bx, by))
    }
}

private fun DrawScope.drawLockedZoneOverlays(
    state: GameUiState,
    labelPaint: Paint,
    subPaint: Paint,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
    for (zone in LandZone.entries) {
        if (zone in state.unlockedZones) continue
        val zonePlots = state.plots.filter { it.zone == zone }
        if (zonePlots.isEmpty()) continue
        val minX = zonePlots.minOf { it.x } - 52f
        val maxX = zonePlots.maxOf { it.x } + 52f
        val minY = zonePlots.minOf { it.y } - 52f
        val maxY = zonePlots.maxOf { it.y } + 52f

        drawRoundRect(
            color = Color(0x383A210D),
            topLeft = Offset(minX, minY),
            size = Size(maxX - minX, maxY - minY),
            cornerRadius = CornerRadius(18f, 18f),
        )
        drawRoundRect(
            color = Color(0xFFE6B678),
            topLeft = Offset(minX, minY),
            size = Size(maxX - minX, maxY - minY),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(width = 4f, pathEffect = dash),
        )

        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        drawRoundRect(
            color = Color(0xEE532C12),
            topLeft = Offset(cx - 88f, cy - 30f),
            size = Size(176f, 60f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        drawRoundRect(
            color = Color(0xFFF2C97D),
            topLeft = Offset(cx - 88f, cy - 30f),
            size = Size(176f, 60f),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 3f),
        )
        drawContext.canvas.nativeCanvas.drawText(zone.title, cx, cy - 5f, labelPaint)
        drawContext.canvas.nativeCanvas.drawText("Unlock • ${zone.unlockCost}g", cx, cy + 18f, subPaint)
    }
}

private fun DrawScope.drawPlayer(player: PlayerState, sprites: SpriteBank) {
    val walkFrame = ((player.animTimer * 8f).toInt() % 3)
    val key = when {
        player.actionAnim == ToolType.WATER -> if ((player.animTimer * 6f).toInt() % 2 == 0) "characters/player_water_1" else "characters/player_water_2"
        player.actionAnim == ToolType.HARVEST -> "characters/player_harvest"
        player.actionAnim == ToolType.PLANT -> if ((player.animTimer * 6f).toInt() % 2 == 0) "characters/player_hoe_1" else "characters/player_hoe_2"
        player.isMoving && player.facingBack -> "characters/player_back"
        player.isMoving -> listOf(
            "characters/player_walk_right_1",
            "characters/player_walk_right_2",
            "characters/player_walk_right_3"
        )[walkFrame]
        player.facingBack -> "characters/player_back"
        else -> "characters/player_idle_front"
    }
    val img = sprites.get(key) ?: sprites.get("characters/player_idle_front")
    val bob = if (player.isMoving) abs(sin(player.animTimer * 12f)) * 4f else 0f
    val flip = !player.facingRight && key.contains("right") || (!player.facingRight && player.actionAnim != null)

    drawOval(
        color = Color(0x451D1006),
        topLeft = Offset(player.x - 22f, player.y - 8f),
        size = Size(44f, 14f),
    )
    drawSpriteBottomCentered(img, player.x, player.y - bob, 72f, 88f, flipX = flip)
}

private fun DrawScope.drawWorker(
    worker: WorkerState,
    sprites: SpriteBank,
    timeSec: Float,
    subPaint: Paint,
) {
    val style = worker.style
    val key = when {
        worker.carriedCrop != null -> style.carrySprite
        worker.actionTimer > 0f && worker.task == WorkerTaskType.WATER -> style.waterSprite
        worker.actionTimer > 0f && worker.task == WorkerTaskType.HARVEST -> style.harvestSprite
        worker.isMoving -> {
            val frames = style.walkSprites
            val idx = if (worker.animTimer.isFinite() && worker.animTimer >= 0f && frames.isNotEmpty()) {
                (worker.animTimer * 6f).toInt() % frames.size
            } else 0
            frames[idx]
        }
        else -> style.idleSprite
    }
    val img = sprites.get(key) ?: sprites.get(style.idleSprite)
    val bob = if (worker.isMoving) abs(sin(worker.animTimer * 6f)) * 1.8f else 0f

    drawOval(
        color = Color(0x401D1006),
        topLeft = Offset(worker.x - 20f, worker.y - 7f),
        size = Size(40f, 13f),
    )
    drawSpriteBottomCentered(img, worker.x, worker.y - bob, 68f, 84f, flipX = !worker.facingRight)

    // Draw carried harvested crop above worker's hands/basket
    worker.carriedCrop?.let { crop ->
        sprites.cropIcon(crop)?.let { icon ->
            drawSpriteBottomCentered(icon, worker.x, worker.y - 76f + sin(timeSec * 6f) * 2f, 30f, 30f)
        }
    }

    // Tiny status pill above active worker
    val badgeColor = when (worker.task) {
        WorkerTaskType.WATER -> Color(0xFF2FA4EA)
        WorkerTaskType.HARVEST, WorkerTaskType.DEPOSIT_STORAGE -> Color(0xFFF5B700)
        WorkerTaskType.PLANT -> Color(0xFF5CB848)
        WorkerTaskType.REFILL_COW_TROUGH, WorkerTaskType.FEED_COW, WorkerTaskType.COLLECT_MILK -> Color(0xFFFF8F00)
        WorkerTaskType.REFILL_CHICKEN_TROUGH, WorkerTaskType.FEED_CHICKEN, WorkerTaskType.COLLECT_EGG -> Color(0xFFFFE066)
        else -> when (worker.roleMode) {
            WorkerRoleMode.COW_CARE -> Color(0xFFFF8F00)
            WorkerRoleMode.CHICKEN_CARE -> Color(0xFFFFE066)
            else -> Color(0xCC5C381C)
        }
    }
    drawRoundRect(
        color = Color(0xCC3D220D),
        topLeft = Offset(worker.x - 28f, worker.y - 104f),
        size = Size(56f, 18f),
        cornerRadius = CornerRadius(9f, 9f),
    )
    drawCircle(color = badgeColor, radius = 4.5f, center = Offset(worker.x - 19f, worker.y - 95f))
    drawContext.canvas.nativeCanvas.drawText(
        worker.name,
        worker.x + 4f,
        worker.y - 90f,
        subPaint.apply { textSize = 11f },
    )
    subPaint.textSize = 14f
}

private fun DrawScope.drawRainOverlay(timeSec: Float) {
    val count = 42
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val seed = i * 197.3f
        val x = ((seed + timeSec * 180f) % (w + 120f)) - 60f
        val y = ((seed * 3.1f + timeSec * 520f) % (h + 80f)) - 40f
        drawLine(
            color = Color(0x55B8EAFF),
            start = Offset(x, y),
            end = Offset(x - 10f, y + 26f),
            strokeWidth = 2.2f,
        )
    }
}

private fun DrawScope.drawSpriteBottomCentered(
    image: ImageBitmap?,
    cx: Float,
    bottomY: Float,
    targetWidth: Float,
    maxHeight: Float,
    flipX: Boolean = false,
) {
    if (image == null) return
    val aspect = image.height.toFloat() / image.width.coerceAtLeast(1)
    var drawW = targetWidth
    var drawH = drawW * aspect
    if (drawH > maxHeight) {
        drawH = maxHeight
        drawW = drawH / aspect.coerceAtLeast(0.1f)
    }
    if (flipX) {
        withTransform({
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(cx, bottomY))
        }) {
            drawImage(
                image = image,
                dstOffset = IntOffset((cx - drawW / 2f).roundToInt(), (bottomY - drawH).roundToInt()),
                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.None,
            )
        }
    } else {
        drawImage(
            image = image,
            dstOffset = IntOffset((cx - drawW / 2f).roundToInt(), (bottomY - drawH).roundToInt()),
            dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.None,
        )
    }
}
