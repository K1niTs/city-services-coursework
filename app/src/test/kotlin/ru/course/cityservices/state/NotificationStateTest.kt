package ru.course.cityservices.state

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.model.NotificationItem
import kotlin.time.Clock

class NotificationStateTest {
    private val state = AppState()

    @After
    fun clearState() {
        state.reset()
    }

    @Test
    fun `marking one notification read leaves the others unread`() {
        val first = NotificationItem(1L, 10L, "First", Clock.System.now())
        val second = NotificationItem(2L, 20L, "Second", Clock.System.now())
        state.notifications.addAll(listOf(first, second))

        state.markNotificationRead(1L)

        assertTrue(state.notifications[0].isRead)
        assertFalse(state.notifications[1].isRead)
        assertFalse(first.isRead)
        assertEquals(1, state.notifications.count { !it.isRead })
    }

    @Test
    fun `unknown notification does not change the list`() {
        val item = NotificationItem(1L, 10L, "First", Clock.System.now())
        state.notifications.add(item)

        state.markNotificationRead(99L)

        assertEquals(listOf(item), state.notifications.toList())
    }

    @Test
    fun `separate app state instances do not share notifications`() {
        val otherState = AppState()
        state.notifications.add(NotificationItem(1L, 10L, "First", Clock.System.now()))

        assertTrue(otherState.notifications.isEmpty())
        assertEquals(1, state.notifications.size)
    }
}
