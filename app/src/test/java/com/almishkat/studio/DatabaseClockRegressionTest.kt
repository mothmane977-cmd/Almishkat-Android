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
class DatabaseClockRegressionTest {
    private class Sandbox(base:Context,private val file:File):ContextWrapper(base){
        override fun getDatabasePath(name:String):File { require(name=="almishkat_quran.db");return file }
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?):SQLiteDatabase =
            SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory)
        override fun openOrCreateDatabase(name:String,mode:Int,
            factory:SQLiteDatabase.CursorFactory?,handler:DatabaseErrorHandler?):SQLiteDatabase =
            SQLiteDatabase.openDatabase(getDatabasePath(name).path,factory,SQLiteDatabase.CREATE_IF_NECESSARY,handler)
    }
    private class FakeClock(var value:Long):Clock { override fun now():Long=value }
    private fun withDb(block:(QuranLocalDatabase, FakeClock)->Unit){
        val base=RuntimeEnvironment.getApplication()
        val dir=File(base.cacheDir,"clock-test-${UUID.randomUUID()}")
        check(dir.mkdirs())
        val fake=FakeClock(1000)
        val db=QuranLocalDatabase(Sandbox(base,File(dir,"almishkat_quran.db")),fake)
        try{block(db,fake)} finally{db.close();dir.deleteRecursively()}
    }
    @Test fun projectResaveAdvancesTimeAndChangesListOrder()=withDb { db,clock ->
        val old=StudioProject(id="a",title="TEST_ONLY_A",updatedAt=999_999)
        val newer=StudioProject(id="b",title="TEST_ONLY_B",updatedAt=999_999)
        db.saveProject(old)
        assertEquals(1000L,db.listProjects().single().updatedAt)
        clock.value=2000
        db.saveProject(newer)
        clock.value=3000
        db.saveProject(old.copy(title="TEST_ONLY_UPDATED"))
        assertEquals(listOf("a","b"),db.listProjects().map{it.id})
        assertEquals(3000L,db.listProjects().first().updatedAt)
    }
    @Test fun audioClipSaveOverridesCallerTimestamp()=withDb { db,clock ->
        val clip=AudioClipSelection(id="clip",sourceUri="test://audio",startMs=0,endMs=100,updatedAt=987654)
        db.saveAudioClipSelection(clip)
        val first=db.getLatestAudioClipSelection()!!
        assertEquals(1000L,first.updatedAt)
        clock.value=3500
        db.saveAudioClipSelection(clip)
        assertEquals(3500L,db.getLatestAudioClipSelection()!!.updatedAt)
    }
    @Test fun backgroundAndAyahTimingSavesUseInjectedClock()=withDb { db,clock ->
        db.saveSceneBackground(SceneBackground(projectId="p",imageUri="test://image"))
        val backgroundTimestamp=db.readableDatabase.rawQuery(
            "SELECT updated_at FROM scene_backgrounds WHERE project_id='p' AND scene_id IS NULL",null
        ).use { c -> assertTrue(c.moveToFirst()); c.getLong(0) }
        assertEquals(1000L,backgroundTimestamp)

        clock.value=2000
        db.saveAyahTimings(QuranRiwayah.HAFS,1,listOf(AyahTiming(1,0,100)),"test://audio")
        val timingTimestamp=db.readableDatabase.rawQuery(
            "SELECT updated_at FROM ayah_timings WHERE riwayah='HAFS' AND surah_no=1 AND ayah_no=1",null
        ).use { c -> assertTrue(c.moveToFirst()); c.getLong(0) }
        assertEquals(2000L,timingTimestamp)
    }

    @Test fun sceneReorderingUsesInjectedClock()=withDb { db,clock ->
        db.saveStudioScene(StudioScene(id="a",projectId="p",title="TEST_ONLY_A"))
        db.saveStudioScene(StudioScene(id="b",projectId="p",title="TEST_ONLY_B"))
        clock.value=5000
        db.replaceStudioSceneOrder("p",listOf("b","a"))
        val scenes=db.listStudioScenes("p")
        assertEquals(listOf("b","a"),scenes.map{it.id})
        assertTrue(scenes.all{it.updatedAt==5000L})
    }

    @Test fun sceneAndLayerSavesUseInjectedClock()=withDb{db,clock ->
        db.saveStudioScene(StudioScene(id="scene",projectId="p",title="TEST_ONLY",updatedAt=999999))
        db.saveSceneLayer(StudioSceneLayer(id="layer",projectId="p",type=SceneLayerType.TITLE,
            title="TEST_ONLY",content="TEST_ONLY",updatedAt=999999))
        assertEquals(1000L,db.listStudioScenes("p").single().updatedAt)
        assertEquals(1000L,db.listSceneLayers("p").single().updatedAt)
        clock.value=4000
        db.saveStudioScene(StudioScene(id="scene",projectId="p",title="TEST_ONLY_NEW",updatedAt=1))
        assertEquals(4000L,db.listStudioScenes("p").single().updatedAt)
    }
}
