package com.taocrypt.micmask
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.*
import org.junit.Test
class WhatsNewTest {
    @Test fun freshInstallShows() = assertTrue(WhatsNew.shouldShow(0, 225))
    @Test fun updateShowsOnce() { assertTrue(WhatsNew.shouldShow(224, 225)); assertFalse(WhatsNew.shouldShow(225, 225)) }
    @Test fun downgradeDoesNotShow() = assertFalse(WhatsNew.shouldShow(226, 225))
}
