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
                listOf(0, 1, 2, 3, 20, 21, 36, 37, 50, 51, 60, 62).map { s.cadets[it] }.forEach { com.example.ui.components.CadetPortrait(it, com.example.ui.components.CadetLook.of(s, it), androidx.compose.ui.unit.Dp(130f)) }
            }
        }
    }
    @Test fun studio() { shoot("studio") { com.example.ui.screens.UniformStudioScreen(StarterAcademy.create(42), PaddingValues()) {} } }
    @Test fun studioField() {
        // Field preview: flip the default mode by rendering figures directly
        val s = StarterAcademy.create(42)
        shoot("figures_field") {
            androidx.compose.foundation.layout.FlowRow {
                com.example.domain.model.CadetRank.entries.forEach { r ->
                    val c = s.cadets[r.ordinal * 9]
                    com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, r, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(200f))
                }
            }
        }
    }
    @Test fun figuresParade() {
        val s = StarterAcademy.create(42)
        shoot("figures_parade") {
            androidx.compose.foundation.layout.FlowRow {
                com.example.domain.model.CadetRank.entries.forEach { r ->
                    val c = s.cadets[r.ordinal * 9 + 4]
                    com.example.ui.components.CadetFigure(c, com.example.ui.components.CadetLook(s.uniform, r), androidx.compose.ui.unit.Dp(200f))
                }
            }
        }
    }
    @Test fun variants() {
        val s = StarterAcademy.create(42)
        val m = com.example.domain.model.UniformConfig()
        val looks = listOf(
            m.copy(headgear = com.example.domain.model.Headgear.KEPI, coat = com.example.domain.model.CoatColor.GRANITE, trim = com.example.domain.model.TrimColor.CRIMSON, trousers = com.example.domain.model.Trousers.GRAY_CRIMSON_STRIPE),
            m.copy(headgear = com.example.domain.model.Headgear.PEAKED_CAP, coat = com.example.domain.model.CoatColor.MIDNIGHT, trim = com.example.domain.model.TrimColor.BRASS, buttons = com.example.domain.model.ButtonStyle.AEGIS_CREST, trousers = com.example.domain.model.Trousers.WHITE),
            m.copy(buttonRows = com.example.domain.model.ButtonRows.SINGLE, buttons = com.example.domain.model.ButtonStyle.SILVER, belts = com.example.domain.model.Belts.BLACK_LEATHER),
        )
        shoot("variants") {
            androidx.compose.foundation.layout.FlowRow {
                looks.forEachIndexed { i, u -> com.example.ui.components.CadetFigure(s.cadets[i * 7], com.example.ui.components.CadetLook(u, com.example.domain.model.CadetRank.CAPTAIN), androidx.compose.ui.unit.Dp(200f)) }
                listOf(com.example.domain.model.FieldCover.BOONIE to com.example.domain.model.FieldPattern.WOODLAND, com.example.domain.model.FieldCover.HELMET to com.example.domain.model.FieldPattern.ARID).forEachIndexed { i, (c, p) ->
                    com.example.ui.components.CadetFigure(s.cadets[30 + i], com.example.ui.components.CadetLook(m.copy(fieldCover = c, fieldPattern = p), com.example.domain.model.CadetRank.SERGEANT, com.example.domain.model.UniformMode.FIELD), androidx.compose.ui.unit.Dp(200f))
                }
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
