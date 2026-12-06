package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** Synthetic data only; no Quran verses or user databases. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class StrictDatasetImportRegressionTest {
    private class IsolatedContext(base: Context, private val file: File) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return file
        }
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?, handler: DatabaseErrorHandler?): SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path, factory,
                SQLiteDatabase.CREATE_IF_NECESSARY, handler)
    }

    private fun json(extra: String = "", bad: String = ""): ByteArray {
        val records = (1..114).joinToString(",") { surah ->
            if (surah == 1 && bad.isNotEmpty()) bad
            else """{"surah":$surah,"ayah":1,"text":"TEST_ONLY","juz":null}"""
        }
        return """{"riwayah":"HAFS","ayahs":[$records]$extra}""".toByteArray(Charsets.UTF_8)
    }
    private fun manifest(raw: ByteArray) = QuranDatasetManifest(
        QuranRiwayah.HAFS, "TEST_ONLY", "0",
        MessageDigest.getInstance("SHA-256").digest(raw)
            .joinToString("") { "%02x".format(it) }, "test://dataset"
    )

    private inline fun withDb(block: (QuranLocalDatabase) -> Unit) {
        val base = RuntimeEnvironment.getApplication()
        val directory = File(base.cacheDir, "strict-import-${UUID.randomUUID()}")
        check(directory.mkdirs())
        try {
            val db = QuranLocalDatabase(IsolatedContext(base, File(directory, "almishkat_quran.db")))
            try {
                block(db)
            } finally {
                db.close()
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun snapshot(db: QuranLocalDatabase): Map<String, List<List<String?>>> =
        listOf("quran_ayah_hafs", "quran_ayah_warsh", "quran_dataset_manifest").associateWith { table ->
            db.readableDatabase.rawQuery("SELECT * FROM $table ORDER BY rowid", null).use { cursor ->
                val rows = mutableListOf<List<String?>>()
                while (cursor.moveToNext()) {
                    rows.add((0 until cursor.columnCount).map { column ->
                        if (cursor.isNull(column)) null else cursor.getString(column)
                    })
                }
                rows
            }
        }

    @Test fun nullableJuzImportsAsNull() = withDb { db ->
        val raw = json()
        assertEquals(114, db.importVerifiedDataset(raw, manifest(raw)).importedAyahs)
        assertNull(db.getAyah(QuranRiwayah.HAFS, 1, 1)!!.juzNumber)
    }

    @Test fun explicitNullTextRejectsWithoutOverwritingExistingData() = withDb { db ->
        val valid = json()
        db.importVerifiedDataset(valid, manifest(valid))
        val before = snapshot(db)
        val invalid = json(bad = """{"surah":1,"ayah":1,"text":null,"juz":null}""")
        assertThrows(QuranDatasetException::class.java) {
            db.importVerifiedDataset(invalid, manifest(invalid))
        }
        assertEquals(before, snapshot(db))
    }

    @Test fun explicitNullSurahRejectsAsDatasetException() = withDb { db ->
        val original = json()
        db.importVerifiedDataset(original, manifest(original))
        val before = snapshot(db)
        val invalid = json(bad = """{"surah":null,"ayah":1,"text":"TEST_ONLY"}""")
        assertThrows(QuranDatasetException::class.java) {
            db.importVerifiedDataset(invalid, manifest(invalid))
        }
        assertEquals(before, snapshot(db))
    }

    @Test fun sqlFailureDuringReplacementRollsBackEveryQuranAndManifestRow() = withDb { db ->
        val original = json()
        db.importVerifiedDataset(original, manifest(original))
        val before = snapshot(db)

        // Force a database-level failure only after replacement has deleted old Hafs rows
        // and inserted the first new row. This exercises the transaction rollback path,
        // not only parser/validator rejection before the transaction begins.
        db.writableDatabase.execSQL("""
            CREATE TRIGGER fail_test_import BEFORE INSERT ON quran_ayah_hafs
            WHEN NEW.surah_no = 2
            BEGIN
                SELECT RAISE(ABORT, 'TEST_ONLY forced insert failure');
            END
        """.trimIndent())

        val replacement = json()
        assertThrows(RuntimeException::class.java) {
            db.importVerifiedDataset(replacement, manifest(replacement))
        }
        assertEquals("all Quran rows and dataset metadata must survive a mid-transaction failure",
            before, snapshot(db))
    }

    @Test fun missingAyahsRejectsAsDatasetException() = withDb { db ->
        val original = json()
        db.importVerifiedDataset(original, manifest(original))
        val before = snapshot(db)
        val invalid = """{"riwayah":"HAFS"}""".toByteArray(Charsets.UTF_8)
        assertThrows(QuranDatasetException::class.java) {
            db.importVerifiedDataset(invalid, manifest(invalid))
        }
        assertEquals(before, snapshot(db))
    }

    @Test fun malformedUtf8RejectsAsDatasetException() = withDb { db ->
        val original = json()
        db.importVerifiedDataset(original, manifest(original))
        val before = snapshot(db)
        val valid = json()
        val invalid = valid + byteArrayOf(0xC3.toByte(), 0x28)
        assertThrows(QuranDatasetException::class.java) {
            db.importVerifiedDataset(invalid, manifest(invalid))
        }
        assertEquals(before, snapshot(db))
    }
}
