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

/** M1-FIX-03 regression: a scene's layers must never be detached on edit/re-save. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class SceneLayerAssociationRegressionTest {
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

    @Test fun sceneIdSurvivesProjectListEditAndSave() {
        val base = RuntimeEnvironment.getApplication()
        val scratch = File(base.cacheDir, "scene-id-test-${UUID.randomUUID()}")
        assertTrue(scratch.mkdirs())
        try {
            val context = IsolatedContext(base, File(scratch, "almishkat_quran.db"))
            val db = QuranLocalDatabase(context)
            try {
                val original = StudioSceneLayer(
                    id = "TEST_ONLY_LAYER", projectId = "TEST_ONLY_PROJECT",
                    sceneId = "TEST_ONLY_SCENE", type = SceneLayerType.TITLE,
                    title = "TEST_ONLY", content = "TEST_ONLY"
                )
                db.saveSceneLayer(original)
                val listed = db.listSceneLayers(original.projectId).single { it.id == original.id }
                assertEquals("Scene association lost while listing", original.sceneId, listed.sceneId)
                db.saveSceneLayer(listed.copy(visible = false, positionX = 0.25f, positionY = 0.75f))
                val after = db.listSceneLayers(original.projectId).single { it.id == original.id }
                assertEquals(original.sceneId, after.sceneId)
                assertFalse(after.visible)
                assertEquals(0.25f, after.positionX, 0.0001f)
                assertEquals(0.75f, after.positionY, 0.0001f)
                assertTrue(db.listSceneLayersForScene(original.sceneId!!).any { it.id == original.id })
            } finally {
                db.close()
            }
        } finally {
            scratch.deleteRecursively()
        }
    }

    @Test fun projectLevelListExcludesSceneLayers() {
        val base = RuntimeEnvironment.getApplication()
        val scratch = File(base.cacheDir, "project-layers-test-${UUID.randomUUID()}")
        assertTrue(scratch.mkdirs())
        try {
            val context = IsolatedContext(base, File(scratch, "almishkat_quran.db"))
            val db = QuranLocalDatabase(context)
            try {
                db.saveSceneLayer(StudioSceneLayer(id = "TEST_ONLY_GLOBAL",
                    projectId = "TEST_ONLY_PROJECT", type = SceneLayerType.TITLE,
                    title = "Global", content = "TEST_ONLY"))
                db.saveSceneLayer(StudioSceneLayer(id = "TEST_ONLY_SCENE_LAYER",
                    projectId = "TEST_ONLY_PROJECT", sceneId = "scene",
                    type = SceneLayerType.TITLE, title = "Scene", content = "TEST_ONLY"))
                assertEquals(listOf("TEST_ONLY_GLOBAL"),
                    db.listProjectLevelLayers("TEST_ONLY_PROJECT").map { it.id })
            } finally {
                db.close()
            }
        } finally {
            scratch.deleteRecursively()
        }
    }
}
