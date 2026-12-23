package com.turkcedinle

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Bildirim perdesindeki aç/kapa düğmesi. */
class ListenTile : TileService() {

    private val scope = MainScope()
    private var watching: Job? = null

    // Perde açıkken çeviri başka bir nedenle durursa düğme de kapansın diye sürekli izlenir.
    override fun onStartListening() {
        watching?.cancel()
        watching = scope.launch { LiveState.flow.map { it.running }.distinctUntilChanged().collect(::show) }
    }

    override fun onStopListening() {
        watching?.cancel()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun show(running: Boolean) {
        qsTile?.apply {
            state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        if (LiveState.flow.value.running) {
            ListenService.stop(this)
            show(running = false)
            return
        }
        val intent = StartActivity.intent(this, openYoutube = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 2, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
