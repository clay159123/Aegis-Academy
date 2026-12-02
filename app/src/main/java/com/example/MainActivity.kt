package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.WeeklyReport
import com.example.ui.components.AcademyCrest
import com.example.ui.components.hideNavigationBar
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.BriefingDialog
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.CorpsScreen
import com.example.ui.screens.CampusScreen
import com.example.ui.screens.RegaliaPage
import com.example.ui.screens.RegaliaScreen
import com.example.ui.theme.AegisAcademyTheme
import com.example.ui.viewmodel.AcademyViewModel

class MainActivity : ComponentActivity() {
    private val vm: AcademyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.hideNavigationBar()
        setContent { AegisAcademyTheme { AcademyApp(vm) } }
    }

    // Coming back to the game (from the home screen, a notification, or a pop-up) hides the bar again.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.hideNavigationBar()
    }
}

private enum class Tab(val title: String, val icon: ImageVector) {
    COMMAND("Command", Icons.Filled.AccountBalance),
    CAMPUS("Campus", Icons.Filled.Castle),
    ACADEMICS("Academics", Icons.AutoMirrored.Filled.MenuBook),
    CORPS("Corps", Icons.Filled.Groups),
    REGALIA("Regalia", Icons.Filled.MilitaryTech)
}

@Composable
fun AcademyApp(vm: AcademyViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.COMMAND) }
    var regaliaPage by rememberSaveable { mutableStateOf(RegaliaPage.UNIFORM) }
    var openReport by remember { mutableStateOf<WeeklyReport?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(ui.message) {
        ui.message?.let {
            vm.consumeMessage()
            snackbar.showSnackbar(it)
        }
    }

    val game = ui.game
    if (game == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                AcademyCrest(96.dp)
                Spacer(Modifier.height(16.dp))
                Text("AEGIS ACADEMY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    // Between academic years (and when a career begins) the boards take the whole screen.
    val boardUp = ui.freshReport == null && (game.academy.sortingPending || game.academy.appointmentsPending || game.academy.squadLeadersPending)
    if (boardUp) {
        if (game.academy.sortingPending) com.example.ui.screens.CompanySortingScreen(game, onConfirm = vm::sortPlebes)
        else com.example.ui.screens.AppointmentsBoard(game, onConfirm = vm::confirmAppointments)
    } else Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                // Badges: how many things on each tab need a decision
                val due = mapOf(
                    Tab.COMMAND to (if (game.academy.pendingDilemmaId != null) 1 else 0) + game.academy.inbox.size,
                    Tab.CORPS to game.academy.billetReviews.size +
                        com.example.domain.AttritionRules.wavering(game).count { it.counseledTurn != game.academy.turn } +
                        com.example.domain.SpecialtyRules.pending(game).size + com.example.domain.SpecialtyRules.overdue(game).size,
                    Tab.REGALIA to game.academy.reviews.size + (if (com.example.domain.AwardRules.boardInSession(game.academy)) 1 else 0)
                )
                Tab.entries.forEach { t ->
                    val n = due[t] ?: 0
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = {
                            androidx.compose.material3.BadgedBox(badge = { if (n > 0) androidx.compose.material3.Badge { Text(if (n > 9) "9+" else "$n") } }) {
                                Icon(t.icon, contentDescription = if (n > 0) "${t.title}, $n waiting" else null)
                            }
                        },
                        label = { Text(t.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            Tab.COMMAND -> CommandScreen(
                game = game,
                reports = ui.reports,
                contentPadding = padding,
                onAdvance = vm::advanceWeek,
                onResolveDilemma = vm::resolveDilemma,
                onOpenReport = { openReport = it },
                onOpenCorps = { tab = Tab.CORPS },
                onOpenAwards = { tab = Tab.REGALIA; regaliaPage = RegaliaPage.AWARDS },
                onNewCareer = vm::startNewCareer,
                testing = ui.testing,
                onTesting = vm::setTesting,
                onGrantTreasury = vm::grantTreasury,
                onGrantPrestige = vm::grantPrestige,
                onGrantHonor = vm::grantHonor,
                onAnswerInbox = vm::answerInbox,
                onBookEvent = vm::bookEvent,
                onCancelEvent = vm::cancelEvent
            )
            Tab.CAMPUS -> CampusScreen(game, padding, onBuild = vm::build, onRush = vm::rush)
            Tab.ACADEMICS -> com.example.ui.screens.AcademicsTab(game, padding, onSetCore = vm::setCoreHours, onSetTrack = vm::setTrackHours, onResetTrack = vm::resetTrack, onSetRigor = vm::setRigor,
                onHire = vm::hireStaff, onDismissStaff = vm::dismissStaff, onToggleSeminar = vm::toggleSeminar)
            Tab.CORPS -> CorpsScreen(game, padding, onMentor = vm::mentor, onAppoint = vm::appoint, onVacate = vm::vacate,
                onApprove = vm::approveSpecialty, onDeny = vm::denySpecialty, onAssign = vm::assignSpecialty, onSeparate = vm::separate, onCounsel = vm::counsel,
                onTalkWavering = vm::talkWavering, onLighten = vm::lightenLoad, onGrantDenied = vm::grantDenied,
                onSettleBilletReview = vm::settleBilletReview)
            Tab.REGALIA -> RegaliaScreen(
                game, padding, regaliaPage, onPage = { regaliaPage = it },
                onUniform = vm::setUniform, onConfer = vm::confer, onSettleReview = vm::settleReview, onAdjourn = vm::adjournBoard
            )
        }
    }

    // A board has just closed: show its ceremony once
    if (!boardUp && ui.freshReport == null) game.academy.pendingCeremony?.let { c ->
        com.example.ui.components.CeremonyDialog(game, c, onClose = vm::dismissCeremony)
    }

    (ui.freshReport ?: openReport)?.let { r ->
        BriefingDialog(r, onDismiss = { if (ui.freshReport != null) vm.dismissReport() else openReport = null })
    }
}
