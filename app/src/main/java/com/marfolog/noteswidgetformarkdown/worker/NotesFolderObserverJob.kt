package com.marfolog.noteswidgetformarkdown.worker

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.marfolog.noteswidgetformarkdown.data.preferences.ExtraNotesStore
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolders
import com.marfolog.noteswidgetformarkdown.data.preferences.combineFingerprints
import com.marfolog.noteswidgetformarkdown.data.preferences.foldersToWatch
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.presentation.widget.NotesWidget
import com.marfolog.noteswidgetformarkdown.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Refreshes the widget as soon as the notes folder changes.
 *
 * Waiting for the 15-minute WorkManager cycle or a screen unlock means a note created in
 * Obsidian (or pulled by a sync client) shows up minutes late. JobScheduler content triggers
 * watch the SAF folder itself and start the app process when the provider reports a change.
 *
 * Content-trigger jobs are one-shot, so every run re-arms the next one.
 */
class NotesFolderObserverJob : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStartJob(params: JobParameters): Boolean {
        AppLog.d(AREA, "onStartJob fired at ${System.currentTimeMillis()}")
        // Re-arm first, not after the work: content-trigger jobs are one-shot, so if the
        // process dies mid-refresh (or the next trigger event races this one) with the
        // re-arm still at the end, the folder goes unwatched until something else calls
        // schedule() again — the "Job didn't exist in JobStore" warnings this leaves behind
        // are the symptom, not the cause.
        schedule(applicationContext)
        scope.launch {
            runCatching {
                val changed = notesChangedSinceLastRun(applicationContext)
                AppLog.d(AREA, "notesChangedSinceLastRun=$changed")
                if (changed) {
                    NotesWidget.updateAll(applicationContext)
                }
            }.onFailure { AppLog.w(AREA, "Refresh on folder change failed", it) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        AppLog.d(AREA, "onDestroy — process is going away")
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        private const val AREA = "Observer"
        private const val JOB_ID = 4711

        /** Coalesce bursts — a sync client writing ten files should cause one refresh. */
        private const val UPDATE_DELAY_MILLIS = 2_000L
        private const val MAX_DELAY_MILLIS = 10_000L
        private const val KEY_FOLDER_FINGERPRINT = "notes_folder_fingerprint"

        /**
         * The MediaStore trigger fires for any file on the device, so check whether *our* notes
         * actually moved before redrawing. Listing a handful of files is far cheaper than a
         * needless widget update on every photo taken.
         */
        private fun notesChangedSinceLastRun(context: Context): Boolean {
            val prefs = context.getSharedPreferences(
                SetupActivity.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val folders = watchedFolders(context, prefs)
            if (folders.isEmpty()) return false

            val fingerprint = runCatching {
                val listings = folders.mapIndexed { index, folderUri ->
                    // A widget's folder can have lost its access; that must not make every file change
                    // on the device refresh the widgets, so it only counts as unreadable.
                    val folder = (if (index == 0) {
                        DocumentFile.fromTreeUri(context, Uri.parse(folderUri)) ?: return@runCatching null
                    } else {
                        runCatching { DocumentFile.fromTreeUri(context, Uri.parse(folderUri)) }.getOrNull()
                    }) ?: return@mapIndexed "unreadable"
                    val files = if (index == 0) {
                        folder.listFiles()
                    } else {
                        runCatching { folder.listFiles() }.getOrNull() ?: return@mapIndexed "unreadable"
                    }
                    val markdown = files
                        .filter { it.isFile && it.name?.endsWith(".md", ignoreCase = true) == true }
                    val newest = markdown.maxOfOrNull { it.lastModified() } ?: 0L
                    // Extra notes sit outside the folder, so the listing never sees them change. The
                    // MediaStore trigger does fire for them; without their own times in the
                    // fingerprint that event would be thrown away as "nothing new". They belong to
                    // the app's folder, the first one.
                    val extras = if (index == 0) {
                        ExtraNotesStore(context).getAll().joinToString(",") { fileUri ->
                            runCatching {
                                DocumentFile.fromSingleUri(context, Uri.parse(fileUri))?.lastModified() ?: 0L
                            }.getOrDefault(0L).toString()
                        }
                    } else {
                        ""
                    }
                    "${markdown.size}:$newest|$extras"
                }
                combineFingerprints(listings)
            }.getOrNull() ?: run {
                AppLog.d(AREA, "Fingerprint check failed, assuming changed")
                return true
            }

            val previous = prefs.getString(KEY_FOLDER_FINGERPRINT, null)
            AppLog.d(AREA, "Fingerprint now=$fingerprint previous=$previous")
            if (fingerprint == previous) {
                return false
            }
            prefs.edit().putString(KEY_FOLDER_FINGERPRINT, fingerprint).apply()
            return true
        }

        /** The app's folder and every widget's own, see [foldersToWatch]. */
        private fun watchedFolders(context: Context, prefs: SharedPreferences): List<String> = foldersToWatch(
            prefs.getString(SetupActivity.KEY_NOTES_URI, null)
                ?: prefs.getString(SetupActivity.KEY_VAULT_URI, null),
            WidgetFolders(context).all().values
        )

        fun schedule(context: Context) {
            val prefs = context.getSharedPreferences(
                SetupActivity.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val folders = watchedFolders(context, prefs)
            if (folders.isEmpty()) return

            val childrenUris = folders.mapNotNull { folderUri ->
                runCatching {
                    val treeUri = Uri.parse(folderUri)
                    DocumentsContract.buildChildDocumentsUriUsingTree(
                        treeUri,
                        DocumentsContract.getTreeDocumentId(treeUri)
                    )
                }.onFailure { AppLog.w(AREA, "Could not build observation URI for a watched folder", it) }.getOrNull()
            }
            if (childrenUris.isEmpty()) return

            val builder = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, NotesFolderObserverJob::class.java)
            )
            childrenUris.forEach { childrenUri ->
                builder.addTriggerContentUri(
                    JobInfo.TriggerContentUri(
                        childrenUri,
                        JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS
                    )
                )
            }
            val job = builder
                // Apps with all-files access (Obsidian, sync clients) write straight to the
                // filesystem, which the documents provider does not report. MediaStore does
                // see those writes, so it is the trigger that actually fires in practice.
                .addTriggerContentUri(
                    JobInfo.TriggerContentUri(
                        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL),
                        JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS
                    )
                )
                .setTriggerContentUpdateDelay(UPDATE_DELAY_MILLIS)
                .setTriggerContentMaxDelay(MAX_DELAY_MILLIS)
                .build()

            runCatching {
                val result = context.getSystemService(JobScheduler::class.java)?.schedule(job)
                AppLog.d(AREA, "schedule() result=$result at ${System.currentTimeMillis()}")
            }.onFailure { AppLog.w(AREA, "Could not schedule folder observer", it) }
        }
    }
}
