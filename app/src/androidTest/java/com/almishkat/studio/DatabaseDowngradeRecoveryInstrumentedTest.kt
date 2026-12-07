package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/** Instrumented UI test uses an isolated synthetic v12 database; no user DB is opened. */
@RunWith(AndroidJUnit4::class)
class DatabaseDowngradeRecoveryInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var isolatedContext: Context
    private lateinit var databaseFile: File

    private class Sandbox(base: Context, private val file: File) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return file
        }
        override fun openOrCreateDatabase(
            name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?
        ): SQLiteDatabase = SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
        override fun openOrCreateDatabase(
            name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?,
            handler: DatabaseErrorHandler?
        ): SQLiteDatabase = SQLiteDatabase.openDatabase(
            getDatabasePath(name).path, factory, SQLiteDatabase.CREATE_IF_NECESSARY, handler
        )
    }

    @Before
    fun setUp() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val scratch = File(base.cacheDir, "downgrade-ui-${UUID.randomUUID()}")
        assertTrue("Could not create isolated test directory", scratch.mkdirs())
        databaseFile = File(scratch, "almishkat_quran.db")
        isolatedContext = Sandbox(base, databaseFile)

        val helper = QuranLocalDatabase(isolatedContext)
        try {
            helper.writableDatabase.execSQL(
                "INSERT INTO quran_ayah_hafs (surah_no, ayah_no, text_uthmani) VALUES (1,1,'TEST_ONLY')"
            )
            helper.writableDatabase.version = 12
        } finally {
            helper.close()
        }
    }

    @After
    fun tearDown() {
        if (::databaseFile.isInitialized) databaseFile.parentFile?.deleteRecursively()
    }

    @Test
    fun rootShowsRecoverableDowngradeScreenAndRemainsStable() {
        composeRule.setContent {
            CompositionLocalProvider(LocalContext provides isolatedContext) {
                AlmishkatStudioApp()
            }
        }
        composeRule.waitForIdle()

        assertEquals(
            1,
            composeRule.onAllNodesWithText("تعذّر فتح قاعدة البيانات بهذا الإصدار")
                .fetchSemanticsNodes().size
        )
        assertEquals(
            1,
            composeRule.onAllNodesWithText("قاعدة البيانات أحدث من إصدار التطبيق الحالي. ثبّت إصدارًا أحدث متوافقًا ثم أعد فتح التطبيق.")
                .fetchSemanticsNodes().size
        )

        // Recompose/idle again: the incompatibility remains a stable recovery state,
        // not a navigation/relaunch loop or a destructive database reset.
        composeRule.waitForIdle()
        assertEquals(
            1,
            composeRule.onAllNodesWithText("تعذّر فتح قاعدة البيانات بهذا الإصدار")
                .fetchSemanticsNodes().size
        )
        SQLiteDatabase.openDatabase(databaseFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            assertEquals(12, db.version)
            db.rawQuery(
                "SELECT text_uthmani FROM quran_ayah_hafs WHERE surah_no=1 AND ayah_no=1", null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("TEST_ONLY", cursor.getString(0))
            }
        }
    }
}
