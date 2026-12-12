package com.pbs.tvshows.ui.player

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.core.view.isVisible
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.media3.ui.R as MediaUiR
import androidx.media3.ui.TrackSelectionDialogBuilder
import com.pbs.tvshows.R

@OptIn(UnstableApi::class)
internal class EpisodePlayerView(context: Context, private val alternateQualities: Map<String, String>) :
    PlayerView(context) {

    constructor(context: Context) : this(context, emptyMap())

    private val qualityButton: View
    private var qualityDialog: Dialog? = null

    private val trackListener = object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) {
            updateQualityButton(tracks)
        }
    }

    init {
        // Android 14 can size the SurfaceView before its Compose container settles.
        setEnableComposeSurfaceSyncWorkaround(true)

        val settingsButton = findViewById<View>(MediaUiR.id.exo_settings)
        val controls = settingsButton.parent as ViewGroup
        qualityButton = LayoutInflater.from(context).inflate(R.layout.player_quality_button, controls, false)
        qualityButton.isVisible = false
        controls.addView(qualityButton, controls.indexOfChild(settingsButton))
        qualityButton.setOnClickListener { showQualityOptions() }
    }

    override fun setPlayer(player: Player?) {
        if (this.player === player) return
        qualityDialog?.dismiss()
        this.player?.removeListener(trackListener)
        super.setPlayer(player)
        player?.addListener(trackListener)
        updateQualityButton(player?.currentTracks ?: Tracks.EMPTY)
    }

    private fun updateQualityButton(tracks: Tracks) {
        val supportedQualities = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
            .sumOf { group -> (0 until group.length).count(group::isTrackSupported) }
        qualityButton.isVisible = alternateQualities.size > 1 || supportedQualities > 1
    }

    private fun showQualityOptions() {
        val player = player ?: return
        val title = context.getString(R.string.video_quality)
        qualityDialog = if (alternateQualities.size > 1) {
            buildQualityUrlDialog(player, title)
        } else {
            TrackSelectionDialogBuilder(context, title, player, C.TRACK_TYPE_VIDEO).build()
        }
        qualityDialog?.setOnDismissListener { qualityDialog = null }
        qualityDialog?.show()
    }

    private fun buildQualityUrlDialog(player: Player, title: String): Dialog {
        val choices = alternateQualities.entries.toList()
        val currentUrl = player.currentMediaItem?.localConfiguration?.uri?.toString()
        val selected = choices.indexOfFirst { it.value == currentUrl }
        return AlertDialog.Builder(context)
            .setTitle(title)
            .setSingleChoiceItems(choices.map { it.key }.toTypedArray(), selected) { dialog, index ->
                val url = choices[index].value
                val item = player.currentMediaItem
                if (item != null && item.localConfiguration?.uri?.toString() != url) {
                    player.setMediaItem(item.buildUpon().setUri(url).build(), player.currentPosition)
                    player.prepare()
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
    }
}
