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
class DatabaseHygieneRegressionTest {
    private class Sandbox(base:Context,private val file:File):ContextWrapper(base) {
        override fun getDatabasePath(name:String):File { require(name=="almishkat_quran.db");return file }
        override fun openOrCreateDatabase(name:String,mode:Int,factory:SQLiteDatabase.CursorFactory?):SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name:String,mode:Int,factory:SQLiteDatabase.CursorFactory?,
            handler:DatabaseErrorHandler?):SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    private fun withDb(block:(QuranLocalDatabase,SQLiteDatabase)->Unit) {
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"hygiene-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val h=QuranLocalDatabase(Sandbox(base,File(dir,"almishkat_quran.db")))
        try {block(h,h.writableDatabase)} finally {h.close();dir.deleteRecursively()}
    }
    @Test fun sceneOrderUsesValidBoundIntAndLeavesOtherProjectsUntouched()=withDb{h,db->
        for(id in listOf("a","b","c")){
            db.execSQL("""INSERT INTO studio_scenes
                (scene_id,project_id,title,scene_order,duration_ms,created_at,updated_at)
                VALUES ('$id', '${if(id=="c") "other" else "p"}','TEST_ONLY',0,100,1,1)""")
        }
        h.replaceStudioSceneOrder("p",listOf("b","a","c"))
        assertEquals(listOf("b","a"),h.listStudioScenes("p").map{it.id})
        db.rawQuery("SELECT scene_order FROM studio_scenes WHERE scene_id='c'",null)
            .use{c->assertTrue(c.moveToFirst());assertEquals(0,c.getInt(0))}
    }
    @Test fun repeatedLatestClipUsesOrderByUpdatedAt()=withDb{h,db->
        db.execSQL("""INSERT INTO audio_clip_selections
            (clip_id,source_uri,start_ms,end_ms,created_at,updated_at)
            VALUES ('late','test://source',0,10,1,999)""")
        db.execSQL("""INSERT INTO audio_clip_selections
            (clip_id,source_uri,start_ms,end_ms,created_at,updated_at)
            VALUES ('old','test://source',0,10,2,100)""")
        assertEquals("late",h.getLatestAudioClipSelection()!!.id)
    }
    @Test fun v8MissingVideoColumnIsRepairedBeforeV10Copy() {
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"v8-missing-video-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val file=File(dir,"almishkat_quran.db")
        try {
            SQLiteDatabase.openOrCreateDatabase(file,null).use{db->
                val sql=javaClass.getResource("/db/v7.sql")!!.readText(Charsets.UTF_8)
                sql.lineSequence().filterNot{it.trimStart().startsWith("--")}
                    .joinToString("\\n").split(';').map(String::trim).filter(String::isNotEmpty).forEach(db::execSQL)
                db.version=8
            }
            val helper=QuranLocalDatabase(Sandbox(base,file))
            try {
                val upgraded=helper.writableDatabase
                assertEquals(11,upgraded.version)
                val columns=upgraded.rawQuery("PRAGMA table_info(scene_backgrounds)",null).use{c->
                    buildSet { while(c.moveToNext()) add(c.getString(1)) }
                }
                assertTrue("video_uri must be repaired even when oldVersion is not 7", "video_uri" in columns)
            } finally { helper.close() }
        } finally { dir.deleteRecursively() }
    }

    @Test fun v7WithVideoColumnDoesNotAttemptDuplicateAdd() {
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"v7-guard-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val file=File(dir,"almishkat_quran.db")
        try {
            SQLiteDatabase.openOrCreateDatabase(file,null).use{db->
                val sql=javaClass.getResource("/db/v7.sql")!!.readText(Charsets.UTF_8)
                sql.lineSequence().filterNot{it.trimStart().startsWith("--")}
                    .joinToString("\n").split(';').map(String::trim).filter(String::isNotEmpty).forEach(db::execSQL)
                assertEquals(7,db.version)
                db.execSQL("ALTER TABLE scene_backgrounds ADD COLUMN video_uri TEXT")
            }
            val helper=QuranLocalDatabase(Sandbox(base,file))
            try { assertEquals(11,helper.writableDatabase.version) }
            finally { helper.close() }
        } finally { dir.deleteRecursively() }
    }
}
