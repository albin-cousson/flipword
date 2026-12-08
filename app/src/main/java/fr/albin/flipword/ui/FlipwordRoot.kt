package fr.albin.flipword.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import fr.albin.flipword.data.AppState
import fr.albin.flipword.data.Deck
import fr.albin.flipword.ui.screens.HomeScreen
import fr.albin.flipword.ui.screens.MeScreen
import fr.albin.flipword.ui.screens.SessionScreen
import fr.albin.flipword.ui.screens.SummaryScreen
import fr.albin.flipword.ui.screens.TestResultScreen
import fr.albin.flipword.ui.screens.TestScreen
import fr.albin.flipword.ui.screens.WelcomeScreen
import fr.albin.flipword.ui.screens.WordsScreen
import fr.albin.flipword.ui.theme.FlipwordTheme

/**
 * One activity, no navigation library: full-screen flows (test, result, session) sit above the
 * three-tab scaffold, and system Back always closes the top-most one.
 */
@Composable
fun FlipwordRoot(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    val deck by vm.deck.collectAsState()
    FlipwordTheme(state?.theme ?: fr.albin.flipword.data.ThemeMode.SYSTEM) {
        val s = state
        val d = deck
        if (s == null || d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Screens(vm, s, d)
        }
    }
}

private enum class Layer { WELCOME, TEST, RESULT, SESSION, SUMMARY, MAIN }

@Composable
private fun Screens(vm: AppViewModel, s: AppState, deck: Deck) {
    val test by vm.test.collectAsState()
    val result by vm.testResult.collectAsState()
    val session by vm.session.collectAsState()
    val today by vm.today.collectAsState()

    val layer = when {
        test != null -> Layer.TEST
        result != null -> Layer.RESULT
        !s.placementDone -> Layer.WELCOME
        session?.finished == true -> Layer.SUMMARY
        session != null -> Layer.SESSION
        else -> Layer.MAIN
    }

    AnimatedContent(
        targetState = layer,
        transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 14 }) togetherWith fadeOut(tween(160)) },
        label = "layer",
    ) { l ->
        when (l) {
            Layer.WELCOME -> WelcomeScreen(onStart = vm::startPlacement)
            Layer.TEST -> test?.let { t ->
                var confirmLeave by remember { mutableStateOf(false) }
                BackHandler { confirmLeave = true }
                TestScreen(t, onYesNo = vm::answerYesNo, onChoice = vm::answerChoice, onGap = vm::answerGap, confirmLeave = confirmLeave,
                    onAskLeave = { confirmLeave = true }, onLeave = { confirmLeave = false; vm.cancelTest() }, onStay = { confirmLeave = false })
            }
            Layer.RESULT -> result?.let { r ->
                BackHandler { if (s.placementDone) vm.dismissResult() else vm.acceptLevel(r.result) }
                TestResultScreen(r, onAccept = vm::acceptLevel, onDone = vm::dismissResult, onStudy = { vm.dismissResult(); vm.startSession() })
            }
            Layer.SESSION -> session?.let { ses ->
                BackHandler { vm.closeSession() }
                SessionScreen(ses, s, onAnswer = vm::answer, onPeek = vm::peek, onSpeak = vm::speak, onClose = vm::closeSession)
            }
            Layer.SUMMARY -> session?.let { ses ->
                BackHandler { vm.closeSession() }
                SummaryScreen(ses, s, deck, today, onMore = { vm.closeSession(); vm.startSession() }, onDone = vm::closeSession,
                    onTest = { vm.closeSession(); vm.startLevelUp() })
            }
            Layer.MAIN -> MainTabs(vm, s, deck, today)
        }
    }
}

@Composable
private fun MainTabs(vm: AppViewModel, s: AppState, deck: Deck, today: Long) {
    val tab by vm.tab.collectAsState()
    val wordsKnown by vm.wordsKnown.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    if (tab != Tab.LEARN) BackHandler { vm.selectTab(Tab.LEARN) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = fr.albin.flipword.ui.theme.Flip.colors.stoneDark) {
                TabItem(tab == Tab.LEARN, "Expedition", Icons.Rounded.Explore, Icons.Outlined.Explore) { vm.selectTab(Tab.LEARN) }
                TabItem(tab == Tab.WORDS, "Finds", Icons.Rounded.Diamond, Icons.Outlined.Diamond) { vm.selectTab(Tab.WORDS) }
                TabItem(tab == Tab.ME, "Journal", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook) { vm.selectTab(Tab.ME) }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                Tab.LEARN -> HomeScreen(s, deck, today, onStart = { vm.startSession() },
                    onTest = vm::startLevelUp, onOpenBox = vm::openBox)
                Tab.WORDS -> WordsScreen(s, deck, today, known = wordsKnown, onKnownChange = vm::setWordsKnown, onSpeak = vm::speak, onSendBack = vm::sendBack,
                    onAdd = vm::addWord, onRemove = vm::removeWord)
                Tab.ME -> MeScreen(s, deck, today, vm)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(selected: Boolean, label: String, on: ImageVector, off: ImageVector, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(if (selected) on else off, contentDescription = null) },
        label = { Text(label) },
    )
}
