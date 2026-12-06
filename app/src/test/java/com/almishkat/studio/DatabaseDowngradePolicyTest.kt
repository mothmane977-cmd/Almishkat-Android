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
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseDowngradePolicyTest {
    private class Sandbox(base:Context,private val file:File):ContextWrapper(base) {
        override fun getDatabasePath(name:String):File { require(name=="almishkat_quran.db");return file }
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?):SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?,handler:DatabaseErrorHandler?):SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    @Test fun unsupportedDowngradeFailsWithoutDroppingUserData() {
        val base=RuntimeEnvironment.getApplication()
        val scratch=File(base.cacheDir,"downgrade-${UUID.randomUUID()}")
        check(scratch.mkdirs())
        val file=File(scratch,"almishkat_quran.db")
        try{
            val ctx=Sandbox(base,file)
            val current=QuranLocalDatabase(ctx)
            try {
                current.writableDatabase.execSQL("""INSERT INTO quran_ayah_hafs
                  (surah_no,ayah_no,text_uthmani) VALUES (1,1,'TEST_ONLY')""")
                current.writableDatabase.version=12
            } finally { current.close() }
            val older=QuranLocalDatabase(ctx)
            try {
                assertThrows(DatabaseDowngradeException::class.java) { older.readableDatabase }
            } finally { older.close() }
            SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READONLY).use{ db ->
                assertEquals(12,db.version)
                db.rawQuery("SELECT text_uthmani FROM quran_ayah_hafs WHERE surah_no=1",null)
                    .use{ c->assertTrue(c.moveToFirst());assertEquals("TEST_ONLY",c.getString(0)) }
            }
        } finally { scratch.deleteRecursively() }
    }
}
