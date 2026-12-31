package com.audiobookshelf.app.player

import com.audiobookshelf.app.data.BookChapter
import com.google.android.exoplayer2.ForwardingPlayer
import com.google.android.exoplayer2.Player

/**
 * Player handed to the MediaSessionConnector only.
 *
 * The connector publishes the position within the current media item (audio file), but the session
 * metadata describes the whole book or the current chapter. This reports the position relative to
 * whatever the metadata describes so that position and duration match.
 */
class MediaSessionPlayer(
        player: Player,
        private val playerNotificationService: PlayerNotificationService
) : ForwardingPlayer(player) {

  // Uses the wrapped player since PlayerNotificationService.currentPlayer may not be set yet
  private fun getTrackStartOffsetMs(): Long {
    if (wrappedPlayer.mediaItemCount <= 1) return 0L
    return playerNotificationService.currentPlaybackSession?.getTrackStartOffsetMs(
            wrappedPlayer.currentMediaItemIndex
    )
            ?: 0L
  }

  /** Position in the whole book */
  fun getAbsolutePosition(): Long = wrappedPlayer.currentPosition + getTrackStartOffsetMs()

  /** Chapter shown in the media session, null when the whole book is shown */
  fun getDisplayChapter(): BookChapter? =
          playerNotificationService.getMediaSessionChapter(getAbsolutePosition())

  private fun toDisplayPosition(absolutePosition: Long): Long {
    val chapter = getDisplayChapter() ?: return absolutePosition.coerceAtLeast(0L)
    return (absolutePosition - chapter.startMs).coerceIn(0L, chapter.endMs - chapter.startMs)
  }

  override fun getCurrentPosition(): Long = toDisplayPosition(getAbsolutePosition())

  override fun getBufferedPosition(): Long =
          toDisplayPosition(wrappedPlayer.bufferedPosition + getTrackStartOffsetMs())
}
