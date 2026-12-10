package com.almishkat.studio

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/** End-to-end Compose regression coverage for M1-FIX-03 project-level scene layers. */
@RunWith(AndroidJUnit4::class)
class SceneLayersScreenInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var isolatedContext: Context
    private lateinit var databaseFile: File
    private lateinit var project: StudioProject

    private val projectLayerId = "UI_PROJECT_LAYER"
    private val sceneLayerId = "UI_SCENE_LAYER"

    private class IsolatedDatabaseContext(
        base: Context,
        private val databaseFile: File
    ) : ContextWrapper(base) {
        override fun getDatabasePath(name: String): File {
            require(name == "almishkat_quran.db")
            return databaseFile
        }

        override fun openOrCreateDatabase(
            name: String,
            mode: Int,
            factory: SQLiteDatabase.CursorFactory?
        ): SQLiteDatabase = SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)

        override fun openOrCreateDatabase(
            name: String,
            mode: Int,
            factory: SQLiteDatabase.CursorFactory?,
            errorHandler: DatabaseErrorHandler?
        ): SQLiteDatabase = SQLiteDatabase.openDatabase(
            getDatabasePath(name).path,
            factory,
            SQLiteDatabase.CREATE_IF_NECESSARY,
            errorHandler
        )
    }

    @Before
    fun setUp() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val scratch = File(base.cacheDir, "scene-layers-ui-${UUID.randomUUID()}")
        assertTrue("Could not create isolated test directory", scratch.mkdirs())
        databaseFile = File(scratch, "almishkat_quran.db")
        isolatedContext = IsolatedDatabaseContext(base, databaseFile)
        project = StudioProject(id = "UI_TEST_PROJECT", title = "UI Test Project")

        QuranLocalDatabase(isolatedContext).use { db ->
            db.saveProject(project)
            db.saveSceneLayer(
                StudioSceneLayer(
                    id = projectLayerId,
                    projectId = project.id,
                    type = SceneLayerType.TITLE,
                    title = "Project layer",
                    content = "Project-layer body",
                    positionX = 0.25f,
                    positionY = 0.25f
                )
            )
            db.saveSceneLayer(
                StudioSceneLayer(
                    id = sceneLayerId,
                    projectId = project.id,
                    sceneId = "UI_TEST_SCENE",
                    type = SceneLayerType.TITLE,
                    title = "Scene-only layer",
                    content = "Scene-only body"
                )
            )
        }
    }

    @After
    fun tearDown() {
        if (::databaseFile.isInitialized) {
            databaseFile.parentFile?.deleteRecursively()
        }
    }

    private fun launchScreen() {
        composeRule.setContent {
            CompositionLocalProvider(LocalContext provides isolatedContext) {
                SceneLayersScreen()
            }
        }
    }

    @Test
    fun projectScreenExcludesSceneLayersAndVisibilityTogglePreservesAssociations() {
        launchScreen()

        assertEquals(1, composeRule.onAllNodesWithTag("scene-layer-$projectLayerId").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("scene-layer-$sceneLayerId").fetchSemanticsNodes().size)
        val visibilitySwitch = composeRule.onNodeWithTag("scene-layer-visibility-$projectLayerId")
        visibilitySwitch.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        visibilitySwitch.assertIsOff()

        QuranLocalDatabase(isolatedContext).use { db ->
            val projectLayer = db.listSceneLayers(project.id).single { it.id == projectLayerId }
            val sceneLayer = db.listSceneLayers(project.id).single { it.id == sceneLayerId }

            assertFalse("Visibility toggle was not persisted", projectLayer.visible)
            assertEquals("Project-level layer must remain unattached", null, projectLayer.sceneId)
            assertEquals("Scene association must remain unchanged", "UI_TEST_SCENE", sceneLayer.sceneId)
            assertEquals(
                "Project-level listing must exclude scene-attached layers",
                listOf(projectLayerId),
                db.listProjectLevelLayers(project.id).map { it.id }
            )
        }
    }

    @Test
    fun canvasDragPersistsFinalLayerPosition() {
        launchScreen()

        composeRule.onNodeWithTag("scene-layer-$projectLayerId").performTouchInput {
            down(center)
            moveBy(Offset(120f, 90f))
            up()
        }
        composeRule.waitForIdle()

        QuranLocalDatabase(isolatedContext).use { db ->
            val saved = db.listProjectLevelLayers(project.id).single { it.id == projectLayerId }
            assertTrue("Drag did not persist X position", saved.positionX > 0.25f)
            assertTrue("Drag did not persist Y position", saved.positionY > 0.25f)
        }
    }

    @Test
    fun editingTimingThenDraggingPreservesTheEditedTiming() {
        launchScreen()

        composeRule.onNodeWithTag("scene-layer-edit-$projectLayerId").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scene-layer-editor-panel").assertIsDisplayed()

        composeRule.onNodeWithTag("scene-layer-start-ms").assertIsDisplayed().performTextClearance()
        composeRule.onNodeWithTag("scene-layer-start-ms").performTextInput("1200")

        composeRule.onNodeWithTag("scene-layer-end-ms").assertIsDisplayed().performTextClearance()
        composeRule.onNodeWithTag("scene-layer-end-ms").performTextInput("5600")
        composeRule.onNodeWithTag("scene-layer-save-timing").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("scene-layer-$projectLayerId").performTouchInput {
            down(center)
            moveBy(Offset(120f, 90f))
            up()
        }
        composeRule.waitForIdle()

        QuranLocalDatabase(isolatedContext).use { db ->
            val saved = db.listProjectLevelLayers(project.id).single { it.id == projectLayerId }
            assertEquals("Drag reverted the edited start time", 1200L, saved.startMs)
            assertEquals("Drag reverted the edited end time", 5600L, saved.endMs)
            assertTrue("Drag did not persist X position", saved.positionX > 0.25f)
            assertTrue("Drag did not persist Y position", saved.positionY > 0.25f)
        }
    }

}
