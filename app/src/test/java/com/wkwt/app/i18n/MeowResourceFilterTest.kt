package com.wkwt.app.i18n

import com.wkwt.app.R
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MeowResourceFilterTest {
    @Test
    fun acceptsOnlyWkwtResourcePackageIds() {
        assertTrue(MeowResourceFilter.isWkwtResource(R.string.settings_title))
        assertFalse(MeowResourceFilter.isWkwtResource(0x7f010001))
        assertFalse(MeowResourceFilter.isWkwtResource(android.R.string.ok))
    }
}
