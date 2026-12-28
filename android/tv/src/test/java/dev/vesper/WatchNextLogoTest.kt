package dev.vesper

import dev.vesper.core.R

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WatchNextLogoTest {
    @Test
    fun logoResourceIsReferencedAndResolvesToDrawableUri() {
        assertEquals(R.drawable.logo_transparent, WatchNext.LOGO_RES)
        assertNotEquals(0, WatchNext.LOGO_RES)
        assertEquals(
            "android.resource://dev.vesper/drawable/logo_transparent",
            WatchNext.logoUri("dev.vesper")
        )
    }
}
