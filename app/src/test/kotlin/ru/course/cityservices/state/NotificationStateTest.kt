package ru.course.cityservices.state

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.model.NotificationItem
import kotlin.time.Clock

class NotificationStateTest {

    @After
    fun clearState() {
        AppState.reset()
    }

    @Test
    fun `marking one notification read leaves the others unread`() {
        val first = NotificationItem(1L, 10L, "First", Clock.System.now())
        val second = NotificationItem(2L, 20L, "Second", Clock.System.now())
        AppState.notifications.addAll(listOf(first, second))

        AppState.markNotificationRead(1L)

        assertTrue(AppState.notifications[0].isRead)
        assertFalse(AppState.notifications[1].isRead)
        assertFalse(first.isRead)
        assertEquals(1, AppState.notifications.count { !it.isRead })
    }

    @Test
    fun `unknown notification does not change the list`() {
        val item = NotificationItem(1L, 10L, "First", Clock.System.now())
        AppState.notifications.add(item)

        AppState.markNotificationRead(99L)

        assertEquals(listOf(item), AppState.notifications.toList())
    }
}
