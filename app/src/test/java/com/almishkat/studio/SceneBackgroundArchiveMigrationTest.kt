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
class SceneBackgroundArchiveMigrationTest {
    private class Sandbox(base:Context,private val file:File):ContextWrapper(base) {
        override fun getDatabasePath(name:String):File { require(name=="almishkat_quran.db");return file }
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?):SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?,handler:DatabaseErrorHandler?):SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    private fun count(db:SQLiteDatabase,sql:String):Int =
        db.rawQuery(sql,null).use { c->assertTrue(c.moveToFirst());c.getInt(0) }
    private fun withDb(initializer:(File)->Unit={}, test:(QuranLocalDatabase,SQLiteDatabase)->Unit) {
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"archive-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val file=File(dir,"almishkat_quran.db")
        try{
            initializer(file)
            val h=QuranLocalDatabase(Sandbox(base,file))
            try{test(h,h.writableDatabase)} finally{h.close()}
        } finally{dir.deleteRecursively()}
    }
    private fun v10WithDuplicates(file:File) {
        SQLiteDatabase.openOrCreateDatabase(file,null).use { db->
            val sql=javaClass.getResource("/db/v10.sql")!!.readText(Charsets.UTF_8)
            sql.lineSequence().filterNot{it.trimStart().startsWith("--")}
                .joinToString("\n").split(';').map(String::trim).filter(String::isNotEmpty).forEach(db::execSQL)
            assertEquals(10,db.version)
            // Same project/global NULL key permits duplicate rows under SQLite composite PK.
            db.execSQL("""INSERT INTO scene_backgrounds
              (project_id,image_uri,scene_id,preset,motion_enabled,updated_at)
              VALUES ('p','test://old',NULL,'old',1,10)""")
            db.execSQL("""INSERT INTO scene_backgrounds
              (project_id,image_uri,scene_id,preset,motion_enabled,updated_at)
              VALUES ('p','test://recent',NULL,'recent',1,20)""")
            db.execSQL("""INSERT INTO scene_backgrounds
              (project_id,image_uri,scene_id,preset,motion_enabled,updated_at)
              VALUES ('p','test://tie',NULL,'tie',1,20)""")
            db.execSQL("""INSERT INTO scene_backgrounds
              (project_id,image_uri,scene_id,preset,motion_enabled,updated_at)
              VALUES ('p','test://scene','scene','scene',1,11)""")
        }
    }
    @Test fun v10KeepsNewestByTimestampThenRowIdAndArchivesRest() =
        withDb(::v10WithDuplicates) { h,db->
            assertEquals(11,db.version)
            assertEquals(1,count(db,"SELECT COUNT(*) FROM scene_backgrounds WHERE project_id='p' AND scene_id IS NULL"))
            assertEquals("test://tie",h.getSceneBackground("p")!!.imageUri)
            assertEquals(2,count(db,"SELECT COUNT(*) FROM scene_backgrounds_archive WHERE project_id='p'"))
            assertEquals(1,count(db,"SELECT COUNT(*) FROM scene_backgrounds WHERE scene_id='scene'"))
            assertEquals(2,count(db,"SELECT COUNT(*) FROM scene_backgrounds_archive WHERE image_uri IN ('test://old','test://recent')"))
            // Verify the archive retained the complete recoverable payload, not only row counts.
            db.rawQuery(
                "SELECT image_uri,preset,motion_enabled,updated_at FROM scene_backgrounds_archive WHERE project_id='p' ORDER BY original_rowid",
                null
            ).use { c ->
                assertEquals(2, c.count)
                assertTrue(c.moveToFirst())
                assertEquals("test://old", c.getString(0))
                assertEquals("old", c.getString(1))
                assertEquals(1, c.getInt(2))
                assertEquals(10L, c.getLong(3))
                assertTrue(c.moveToNext())
                assertEquals("test://recent", c.getString(0))
                assertEquals("recent", c.getString(1))
                assertEquals(1, c.getInt(2))
                assertEquals(20L, c.getLong(3))
            }
            // Ordinary saves must never expire or purge archived history.
            h.saveSceneBackground(SceneBackground("p", preset = "after-migration"))
            assertEquals(2, count(db, "SELECT COUNT(*) FROM scene_backgrounds_archive WHERE project_id='p'"))
            assertEquals(2, count(db, "SELECT COUNT(*) FROM scene_backgrounds_archive WHERE image_uri IN ('test://old','test://recent')"))
        }
    @Test fun freshNeverCreatesArchiveAndThreeSavesLeaveExactlyOneRow() = withDb{h,db->
        assertEquals(0,count(db,"SELECT COUNT(*) FROM sqlite_master WHERE name='scene_backgrounds_archive'"))
        h.saveSceneBackground(SceneBackground("p",preset="one"))
        h.saveSceneBackground(SceneBackground("p",preset="two"))
        h.saveSceneBackground(SceneBackground("p",preset="three"))
        assertEquals(1,count(db,"SELECT COUNT(*) FROM scene_backgrounds WHERE project_id='p' AND scene_id IS NULL"))
        assertEquals("three",h.getSceneBackground("p")!!.preset)
        assertEquals(0,count(db,"SELECT COUNT(*) FROM sqlite_master WHERE name='scene_backgrounds_archive'"))
    }
    @Test fun sceneLevelReplaceKeepsOneRow() = withDb{h,db->
        h.saveSceneBackground(SceneBackground("p",sceneId="scene",preset="one"))
        h.saveSceneBackground(SceneBackground("p",sceneId="scene",preset="two"))
        assertEquals(1,count(db,"SELECT COUNT(*) FROM scene_backgrounds WHERE project_id='p' AND scene_id='scene'"))
        assertEquals("two",h.getSceneBackgroundForScene("scene")!!.preset)
    }
}
