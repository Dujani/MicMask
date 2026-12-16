package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFormatsTest {
    @Test fun oggNeedsAndroid10() {
        assertFalse(AudioFormats.oggSupported(28))
        assertTrue(AudioFormats.oggSupported(29))
        assertTrue(AudioFormats.oggSupported(36))
    }

    @Test fun mimeAndExtension() {
        assertEquals("audio/wav", AudioFormats.mime("wav"))
        assertEquals("audio/mp4", AudioFormats.mime("m4a"))
        assertEquals("audio/ogg", AudioFormats.mime("ogg"))
        assertEquals("ogg", AudioFormats.extension("OGG"))
        assertEquals("wav", AudioFormats.extension("flac"))
    }
}
