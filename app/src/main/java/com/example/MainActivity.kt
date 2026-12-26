package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.logic.GameManager
import com.example.game.model.ActivePanel
import com.example.game.ui.FarmPanelOverlay
import com.example.game.ui.FarmWorldCanvas
import com.example.game.ui.HudOverlay
import com.example.ui.theme.HDPixelFarmTheme
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {
    private val gameManager: GameManager by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            HDPixelFarmTheme {
                val state by gameManager.uiState.collectAsStateWithLifecycle()

                // Silky VSYNC-locked 60/90/120 FPS game loop!
                LaunchedEffect(Unit) {
                    var lastNs = 0L
                    while (isActive) {
                        withFrameNanos { frameNs ->
                            if (lastNs != 0L) {
                                val dt = (frameNs - lastNs) / 1_000_000_000f
                                gameManager.stepFrame(dt)
                            }
                            lastNs = frameNs
                        }
                    }
                }

                BackHandler(enabled = state.pendingDecor != null || state.pendingPlotBrush != null || state.removeModeEnabled || state.activePanel != ActivePanel.NONE) {
                    if (state.pendingDecor != null || state.pendingPlotBrush != null || state.removeModeEnabled) {
                        gameManager.cancelPlacingDecor()
                    } else {
                        gameManager.closePanel()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    FarmWorldCanvas(
                        state = state,
                        sprites = gameManager.sprites,
                        onWorldTap = gameManager::onWorldTap,
                        onPan = gameManager::panCamera,
                        onZoom = gameManager::zoomCamera,
                    )
                    HudOverlay(
                        state = state,
                        sprites = gameManager.sprites,
                        onOpenPanel = gameManager::openPanel,
                        onSelectTool = gameManager::selectTool,
                        onSelectSeed = gameManager::selectSeed,
                        onTogglePause = gameManager::togglePause,
                        onSetSpeed = gameManager::setSpeed,
                        onZoom = gameManager::zoomCamera,
                        onRecenter = gameManager::recenterCamera,
                        onMove = gameManager::setMoveInput,
                        onQuickAction = gameManager::interactNearestPlot,
                        onCancelDecor = gameManager::cancelPlacingDecor,
                    )
                    FarmPanelOverlay(
                        state = state,
                        sprites = gameManager.sprites,
                        gameManager = gameManager,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        gameManager.onResume()
    }

    override fun onPause() {
        gameManager.onPause()
        super.onPause()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
