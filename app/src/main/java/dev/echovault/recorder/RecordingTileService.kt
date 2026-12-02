package dev.echovault.recorder

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

class RecordingTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val action = if (RecordingService.isRecording) RecordingService.ACTION_STOP else RecordingService.ACTION_START
        val intent = Intent(this, RecordingService::class.java).setAction(action)
        if (action == RecordingService.ACTION_START) ContextCompat.startForegroundService(this, intent) else startService(intent)
        qsTile?.state = if (action == RecordingService.ACTION_START) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.updateTile()
    }
}
