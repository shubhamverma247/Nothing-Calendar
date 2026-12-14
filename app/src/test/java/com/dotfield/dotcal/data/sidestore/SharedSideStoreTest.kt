package com.dotfield.dotcal.data.sidestore

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class SharedSideStoreTest {
    @Test
    fun separateInstancesObserveEachOthersWrites() = runBlocking {
        val file = File.createTempFile("dotcal-side-store-shared", ".json")
        file.deleteOnExit()
        val first = SharedSideStore(file)
        val second = SharedSideStore(file)

        first.write("task_completion", "first", "1")
        assertEquals("1", second.read("task_completion", "first"))
        first.write("task_completion", "second", "2")

        assertEquals("2", second.read("task_completion", "second"))
    }

    @Test
    fun writeReadAndRemoveGhostNamespaceEntry() = runBlocking {
        val file = File.createTempFile("dotcal-side-store", ".json")
        file.deleteOnExit()
        val store = SharedSideStore(file)

        store.write("ghost_flags", "event-1", "1")

        assertEquals("1", store.read("ghost_flags", "event-1"))
        assertEquals(mapOf("event-1" to "1"), store.readNamespace("ghost_flags"))

        store.remove("ghost_flags", "event-1")

        assertNull(store.read("ghost_flags", "event-1"))
        assertEquals(emptyMap<String, String>(), store.readNamespace("ghost_flags"))
    }

    @Test
    fun ghostFlagSurvivesStoreReload() = runBlocking {
        val file = File.createTempFile("dotcal-side-store-reload", ".json")
        file.deleteOnExit()

        SharedSideStore(file).write("ghost_flags", "event-2", "1")

        assertEquals("1", SharedSideStore(file).read("ghost_flags", "event-2"))
    }

    @Test
    fun removeMatchingDeletesOnlySelectedNamespaceKeys() = runBlocking {
        val file = File.createTempFile("dotcal-side-store-remove-matching", ".json")
        file.deleteOnExit()
        val store = SharedSideStore(file)
        store.write("task_completion", "daily::occurrence::1", "10")
        store.write("task_completion", "daily::occurrence::2", "20")
        store.write("task_completion", "other::occurrence::1", "30")
        store.write("other_namespace", "daily::occurrence::1", "keep")

        store.removeMatching("task_completion") { it.startsWith("daily::occurrence::") }

        assertEquals(mapOf("other::occurrence::1" to "30"), store.readNamespace("task_completion"))
        assertEquals("keep", store.read("other_namespace", "daily::occurrence::1"))
    }

    @Test
    fun providerMeetingMetadataUsesDedicatedNamespace() = runBlocking {
        val file = File.createTempFile("dotcal-side-store-meeting", ".json")
        file.deleteOnExit()
        val store = SharedSideStore(file)
        val metadata = """{"organizer":"lead@example.com"}"""

        store.write(EventSideStoreNamespaces.ProviderMeetingMetadata, "event-3", metadata)

        assertEquals(metadata, SharedSideStore(file).read(EventSideStoreNamespaces.ProviderMeetingMetadata, "event-3"))
    }
}
