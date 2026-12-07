package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

/**
 * M1-FIX-01: literal sqlite_master parity, using the production SQLiteOpenHelper.
 * v1-v9 SQL is RECONSTRUCTED; v10 is DERIVED, not an original user database.
 * These tests never access app user data and never modify production/fixtures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseSqliteMasterParityTest {
    private val dbName = "almishkat_quran.db"

    private class IsolatedContext(base: Context, private val file: File) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return file
        }
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?): SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path, factory,
                SQLiteDatabase.CREATE_IF_NECESSARY, errorHandler)
    }

    private data class SchemaRow(val type: String?, val name: String?,
        val table: String?, val sql: String?)

    // SQLite may rewrite equivalent CREATE TABLE DDL during ALTER TABLE / RENAME:
    // preserve raw sqlite_master evidence, but compare normalized SQL structure.
    private fun normalizeSchema(rows: List<SchemaRow>): List<SchemaRow> =
        rows.map { row ->
            val normalizedSql = row.sql
                ?.replace(Regex("(?i)CREATE TABLE\\s+\"([A-Za-z_][A-Za-z0-9_]*)\""), "CREATE TABLE $1")
                ?.replace(Regex("\\s+"), " ")
                ?.replace(Regex("\\s*,\\s*"), ", ")
                ?.replace(Regex("\\s+\\)"), ")")
                ?.replace(Regex("\\(\\s+"), "( ")
                ?.trim()
            row.copy(sql = normalizedSql)
        }.sortedWith(compareBy<SchemaRow> { it.type }.thenBy { it.name }
            .thenBy { it.table }.thenBy { it.sql })

    private fun readMaster(db: SQLiteDatabase): List<SchemaRow> =
        db.rawQuery(
            "SELECT type,name,tbl_name,sql FROM sqlite_master ORDER BY type,name,tbl_name,sql",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(SchemaRow(
                    if (c.isNull(0)) null else c.getString(0),
                    if (c.isNull(1)) null else c.getString(1),
                    if (c.isNull(2)) null else c.getString(2),
                    if (c.isNull(3)) null else c.getString(3)
                ))
            }
        }

    private fun json(rows: List<SchemaRow>): JSONArray = JSONArray().apply {
        rows.forEach { row ->
            put(JSONObject().apply {
                put("type", row.type ?: JSONObject.NULL)
                put("name", row.name ?: JSONObject.NULL)
                put("tbl_name", row.table ?: JSONObject.NULL)
                put("sql", row.sql ?: JSONObject.NULL)
            })
        }
    }

    private fun dump(file: File, rows: List<SchemaRow>) {
        file.parentFile!!.mkdirs()
        file.writeText(json(rows).toString(2), Charsets.UTF_8)
    }

    private fun assertHealthy(db: SQLiteDatabase) {
        db.rawQuery("PRAGMA integrity_check", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("ok", c.getString(0))
        }
        db.rawQuery("PRAGMA foreign_key_check", null).use { c ->
            assertEquals(0, c.count)
        }
    }

    private fun testVersion(version: Int) {
        val base = RuntimeEnvironment.getApplication()
        val work = File(base.cacheDir, "sqlite-master-v$version-${UUID.randomUUID()}")
        val upgradedFile = File(work, "upgraded/$dbName")
        val freshFile = File(work, "fresh/$dbName")
        val evidence = File("build/sqlite-master-parity/v${version.toString().padStart(2,'0')}/${org.robolectric.RuntimeEnvironment.getApiLevel()}")
        val result = File(evidence, "result.json")
        var upgradedHelper: QuranLocalDatabase? = null
        var freshHelper: QuranLocalDatabase? = null
        try {
            upgradedFile.parentFile!!.mkdirs()
            freshFile.parentFile!!.mkdirs()
            assertTrue(upgradedFile.canonicalPath != freshFile.canonicalPath)
            val fixture = javaClass.getResource("/db/v$version.sql")
                ?: error("Missing fixture v$version")
            SQLiteDatabase.openOrCreateDatabase(upgradedFile, null).use { db ->
                fixture.readText(Charsets.UTF_8).lineSequence()
                    .filterNot { it.trimStart().startsWith("--") }
                    .joinToString("\n").split(';').map(String::trim)
                    .filter(String::isNotEmpty).forEach(db::execSQL)
                assertEquals("Fixture input user_version", version, db.version)
                // Only tables present in every fixture; synthetic data, not Quran content.
                db.execSQL("INSERT INTO quran_ayah_hafs VALUES (1,1,'TEST_ONLY_HAFS',1,1)")
                db.execSQL("INSERT INTO quran_ayah_warsh VALUES (1,1,'TEST_ONLY_WARSH',1,1)")
                if (version in 4..9) {
                    db.execSQL("""
                        INSERT INTO audio_clip_selections
                        (clip_id,source_uri,start_ms,end_ms,created_at,updated_at)
                        VALUES ('TEST_CLIP','content://test/audio',100,200,300,400)
                    """.trimIndent())
                }
            }
            upgradedHelper = QuranLocalDatabase(IsolatedContext(base, upgradedFile))
            val upgradedDb = upgradedHelper.writableDatabase
            assertEquals(11, upgradedDb.version)
            val audioColumns = upgradedDb.rawQuery(
                "PRAGMA table_info(audio_clip_selections)", null
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(1)) }
            }
            assertEquals(
                listOf("clip_id", "source_uri", "start_ms", "end_ms", "project_id",
                    "riwayah", "surah_no", "ayah_no", "created_at", "updated_at"),
                audioColumns
            )
            if (version in 4..9) {
                upgradedDb.rawQuery(
                    """SELECT clip_id,source_uri,start_ms,end_ms,project_id,riwayah,
                       surah_no,ayah_no,created_at,updated_at
                       FROM audio_clip_selections WHERE clip_id='TEST_CLIP'""".trimIndent(),
                    null
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("TEST_CLIP", cursor.getString(0))
                    assertEquals("content://test/audio", cursor.getString(1))
                    assertEquals(100L, cursor.getLong(2))
                    assertEquals(200L, cursor.getLong(3))
                    assertTrue(cursor.isNull(4))
                    assertTrue(cursor.isNull(5))
                    assertTrue(cursor.isNull(6))
                    assertTrue(cursor.isNull(7))
                    assertEquals(300L, cursor.getLong(8))
                    assertEquals(400L, cursor.getLong(9))
                }
            }
            val upgraded = readMaster(upgradedDb)
            dump(File(evidence, "raw-upgraded.json"), upgraded)

            freshHelper = QuranLocalDatabase(IsolatedContext(base, freshFile))
            val freshDb = freshHelper.writableDatabase
            assertEquals(11, freshDb.version)
            val fresh = readMaster(freshDb)
            dump(File(evidence, "raw-fresh.json"), fresh)

            // Preserve raw evidence and multiplicity; compare normalized DDL because
            // SQLite may quote/reformat equivalent CREATE TABLE SQL after a table rename.
            val rawLeftOnly = upgraded.toMutableList()
            val rawRightOnly = fresh.toMutableList()
            for (row in upgraded) if (rawRightOnly.remove(row)) rawLeftOnly.remove(row)
            dump(File(evidence, "raw-only-upgraded.json"), rawLeftOnly)
            dump(File(evidence, "raw-only-fresh.json"), rawRightOnly)

            val normalizedUpgraded = normalizeSchema(upgraded)
            val normalizedFresh = normalizeSchema(fresh)
            val leftOnly = normalizedUpgraded.toMutableList()
            val rightOnly = normalizedFresh.toMutableList()
            for (row in normalizedUpgraded) if (rightOnly.remove(row)) leftOnly.remove(row)
            dump(File(evidence, "normalized-only-upgraded.json"), leftOnly)
            dump(File(evidence, "normalized-only-fresh.json"), rightOnly)
            result.parentFile!!.mkdirs()
            result.writeText(JSONObject().apply {
                put("fixture_version", version)
                put("sdk", org.robolectric.RuntimeEnvironment.getApiLevel())
                put("upgraded_version", upgradedDb.version)
                put("fresh_version", freshDb.version)
                put("raw_sql_equal", rawLeftOnly.isEmpty() && rawRightOnly.isEmpty())
                put("normalized_schema_equal", leftOnly.isEmpty() && rightOnly.isEmpty())
            }.toString(2), Charsets.UTF_8)
            assertHealthy(upgradedDb)
            assertHealthy(freshDb)
            upgradedDb.rawQuery("SELECT text_uthmani FROM quran_ayah_hafs WHERE surah_no=1 AND ayah_no=1", null)
                .use { c -> assertTrue(c.moveToFirst()); assertEquals("TEST_ONLY_HAFS", c.getString(0)) }
            assertEquals("RAW sqlite_master differs; inspect build/sqlite-master-parity evidence",
                emptyList<SchemaRow>(), leftOnly)
            assertEquals("RAW sqlite_master differs; inspect build/sqlite-master-parity evidence",
                emptyList<SchemaRow>(), rightOnly)
        } finally {
            freshHelper?.close()
            upgradedHelper?.close()
            // Only locally-owned scratch databases. Evidence files remain for CI artifact upload.
            if (work.exists()) work.deleteRecursively()
        }
    }

    @Test fun sqliteMasterParityV01() = testVersion(1)
    @Test fun sqliteMasterParityV02() = testVersion(2)
    @Test fun sqliteMasterParityV03() = testVersion(3)
    @Test fun sqliteMasterParityV04() = testVersion(4)
    @Test fun sqliteMasterParityV05() = testVersion(5)
    @Test fun sqliteMasterParityV06() = testVersion(6)
    @Test fun sqliteMasterParityV07() = testVersion(7)
    @Test fun sqliteMasterParityV08() = testVersion(8)
    @Test fun sqliteMasterParityV09() = testVersion(9)
    @Test fun sqliteMasterParityV10() = testVersion(10)
}
