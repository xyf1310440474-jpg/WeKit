package com.wkwt.app.dextest

import com.wkwt.app.dex.cache.GeneratedMethodHashes
import com.wkwt.app.features.core.BaseFeature
import com.wkwt.app.features.core.DexResolutionTestRegistry
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DexResolutionRegistryTest {
    @Test
    fun registryContainsOnlyLazyResolverMetadata() {
        val entries = DexResolutionTestRegistry.ITEMS
        assertTrue(entries.isNotEmpty())
        assertEquals(entries.size, entries.map { it.className }.distinct().size)
        assertTrue(entries.any { it.className.endsWith("DisableTypingStatusUploading") })
        assertFalse(entries.any { it.className.endsWith("MomentsEditorBackOptimization") })

        entries.forEach { entry ->
            val type = Class.forName(entry.className, false, javaClass.classLoader)
            assertTrue(BaseFeature::class.java.isAssignableFrom(type))
        }
    }

    @Test
    fun pathBackedFeaturesCanInitializeOnDesktop() {
        listOf(
                "com.wkwt.app.features.items.beautify.Themes",
                "com.wkwt.app.features.items.scripting_java.JavaScriptingHook",
                "com.wkwt.app.features.items.contacts.CustomLocalFriendAvatars",
            )
            .forEach { className ->
                assertDoesNotThrow {
                    Class.forName(className, true, javaClass.classLoader)
                }
            }
    }

    @Test
    fun registryMatchesFeaturesWithSourceHashes() {
        val features =
            DexResolutionTestRegistry.ITEMS.map { entry ->
                val type = Class.forName(entry.className, true, javaClass.classLoader)
                type.getField("INSTANCE").get(null) as BaseFeature
            }

        assertTrue(features.all { it.hasDexDelegates })
        assertEquals(GeneratedMethodHashes.HASHES.keys, features.map { it.technicalId }.toSet())
    }
}
