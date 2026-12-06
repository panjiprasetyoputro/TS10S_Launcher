package com.panji.headunitlauncher.data.media

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaSessionRepositoryTest {

    @Test
    fun `selectPrimaryIndex prioritizes playing over paused and stopped`() {
        val states = listOf(
            PlaybackState.STATE_STOPPED,
            PlaybackState.STATE_PAUSED,
            PlaybackState.STATE_PLAYING,
        )
        assertEquals(2, MediaSessionRepository.selectPrimaryIndex(states))
    }

    @Test
    fun `selectPrimaryIndex falls back to paused when nothing is playing`() {
        val states = listOf(
            PlaybackState.STATE_STOPPED,
            PlaybackState.STATE_PAUSED,
        )
        assertEquals(1, MediaSessionRepository.selectPrimaryIndex(states))
    }

    @Test
    fun `selectPrimaryIndex returns -1 for empty list`() {
        assertEquals(-1, MediaSessionRepository.selectPrimaryIndex(emptyList()))
    }

    @Test
    fun `selectPrimaryIndexWithMetadata ignores idle Topway BT Unknown stub and picks Spotify`() {
        val sessions = listOf(
            Triple("com.tw.bt", null, "Unknown"),
            Triple("com.spotify.music", PlaybackState.STATE_PAUSED, "Lagu Favorit"),
        )
        assertEquals(1, MediaSessionRepository.selectPrimaryIndexWithMetadata(sessions))

        val onlyStub = listOf(Triple("com.tw.bt", null, "Unknown"))
        assertEquals(-1, MediaSessionRepository.selectPrimaryIndexWithMetadata(onlyStub))
    }
}
