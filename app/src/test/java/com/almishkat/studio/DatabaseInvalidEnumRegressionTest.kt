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

/** Synthetic corruption tests: valid rows must survive malformed enum-backed rows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26,35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseInvalidEnumRegressionTest {
    private class Sandbox(base: Context, private val target: File) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return target
        }
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name: String, mode: Int,
            factory: SQLiteDatabase.CursorFactory?, handler: DatabaseErrorHandler?): SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    private fun checkRows(block:(QuranLocalDatabase)->Unit) {
        val base = RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"invalid-enum-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val helper=QuranLocalDatabase(Sandbox(base,File(dir,"almishkat_quran.db")))
        try { block(helper) } finally { helper.close(); dir.deleteRecursively() }
    }
    private fun seedClip(db: QuranLocalDatabase) {
        db.writableDatabase.execSQL("""INSERT INTO audio_clip_selections
          (clip_id,source_uri,start_ms,end_ms,riwayah,created_at,updated_at)
          VALUES ('valid','test://audio',0,10,'HAFS',1,1)""")
        db.writableDatabase.execSQL("""INSERT INTO audio_clip_selections
          (clip_id,source_uri,start_ms,end_ms,riwayah,created_at,updated_at)
          VALUES ('bad','test://audio',0,10,'INVALID_RIWAYAH',2,2)""")
    }
    @Test fun listClipsSkipsUnknownRiwayah()=checkRows { db ->
        seedClip(db)
        assertEquals(listOf("valid"),db.listAudioClipSelections("test://audio").map { it.id })
        assertEquals(1,db.getInvalidEnumRowCount())
    }
    @Test fun latestClipSkipsUnknownRiwayahAndReturnsValid()=checkRows { db ->
        seedClip(db)
        assertEquals("valid",db.getLatestAudioClipSelection()?.id)
        assertEquals(1,db.getInvalidEnumRowCount())
    }
    @Test fun listProjectsSkipsUnknownRiwayah()=checkRows { db ->
        db.writableDatabase.execSQL("""INSERT INTO studio_projects
          (project_id,title,riwayah,surah_no,theme_id,canvas_ratio,created_at,updated_at)
          VALUES ('valid','Test','HAFS',1,'test','9:16',1,1)""")
        db.writableDatabase.execSQL("""INSERT INTO studio_projects
          (project_id,title,riwayah,surah_no,theme_id,canvas_ratio,created_at,updated_at)
          VALUES ('bad','Test','OTHER',1,'test','9:16',2,2)""")
        assertEquals(listOf("valid"),db.listProjects().map { it.id })
        assertEquals(1,db.getInvalidEnumRowCount())
    }
    @Test fun listScenesSkipsUnknownTransition()=checkRows { db ->
        db.writableDatabase.execSQL("""INSERT INTO studio_scenes
          (scene_id,project_id,title,scene_order,duration_ms,transition_in,created_at,updated_at)
          VALUES ('valid','p','Test',0,100,'CUT',1,1)""")
        db.writableDatabase.execSQL("""INSERT INTO studio_scenes
          (scene_id,project_id,title,scene_order,duration_ms,transition_in,created_at,updated_at)
          VALUES ('bad','p','Test',1,100,'INVALID',1,1)""")
        assertEquals(listOf("valid"),db.listStudioScenes("p").map { it.id })
        assertEquals(1,db.getInvalidEnumRowCount())
    }
    private fun seedLayers(db:QuranLocalDatabase) {
        db.writableDatabase.execSQL("""INSERT INTO scene_layers
          (layer_id,project_id,layer_type,title,content,start_ms,end_ms,position_x,position_y,
           font_size,visible,z_order,created_at,updated_at,scene_id)
          VALUES ('valid','p','TITLE','Test','TEST_ONLY',0,100,0.5,0.5,20,1,0,1,1,'scene')""")
        db.writableDatabase.execSQL("""INSERT INTO scene_layers
          (layer_id,project_id,layer_type,title,content,start_ms,end_ms,position_x,position_y,
           font_size,visible,z_order,created_at,updated_at,scene_id)
          VALUES ('bad','p','UNKNOWN','Test','TEST_ONLY',0,100,0.5,0.5,20,1,1,1,1,'scene')""")
    }
    @Test fun projectLayerListSkipsUnknownType()=checkRows { db ->
        seedLayers(db)
        assertEquals(listOf("valid"),db.listSceneLayers("p").map { it.id })
        assertEquals(1,db.getInvalidEnumRowCount())
    }
    @Test fun sceneLayerListSkipsUnknownType()=checkRows { db ->
        seedLayers(db)
        assertEquals(listOf("valid"),db.listSceneLayersForScene("scene").map { it.id })
        assertEquals(1,db.getInvalidEnumRowCount())
    }
}
