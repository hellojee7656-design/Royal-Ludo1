package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.AiDifficulty
import com.example.multiplayer.LocalRoomLobbyRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Royal Ludo`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Royal Ludo", appName)
    }

    @Test
    fun `room lobby creates and joins 6 character codes`() = runTest {
        val repo = LocalRoomLobbyRepository()
        val room = repo.createRoom("Alice", 4, AiDifficulty.HARD)
        assertEquals(6, room.code.length)
        assertEquals(4, room.participants.size)

        val joinResult = repo.joinRoom(room.code, "Bob")
        assertTrue(joinResult.isSuccess)
        val joined = joinResult.getOrThrow()
        assertTrue(joined.participants.any { it.displayName == "Bob" && !it.isAi })
    }
}
