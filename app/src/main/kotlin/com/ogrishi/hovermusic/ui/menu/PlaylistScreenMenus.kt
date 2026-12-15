package com.ogrishi.hovermusic.ui.menu

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import com.ogrishi.hovermusic.LocalListenTogetherManager
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.db.entities.Playlist
import com.ogrishi.hovermusic.db.entities.PlaylistSong
import com.ogrishi.hovermusic.supabase.SharedPlaylistTrackDto
import com.ogrishi.hovermusic.supabase.SupabaseEntryPoint
import com.ogrishi.hovermusic.ui.component.Material3MenuGroup
import com.ogrishi.hovermusic.ui.component.Material3MenuItemData
import com.ogrishi.hovermusic.utils.HoverShareLinks
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

suspend fun shareHoverLocalPlaylist(
  context: Context,
  playlist: Playlist,
  songs: List<PlaylistSong>,
) {
  val isYouTubePlaylist = playlist.playlist.browseId != null
  if (isYouTubePlaylist) {
    val shareText = HoverShareLinks.playlistUrl(playlist.playlist.browseId ?: "")
    val sendIntent =
      Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
      }
    context.startActivity(Intent.createChooser(sendIntent, null))
    return
  }

  val supabaseRepository =
    EntryPointAccessors.fromApplication(
      context.applicationContext,
      SupabaseEntryPoint::class.java,
    ).supabaseRepository()
  val mappedTracks =
    songs.map { ps ->
      SharedPlaylistTrackDto(
        id = ps.song.song.id,
        title = ps.song.song.title,
        artist = ps.song.artists.joinToString(", ") { it.name },
        durationSec = ps.song.song.duration,
        thumbnailUrl = ps.song.song.thumbnailUrl,
      )
    }
  val shareLink =
    supabaseRepository
      .publishSharedPlaylist(
        title = playlist.playlist.name,
        creatorName = "Hover Listener",
        creatorUserId = null,
        tracks = mappedTracks,
      )
      .getOrElse {
        HoverShareLinks.compactPlaylistFallbackUrl(
          title = playlist.playlist.name,
          trackIds = mappedTracks.map { it.id },
        )
      }
  val sendIntent =
    Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TEXT, shareLink)
      type = "text/plain"
    }
  context.startActivity(Intent.createChooser(sendIntent, null))
}

@Composable
fun LocalPlaylistMenu(
  playlist: Playlist,
  songs: List<PlaylistSong>,
  context: Context,
  downloadState: Int,
  onEdit: () -> Unit,
  onSync: () -> Unit,
  onDelete: () -> Unit,
  onDownload: () -> Unit,
  onExport: () -> Unit,
  onModifyWithAi: () -> Unit,
  onQueue: () -> Unit,
  onDismiss: () -> Unit,
) {
  val listenTogetherManager = LocalListenTogetherManager.current
  val isGuest = listenTogetherManager?.isGuestPlaybackRestricted == true
  val shareScope = rememberCoroutineScope()

  val downloadMenuItem =
    when (downloadState) {
      Download.STATE_COMPLETED ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.remove_download)) },
          description = { Text(stringResource(R.string.remove_download_playlist_desc)) },
          icon = { Icon(painter = painterResource(R.drawable.offline), contentDescription = null) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      Download.STATE_QUEUED,
      Download.STATE_DOWNLOADING ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.downloading)) },
          description = { Text(stringResource(R.string.download_in_progress_desc)) },
          icon = { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      else ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.action_download)) },
          description = { Text(stringResource(R.string.download_playlist_desc)) },
          icon = {
            Icon(painter = painterResource(R.drawable.download), contentDescription = null)
          },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
    }

  val isYouTubePlaylist = playlist.playlist.browseId != null

  val menuItems = buildList {
    add(
      Material3MenuItemData(
        title = { Text(stringResource(R.string.edit)) },
        description = { Text(stringResource(R.string.edit_playlist)) },
        icon = { Icon(painter = painterResource(R.drawable.edit), contentDescription = null) },
        onClick = {
          onEdit()
          onDismiss()
        },
      ),
    )

    if (playlist.playlist.isEditable) {
      add(
        Material3MenuItemData(
          title = { Text(stringResource(R.string.modify_with_ai)) },
          description = { Text(stringResource(R.string.modify_with_ai_desc)) },
          icon = {
            Icon(
              painter = painterResource(R.drawable.edit), // Or another icon
              contentDescription = null,
            )
          },
          onClick = {
            onModifyWithAi()
            onDismiss()
          },
        ),
      )
    }

    add(
      Material3MenuItemData(
        title = { Text(stringResource(R.string.export_as_csv)) },
        description = { Text(stringResource(R.string.export_playlist_desc)) },
        icon = {
          Icon(painter = painterResource(R.drawable.file_export), contentDescription = null)
        },
        onClick = {
          onExport()
          onDismiss()
        },
      ),
    )

    if (isYouTubePlaylist) {
      add(
        Material3MenuItemData(
          title = { Text(stringResource(R.string.action_sync)) },
          description = { Text(stringResource(R.string.sync_playlist_desc)) },
          icon = { Icon(painter = painterResource(R.drawable.sync), contentDescription = null) },
          onClick = {
            onSync()
            onDismiss()
          },
        ),
      )
    }

    if (!isGuest) {
      add(
        Material3MenuItemData(
          title = { Text(stringResource(R.string.add_to_queue)) },
          description = { Text(stringResource(R.string.add_to_queue_desc)) },
          icon = {
            Icon(painter = painterResource(R.drawable.queue_music), contentDescription = null)
          },
          onClick = {
            onQueue()
            onDismiss()
          },
        ),
      )
    }

    add(downloadMenuItem)

    add(
      Material3MenuItemData(
        title = { Text(stringResource(R.string.share)) },
        description = { Text(stringResource(R.string.share_playlist_desc)) },
        icon = { Icon(painter = painterResource(R.drawable.share), contentDescription = null) },
        onClick = {
          onDismiss()
          shareScope.launch {
            shareHoverLocalPlaylist(context = context, playlist = playlist, songs = songs)
          }
        },
      ),
    )

    add(
      Material3MenuItemData(
        title = { Text(stringResource(R.string.delete)) },
        description = { Text(stringResource(R.string.delete_playlist_desc)) },
        icon = { Icon(painter = painterResource(R.drawable.delete), contentDescription = null) },
        onClick = {
          onDelete()
          onDismiss()
        },
      ),
    )
  }

  Material3MenuGroup(items = menuItems)
}

@Composable
fun AutoPlaylistMenu(
  downloadState: Int,
  onQueue: () -> Unit,
  onDownload: () -> Unit,
  onDismiss: () -> Unit,
) {
  val listenTogetherManager = LocalListenTogetherManager.current
  val isGuest = listenTogetherManager?.isGuestPlaybackRestricted == true

  val downloadMenuItem =
    when (downloadState) {
      Download.STATE_COMPLETED ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.remove_download)) },
          description = { Text(stringResource(R.string.remove_download_playlist_desc)) },
          icon = { Icon(painter = painterResource(R.drawable.offline), contentDescription = null) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      Download.STATE_QUEUED,
      Download.STATE_DOWNLOADING ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.downloading)) },
          description = { Text(stringResource(R.string.download_in_progress_desc)) },
          icon = { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      else ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.action_download)) },
          description = { Text(stringResource(R.string.download_playlist_desc)) },
          icon = {
            Icon(painter = painterResource(R.drawable.download), contentDescription = null)
          },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
    }

  Material3MenuGroup(
    items =
      listOfNotNull(
        if (!isGuest) {
          Material3MenuItemData(
            title = { Text(stringResource(R.string.add_to_queue)) },
            description = { Text(stringResource(R.string.add_to_queue_desc)) },
            icon = {
              Icon(painter = painterResource(R.drawable.queue_music), contentDescription = null)
            },
            onClick = {
              onQueue()
              onDismiss()
            },
          )
        } else null,
        downloadMenuItem,
      ),
  )
}

@Composable
fun TopPlaylistMenu(
  downloadState: Int,
  onQueue: () -> Unit,
  onDownload: () -> Unit,
  onDismiss: () -> Unit,
) {
  val listenTogetherManager = LocalListenTogetherManager.current
  val isGuest = listenTogetherManager?.isGuestPlaybackRestricted == true

  val downloadMenuItem =
    when (downloadState) {
      Download.STATE_COMPLETED ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.remove_download)) },
          description = { Text(stringResource(R.string.remove_download_playlist_desc)) },
          icon = { Icon(painter = painterResource(R.drawable.offline), contentDescription = null) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      Download.STATE_QUEUED,
      Download.STATE_DOWNLOADING ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.downloading)) },
          description = { Text(stringResource(R.string.download_in_progress_desc)) },
          icon = { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      else ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.action_download)) },
          description = { Text(stringResource(R.string.download_playlist_desc)) },
          icon = {
            Icon(painter = painterResource(R.drawable.download), contentDescription = null)
          },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
    }

  Material3MenuGroup(
    items =
      listOfNotNull(
        if (!isGuest) {
          Material3MenuItemData(
            title = { Text(stringResource(R.string.add_to_queue)) },
            description = { Text(stringResource(R.string.add_to_queue_desc)) },
            icon = {
              Icon(painter = painterResource(R.drawable.queue_music), contentDescription = null)
            },
            onClick = {
              onQueue()
              onDismiss()
            },
          )
        } else null,
        downloadMenuItem,
      ),
  )
}

@Composable
fun CachePlaylistMenu(
  downloadState: Int,
  onQueue: () -> Unit,
  onDownload: () -> Unit,
  onDismiss: () -> Unit,
) {
  val listenTogetherManager = LocalListenTogetherManager.current
  val isGuest = listenTogetherManager?.isGuestPlaybackRestricted == true

  val downloadMenuItem =
    when (downloadState) {
      Download.STATE_COMPLETED ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.remove_download)) },
          description = { Text(stringResource(R.string.remove_download_playlist_desc)) },
          icon = { Icon(painter = painterResource(R.drawable.offline), contentDescription = null) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      Download.STATE_QUEUED,
      Download.STATE_DOWNLOADING ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.downloading)) },
          description = { Text(stringResource(R.string.download_in_progress_desc)) },
          icon = { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
      else ->
        Material3MenuItemData(
          title = { Text(stringResource(R.string.action_download)) },
          description = { Text(stringResource(R.string.download_playlist_desc)) },
          icon = {
            Icon(painter = painterResource(R.drawable.download), contentDescription = null)
          },
          onClick = {
            onDownload()
            onDismiss()
          },
        )
    }

  Material3MenuGroup(
    items =
      listOfNotNull(
        if (!isGuest) {
          Material3MenuItemData(
            title = { Text(stringResource(R.string.add_to_queue)) },
            description = { Text(stringResource(R.string.add_to_queue_desc)) },
            icon = {
              Icon(painter = painterResource(R.drawable.queue_music), contentDescription = null)
            },
            onClick = {
              onQueue()
              onDismiss()
            },
          )
        } else null,
        downloadMenuItem,
      ),
  )
}
