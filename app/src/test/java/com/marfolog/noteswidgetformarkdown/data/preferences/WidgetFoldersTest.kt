package com.marfolog.noteswidgetformarkdown.data.preferences

import com.marfolog.noteswidgetformarkdown.util.InMemoryKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetFoldersTest {

    private val store = InMemoryKeyValueStore()
    private val folders = WidgetFolders(store)

    private val appFolder = "content://com.android.externalstorage.documents/tree/primary%3ANotes"
    private val workFolder = "content://com.android.externalstorage.documents/tree/primary%3AWork"
    private val homeFolder = "content://com.android.externalstorage.documents/tree/primary%3AHome"

    @Test
    fun `a widget nobody gave a folder has none, and nothing was written`() {
        assertNull(folders.folderOf(11))
        assertNull(folders.fastTargetOf(11))
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a folder is kept per widget`() {
        assertTrue(folders.setFolder(11, workFolder, appFolder))
        assertTrue(folders.setFolder(12, homeFolder, appFolder))
        assertEquals(workFolder, folders.folderOf(11))
        assertEquals(homeFolder, folders.folderOf(12))
        assertNull(folders.folderOf(13))
    }

    @Test
    fun `picking the app's own folder keeps nothing and the widget stays shared`() {
        assertFalse(folders.setFolder(11, appFolder, appFolder))
        assertNull(folders.folderOf(11))
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `picking the app's folder again takes an own folder back`() {
        folders.setFolder(11, workFolder, appFolder)
        assertFalse(folders.setFolder(11, appFolder, appFolder))
        assertNull(folders.folderOf(11))
    }

    @Test
    fun `the same folder written another way is still the app's`() {
        val decoded = "content://com.android.externalstorage.documents/tree/primary:Notes"
        assertFalse(folders.setFolder(11, decoded, appFolder))
        assertTrue(sameFolder(decoded, appFolder))
        assertTrue(sameFolder("$appFolder/", appFolder))
        assertFalse(sameFolder(workFolder, appFolder))
        assertFalse(sameFolder(null, appFolder))
    }

    @Test
    fun `a blank pick is never kept`() {
        assertFalse(folders.setFolder(11, "", appFolder))
        assertNull(ownFolderToStore(" ", appFolder))
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `clearing a widget drops its folder and its fast note target and says what it dropped`() {
        folders.setFolder(11, workFolder, appFolder)
        folders.setFastTarget(11, "$workFolder/document/Quick.md")
        assertEquals(workFolder, folders.clear(11))
        assertNull(folders.folderOf(11))
        assertNull(folders.fastTargetOf(11))
        assertNull(folders.clear(11))
    }

    @Test
    fun `changing the folder drops the target that lived in the old one`() {
        folders.setFolder(11, workFolder, appFolder)
        folders.setFastTarget(11, "$workFolder/document/Quick.md")
        folders.setFolder(11, homeFolder, appFolder)
        assertNull(folders.fastTargetOf(11))
    }

    @Test
    fun `choosing the same own folder again keeps its target`() {
        folders.setFolder(11, workFolder, appFolder)
        folders.setFastTarget(11, "$workFolder/document/Quick.md")
        folders.setFolder(11, workFolder, appFolder)
        assertEquals("$workFolder/document/Quick.md", folders.fastTargetOf(11))
    }

    @Test
    fun `all lists the widgets with an own folder and ignores other keys`() {
        folders.setFolder(11, workFolder, appFolder)
        folders.setFolder(12, homeFolder, appFolder)
        folders.setFastTarget(12, "x")
        store.putString("notes_uri", appFolder)
        store.putString("widget_folder_oops", workFolder)
        assertEquals(mapOf(11 to workFolder, 12 to homeFolder), folders.all())
    }

    @Test
    fun `deleted widgets lose their entries and the dropped folders come back once each`() {
        folders.setFolder(11, workFolder, appFolder)
        folders.setFolder(12, workFolder, appFolder)
        folders.setFolder(13, homeFolder, appFolder)
        folders.setFastTarget(11, "t")
        val dropped = folders.clearAll(listOf(11, 12, 99))
        assertEquals(listOf(workFolder), dropped)
        assertEquals(mapOf(13 to homeFolder), folders.all())
        assertNull(folders.fastTargetOf(11))
    }

    // Backward compatibility: a phone that only ever had the global keys.
    @Test
    fun `a store with only the old global keys resolves every widget to the app's folder and fast target`() {
        store.putString("notes_uri", appFolder)
        store.putString("fast_note_target_uri", "$appFolder/document/Quick.md")
        listOf(1, 2, 3).forEach { id ->
            val folder = resolveWidgetFolder(folders.folderOf(id), store.getString("notes_uri"), store.getString("vault_uri"))
            assertEquals(appFolder, folder.uri)
            assertFalse(folder.isOwn)
            assertEquals("$appFolder/document/Quick.md", fastTargetFor(id, folders, store.getString("fast_note_target_uri")))
        }
        assertEquals(2, store.values.size)
    }

    @Test
    fun `without a notes folder the vault root is read, as before`() {
        val folder = resolveWidgetFolder(null, null, appFolder)
        assertEquals(appFolder, folder.uri)
        assertFalse(folder.isOwn)
        assertNull(resolveWidgetFolder(null, null, null).uri)
    }

    @Test
    fun `an own folder wins over the app's and never falls back to it`() {
        val folder = resolveWidgetFolder(workFolder, appFolder, appFolder)
        assertEquals(workFolder, folder.uri)
        assertTrue(folder.isOwn)
    }

    @Test
    fun `a widget with an own folder has its own fast target or none, never the global one`() {
        folders.setFolder(11, workFolder, appFolder)
        assertNull(fastTargetFor(11, folders, "global"))
        folders.setFastTarget(11, "own")
        assertEquals("own", fastTargetFor(11, folders, "global"))
        assertEquals("global", fastTargetFor(12, folders, "global"))
    }

    @Test
    fun `a launch picks its fast target by widget and folder, never crossing into the app's`() {
        // No widget id: the app's target.
        assertEquals("global", fastTargetForLaunch(null, hasOwnFolder = false, widgetTarget = null, globalTarget = "global"))
        // A widget on the app's folder: the app's target, whatever stale value a widget key might hold.
        assertEquals("global", fastTargetForLaunch(11, hasOwnFolder = false, widgetTarget = null, globalTarget = "global"))
        assertEquals("global", fastTargetForLaunch(11, hasOwnFolder = false, widgetTarget = "stale", globalTarget = "global"))
        // Its own folder with a target of its own: that one.
        assertEquals("own", fastTargetForLaunch(11, hasOwnFolder = true, widgetTarget = "own", globalTarget = "global"))
        // Its own folder and none yet: null so the screen asks, never the global one.
        assertNull(fastTargetForLaunch(11, hasOwnFolder = true, widgetTarget = null, globalTarget = "global"))
        assertNull(fastTargetForLaunch(11, hasOwnFolder = true, widgetTarget = null, globalTarget = null))
        // Nothing anywhere stays nothing.
        assertNull(fastTargetForLaunch(null, hasOwnFolder = false, widgetTarget = null, globalTarget = null))
    }

    @Test
    fun `an unreadable id is no widget`() {
        assertNull(validWidgetId(0))
        assertNull(validWidgetId(-1))
        assertEquals(7, validWidgetId(7))
    }

    @Test
    fun `access is still in use while the app or another widget reads the folder`() {
        assertTrue(isFolderStillInUse(workFolder, listOf(appFolder, workFolder)))
        assertTrue(isFolderStillInUse(workFolder, listOf(null, "content://com.android.externalstorage.documents/tree/primary:Work")))
        assertFalse(isFolderStillInUse(workFolder, listOf(appFolder, homeFolder, null)))
        assertFalse(isFolderStillInUse(workFolder, emptyList()))
    }

    @Test
    fun `the watcher looks at the app's folder first and each widget folder once`() {
        val watched = foldersToWatch(appFolder, listOf(workFolder, workFolder, appFolder, homeFolder))
        assertEquals(listOf(appFolder, homeFolder, workFolder), watched)
    }

    @Test
    fun `the watcher without an app folder still watches the widgets`() {
        assertEquals(listOf(workFolder), foldersToWatch(null, listOf(workFolder)))
        assertEquals(emptyList<String>(), foldersToWatch(null, emptyList()))
    }

    @Test
    fun `the watcher never looks at more folders than the limit and keeps the app's`() {
        val many = (1..20).map { "content://x/tree/primary%3AF$it" }
        val watched = foldersToWatch(appFolder, many, max = 4)
        assertEquals(4, watched.size)
        assertEquals(appFolder, watched.first())
    }

    @Test
    fun `with no widget folder the fingerprint is the app folder's alone, as before`() {
        assertEquals("3:100|", combineFingerprints(listOf("3:100|")))
        assertEquals("3:100|||5:200|", combineFingerprints(listOf("3:100|", "5:200|")))
    }
}
