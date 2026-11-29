package echo.music.iad1tya.vikram.shared

/**
 * Vikram shared listening — "Listen Together" room model.
 *
 * IMPORTANT: the app ALREADY has a working Listen Together transport
 * (listentogether/: ListenTogetherManager, ListenTogetherClient,
 * ListenTogetherServers, Protocol, MessageCodec — LAN, local network only).
 * This file does NOT re-implement transport. It adds the Vikram-branded
 * room model on top: shared queue, reactions, and sync state that the UI
 * shows, mapped onto the existing protocol message types
 * (create_room / join_room / playback_action / sync_playback / chat /
 * suggest_track / approve_suggestion).
 *
 * No cloud server is involved — rooms live on the local network, like
 * the existing feature.
 */
object SharedListening {

    enum class Role { HOST, GUEST }

    data class RoomMember(val id: String, val displayName: String, val role: Role)

    data class QueuedSong(
        val trackId: String,
        val title: String,
        val artist: String,
        val suggestedBy: String,
        val approved: Boolean = true,
    )

    data class Reaction(val memberId: String, val emoji: String, val atEpochMs: Long)

    data class RoomState(
        val roomId: String,
        val roomName: String,
        val host: RoomMember,
        val members: List<RoomMember>,
        val queue: List<QueuedSong>,
        val currentTrackId: String?,
        val positionMs: Long,
        val isPlaying: Boolean,
        val reactions: List<Reaction>,
    )

    /** Add a suggested song; guests' suggestions start unapproved. */
    fun suggestSong(room: RoomState, song: QueuedSong, byGuest: Boolean): RoomState {
        val entry = if (byGuest) song.copy(approved = false) else song
        return room.copy(queue = room.queue + entry)
    }

    fun approveSuggestion(room: RoomState, trackId: String): RoomState =
        room.copy(
            queue = room.queue.map {
                if (it.trackId == trackId) it.copy(approved = true) else it
            },
        )

    /** Next approved song in the shared queue after [currentTrackId]. */
    fun nextApproved(room: RoomState, currentTrackId: String?): QueuedSong? {
        val approved = room.queue.filter { it.approved }
        if (currentTrackId == null) return approved.firstOrNull()
        val index = approved.indexOfFirst { it.trackId == currentTrackId }
        if (index < 0) return approved.firstOrNull()
        return approved.getOrNull(index + 1)
    }

    /** Apply a playback sync update (maps to SYNC_PLAYBACK / sync_playback). */
    fun applySync(
        room: RoomState,
        trackId: String?,
        positionMs: Long,
        isPlaying: Boolean,
    ): RoomState = room.copy(
        currentTrackId = trackId,
        positionMs = positionMs.coerceAtLeast(0L),
        isPlaying = isPlaying,
    )

    fun addReaction(room: RoomState, reaction: Reaction): RoomState =
        room.copy(reactions = (room.reactions + reaction).takeLast(50))

    /** Drift between two devices' positions; >2s means "re-sync now". */
    fun needsResync(myPositionMs: Long, hostPositionMs: Long): Boolean =
        kotlin.math.abs(myPositionMs - hostPositionMs) > 2_000L
}
