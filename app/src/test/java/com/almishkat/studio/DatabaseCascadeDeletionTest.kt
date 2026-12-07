package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

/** D4: deletes are atomic and do not leave project/scene-dependent rows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26,35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseCascadeDeletionTest {
    private class Sandbox(base: Context, private val file: File) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return file
        }
        override fun openOrCreateDatabase(name:String, mode:Int,
            factory:SQLiteDatabase.CursorFactory?):SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name:String, mode:Int,
            factory:SQLiteDatabase.CursorFactory?, handler:DatabaseErrorHandler?):SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    private fun withDb(block:(QuranLocalDatabase,SQLiteDatabase)->Unit) {
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"cascade-${UUID.randomUUID()}")
        require(dir.mkdirs())
        val helper=QuranLocalDatabase(Sandbox(base,File(dir,"almishkat_quran.db")))
        try { block(helper,helper.writableDatabase) }
        finally { helper.close(); dir.deleteRecursively() }
    }
    private fun count(db:SQLiteDatabase,table:String,where:String,argument:String):Int =
        db.rawQuery("SELECT COUNT(*) FROM $table WHERE $where=?",arrayOf(argument)).use { c ->
            assertTrue(c.moveToFirst()); c.getInt(0)
        }
    private fun seed(db:SQLiteDatabase,project:String,scene:String) {
        db.execSQL("""INSERT INTO studio_projects
          (project_id,title,riwayah,surah_no,theme_id,canvas_ratio,created_at,updated_at)
          VALUES ('$project','TEST_ONLY','HAFS',1,'test','9:16',1,1)""")
        db.execSQL("""INSERT INTO studio_scenes
          (scene_id,project_id,title,scene_order,duration_ms,created_at,updated_at)
          VALUES ('$scene','$project','TEST_ONLY',0,100,1,1)""")
        db.execSQL("""INSERT INTO scene_layers
          (layer_id,project_id,scene_id,layer_type,title,content,start_ms,end_ms,
           position_x,position_y,font_size,visible,z_order,created_at,updated_at)
          VALUES ('layer_$project','$project','$scene','TITLE','TEST_ONLY','TEST_ONLY',
          0,100,0.5,0.5,20,1,0,1,1)""")
        db.execSQL("""INSERT INTO scene_backgrounds
          (project_id,scene_id,preset,motion_enabled,updated_at)
          VALUES ('$project','$scene','emerald',1,1)""")
        db.execSQL("""INSERT INTO audio_clip_selections
          (clip_id,source_uri,start_ms,end_ms,project_id,created_at,updated_at)
          VALUES ('clip_$project','test://audio',0,100,'$project',1,1)""")
    }
    @Test fun projectDeleteRemovesOnlyItsDependents()=withDb { helper,db ->
        seed(db,"p","s"); seed(db,"other","other_s")
        helper.deleteProject("p")
        for(table in listOf("studio_projects","studio_scenes","scene_layers","scene_backgrounds","audio_clip_selections")) {
            assertEquals("Orphan in $table",0,count(db,table,"project_id","p"))
            assertEquals("Unrelated data lost in $table",1,count(db,table,"project_id","other"))
        }
    }
    @Test fun projectDeletePreservesUnlinkedAudioClipSelections()=withDb { helper,db ->
        seed(db,"p","s")
        db.execSQL("""INSERT INTO audio_clip_selections
          (clip_id,source_uri,start_ms,end_ms,project_id,created_at,updated_at)
          VALUES ('unlinked','test://unlinked',5,95,NULL,2,2)""")
        helper.deleteProject("p")
        db.rawQuery(
            "SELECT clip_id,source_uri,start_ms,end_ms,project_id FROM audio_clip_selections WHERE clip_id='unlinked'",
            null
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("unlinked",c.getString(0))
            assertEquals("test://unlinked",c.getString(1))
            assertEquals(5L,c.getLong(2))
            assertEquals(95L,c.getLong(3))
            assertTrue(c.isNull(4))
            assertFalse(c.moveToNext())
        }
    }
    @Test fun sceneDeleteRemovesOnlyItsLayersAndBackground()=withDb { helper,db ->
        seed(db,"p","s");seed(db,"other","other_s")
        helper.deleteStudioScene("s")
        assertEquals(0,count(db,"studio_scenes","scene_id","s"))
        assertEquals(0,count(db,"scene_layers","scene_id","s"))
        assertEquals(0,count(db,"scene_backgrounds","scene_id","s"))
        assertEquals(1,count(db,"studio_projects","project_id","p"))
        assertEquals(1,count(db,"audio_clip_selections","project_id","p"))
        assertEquals(1,count(db,"studio_scenes","scene_id","other_s"))
    }
    @Test fun failureRollsBackWholeSceneDelete()=withDb { helper,db ->
        seed(db,"p","s")
        db.execSQL("""CREATE TRIGGER test_abort_scene BEFORE DELETE ON studio_scenes
            BEGIN SELECT RAISE(ABORT,'TEST_ONLY_ABORT'); END""")
        assertThrows(SQLiteException::class.java) { helper.deleteStudioScene("s") }
        assertEquals(1,count(db,"studio_scenes","scene_id","s"))
        assertEquals(1,count(db,"scene_layers","scene_id","s"))
        assertEquals(1,count(db,"scene_backgrounds","scene_id","s"))
        assertEquals(1,count(db,"studio_projects","project_id","p"))
    }
    @Test fun failureRollsBackWholeProjectDelete()=withDb { helper,db ->
        seed(db,"p","s")
        db.execSQL("""CREATE TRIGGER test_abort_project BEFORE DELETE ON studio_projects
            BEGIN SELECT RAISE(ABORT,'TEST_ONLY_ABORT'); END""")
        assertThrows(SQLiteException::class.java) { helper.deleteProject("p") }
        for(table in listOf("studio_projects","studio_scenes","scene_layers","scene_backgrounds","audio_clip_selections"))
            assertEquals("Rollback failed for $table",1,count(db,table,"project_id","p"))
    }
}
