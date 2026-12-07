package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/** Verifies a newer installed DB is preserved and the recoverable screen remains stable. */
@RunWith(AndroidJUnit4::class)
class DatabaseDowngradeScreenInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var scratch: File? = null

    private class NewerDatabaseContext(
        base: Context,
        private val file: File,
        val pathResolutions: AtomicInteger
    ) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            pathResolutions.incrementAndGet()
            return file
        }

        override fun openOrCreateDatabase(
            name: String,
            mode: Int,
            factory: SQLiteDatabase.CursorFactory?
        ): SQLiteDatabase {
            return SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
        }

        override fun openOrCreateDatabase(
            name: String,
            mode: Int,
            factory: SQLiteDatabase.CursorFactory?,
            handler: DatabaseErrorHandler?
        ): SQLiteDatabase {
            openAttempts.incrementAndGet()
            return SQLiteDatabase.openDatabase(
                getDatabasePath(name).path,
                factory,
                SQLiteDatabase.CREATE_IF_NECESSARY,
                handler
            )
        }
    }

    @After
    fun tearDown() {
        scratch?.deleteRecursively()
    }

    @Test
    fun newerDatabaseShowsRecoverableScreenWithoutReopeningOnRecomposition() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(base.cacheDir, "downgrade-ui-${UUID.randomUUID()}")
        assertTrue("Could not create isolated downgrade test directory", directory.mkdirs())
        scratch = directory
        val databaseFile = File(directory, "almishkat_quran.db")

        SQLiteDatabase.openOrCreateDatabase(databaseFile, null).use { db ->
            db.execSQL("""
                CREATE TABLE quran_ayah_hafs (
                    surah_no INTEGER NOT NULL,
                    ayah_no INTEGER NOT NULL,
                    text_uthmani TEXT NOT NULL,
                    PRIMARY KEY(surah_no, ayah_no)
                )
            """.trimIndent())
            db.execSQL("""
                INSERT INTO quran_ayah_hafs(surah_no,ayah_no,text_uthmani)
                VALUES(1,1,'TEST_ONLY_PRESERVED')
            """.trimIndent())
            db.version = 12
        }

        val pathResolutions = AtomicInteger(0)
        val isolated = NewerDatabaseContext(base, databaseFile, pathResolutions)
        val revision = mutableIntStateOf(0)

        composeRule.setContent {
            revision.intValue
            CompositionLocalProvider(LocalContext provides isolated) {
                AlmishkatStudioApp()
            }
        }
        composeRule.onNodeWithText("تعذّر فتح قاعدة البيانات بهذا الإصدار").assertExists()
        composeRule.onNodeWithText("ثبّت إصدارًا أحدث متوافقًا ثم أعد فتح التطبيق", substring = true).assertExists()
        val resolutionsAfterInitialComposition = pathResolutions.get()
        assertTrue("database path should be resolved during the initial compatibility check", resolutionsAfterInitialComposition > 0)

        composeRule.runOnIdle { revision.intValue++ }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("تعذّر فتح قاعدة البيانات بهذا الإصدار").assertExists()
        assertEquals("recomposition must not repeat the database compatibility check", resolutionsAfterInitialComposition, pathResolutions.get())

        SQLiteDatabase.openDatabase(databaseFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            assertEquals(12, db.version)
            db.rawQuery(
                "SELECT text_uthmani FROM quran_ayah_hafs WHERE surah_no=1 AND ayah_no=1",
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("TEST_ONLY_PRESERVED", cursor.getString(0))
            }
        }
    }
}
