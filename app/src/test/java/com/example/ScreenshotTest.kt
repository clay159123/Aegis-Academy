package com.example

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.StarterAcademy
import com.example.domain.model.GameState
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.BriefingDialog
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.CorpsScreen
import com.example.ui.theme.AegisAcademyTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders each screen to PNG under build/screens so the art and layout can be checked by eye. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        rule.setContent { AegisAcademyTheme(darkTheme = dark) { Surface { content() } } }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun midgame(): GameState {
        var s = StarterAcademy.create(42)
        repeat(30) {
            if (s.academy.pendingDilemmaId != null) s = (AcademyActions.resolveDilemma(s, 0) as? AcademyActions.Outcome.Ok)?.state ?: s
            s = AcademySimulationEngine.resolveWeek(s).state
        }
        return s
    }

    @Test fun command() {
        val s = midgame()
        shoot("command") { CommandScreen(s, emptyList(), PaddingValues(), {}, {}, {}, {}, {}) }
    }
    @Test fun commandDark() {
        val s = midgame()
        shoot("command_dark", dark = true) { CommandScreen(s, emptyList(), PaddingValues(), {}, {}, {}, {}, {}) }
    }
    @Test fun academics() { shoot("academics") { AcademicsScreen(StarterAcademy.create(42), PaddingValues(), { _, _ -> }, {}) } }
    @Test fun corps() { shoot("corps") { CorpsScreen(StarterAcademy.create(42), PaddingValues(), { _, _ -> }, { _, _ -> }, {}) } }
    @Test fun portraits() {
        val s = StarterAcademy.create(42)
        shoot("portraits") {
            androidx.compose.foundation.layout.FlowRow {
                listOf(0, 1, 2, 3, 20, 21, 36, 37, 50, 51, 60, 62).map { s.cadets[it] }.forEach { com.example.ui.components.CadetPortrait(it, androidx.compose.ui.unit.Dp(130f)) }
            }
        }
    }
    @Test fun briefing() {
        var s = StarterAcademy.create(42)
        var r = AcademySimulationEngine.resolveWeek(s)
        repeat(23) {
            s = r.state
            if (s.academy.pendingDilemmaId != null) s = (AcademyActions.resolveDilemma(s, 0) as? AcademyActions.Outcome.Ok)?.state ?: s
            r = AcademySimulationEngine.resolveWeek(s)
        }
        shoot("briefing") { BriefingDialog(r.report) {} }
    }
}
