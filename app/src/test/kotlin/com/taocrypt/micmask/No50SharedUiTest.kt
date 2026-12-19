package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.LangDstRow1
import com.taocrypt.micmask.ui2.LangDstRow2
import com.taocrypt.micmask.ui2.LangSrcExtra
import org.junit.Assert.assertEquals
import org.junit.Test

/** No. 50 frente B: conversiones flotantes y listas compartidas, valores exactos. */
class No50SharedUiTest {
    @Test fun floatDpTruncatesLikeLiveFloat() {
        assertEquals(23, floatDp(2.625f, 9)) // 9*2.625=23.625 truncado
    }

    @Test fun floatDpRoundsHalfLikeLinkOverlay() {
        assertEquals(24, floatDp(2.625f, 9, roundHalf = true))
        assertEquals(58 * 3, floatDp(3f, 58))
        assertEquals(58 * 3, floatDp(3f, 58, roundHalf = true))
    }

    @Test fun langRowsKeepOrder() {
        assertEquals(listOf("pt", "fr", "de", "it", "ja", "zh"), LangSrcExtra)
        assertEquals(listOf("es", "en", "pt", "fr"), LangDstRow1)
        assertEquals(listOf("de", "it", "ja", "zh"), LangDstRow2)
    }
}
