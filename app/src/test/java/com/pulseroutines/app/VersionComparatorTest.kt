package com.pulseroutines.app

import com.pulseroutines.app.engine.VersionComparator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun comparesSemanticVersionTagsCorrectly() {
        assertTrue(VersionComparator.isNewer("2.1.0", "v3.0.0"))
        assertTrue(VersionComparator.isNewer("3.0.0", "v3.0.1"))
        assertTrue(VersionComparator.isNewer("3.2.0", "v3.10.0"))
        assertFalse(VersionComparator.isNewer("3.0.0", "v3.0.0"))
        assertFalse(VersionComparator.isNewer("3.1.0", "v3.0.9"))
    }
}
