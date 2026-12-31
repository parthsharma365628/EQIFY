package com.liteplane.eqify

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Automatic backup (FEATURES_BATCH17_PLAN.md C): pure rules. */
object AutoBackupRules {
    const val INTERVAL_MS = 7L * 24 * 60 * 60 * 1000
    const val KEEP = 5

    /** The provider adds " (1)" when a name is taken, so an older file is never overwritten. */
    private val NAME = Regex("""EQify-auto-backup-(\d{4}-\d{2}-\d{2})(?: ?\((\d{1,4})\))?\.json""")

    fun fileName(dateIso: String) = "EQify-auto-backup-$dateIso.json"

    fun isDue(nowMs: Long, lastMs: Long): Boolean =
        lastMs <= 0L || nowMs < lastMs || nowMs - lastMs >= INTERVAL_MS

    /** Automatic backups past the newest [KEEP]. Any other file in the folder is never returned. */
    fun toDelete(names: List<String>): List<String> = names
        .mapNotNull { n -> NAME.matchEntire(n)?.let { Triple(n, it.groupValues[1], it.groupValues[2].toIntOrNull() ?: 0) } }
        .sortedWith(compareByDescending<Triple<String, String, Int>> { it.second }.thenByDescending { it.third })
        .drop(KEEP).map { it.first }
}

/** What Settings shows. [folder] is null while automatic backup is off. */
data class AutoBackupState(val folder: String? = null, val lastAt: Long = 0L, val failed: Boolean = false)

/** Writes the weekly backup into the folder the user picked. Runs when EQify is opened. */
object AutoBackup {
    private val lock = Mutex()
    private const val FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    suspend fun turnOn(app: EqifyApplication, folder: Uri) {
        val old = app.repository.autoBackup.first().folder
        // Refused by a few file apps; the first backup then fails and Settings says so.
        runCatching { app.contentResolver.takePersistableUriPermission(folder, FLAGS) }
        app.repository.setAutoBackup(AutoBackupState(folder.toString()))
        if (old != null && old != folder.toString()) release(app, old)
        runIfDue(app)
    }

    suspend fun turnOff(app: EqifyApplication) {
        val old = app.repository.autoBackup.first().folder
        app.repository.setAutoBackup(AutoBackupState())
        if (old != null) release(app, old)
    }

    private fun release(context: Context, folder: String) {
        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(folder), FLAGS) }
    }

    suspend fun runIfDue(app: EqifyApplication, now: Long = System.currentTimeMillis()) = lock.withLock {
        val state = app.repository.autoBackup.first()
        val folder = state.folder ?: return@withLock
        if (!AutoBackupRules.isDue(now, state.lastAt)) return@withLock
        val ok = try {
            // A backup without the unreadable corrections could push out a good one.
            check(app.customEqProfiles.loadError.value == null) { "Imported corrections could not be read" }
            val json = BackupCodec.build(app.currentBackupData(), BuildConfig.VERSION_NAME, now)
            withContext(Dispatchers.IO) { write(app, Uri.parse(folder), json) }
            true
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Log.w("AutoBackup", "Automatic backup failed: ${e.javaClass.simpleName}"); false }
        app.repository.finishAutoBackup(folder, if (ok) now else null)
    }

    private fun write(context: Context, tree: Uri, json: String) {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val file = DocumentsContract.createDocument(resolver,
            DocumentsContract.buildDocumentUriUsingTree(tree, rootId), "application/json",
            AutoBackupRules.fileName(LocalDate.now().toString())) ?: error("No file created")
        try {
            (resolver.openOutputStream(file, "w") ?: error("No stream")).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, file) } // no half-written backup
            throw e
        }
        // Tidying up is optional: the new backup is already safe.
        runCatching {
            val ids = linkedMapOf<String, String>()
            resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId),
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null)?.use { c -> while (c.moveToNext()) ids[c.getString(1)] = c.getString(0) }
            AutoBackupRules.toDelete(ids.keys.toList()).forEach {
                DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, ids.getValue(it)))
            }
        }
    }
}
