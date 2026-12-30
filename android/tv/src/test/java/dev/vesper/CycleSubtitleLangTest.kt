package dev.vesper

import org.junit.Assert.assertEquals
import org.junit.Test

class CycleSubtitleLangTest {
    @Test fun staysOnActiveExternalKoreanEvenWhenDefaultIsEnglish() {
        assertEquals(
            "ko",
            resolveCycleSubtitleLang(
                hasExternalSub = true,
                chosenExternalLang = "kor",
                activeEmbeddedLang = "eng",
                selectedAddonLangCode = null,
                wantSub = "eng",
                defaultLang = "eng",
            ),
        )
    }

    @Test fun staysOnActiveEmbeddedKoreanWhenNoExternalSub() {
        assertEquals(
            "ko",
            resolveCycleSubtitleLang(
                hasExternalSub = false,
                chosenExternalLang = null,
                activeEmbeddedLang = "kor",
                selectedAddonLangCode = null,
                wantSub = "eng",
                defaultLang = "eng",
            ),
        )
    }
}
