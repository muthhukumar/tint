package dev.tint.reference

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.tint.Dock
import dev.tint.DockItem
import dev.tint.Icons
import dev.tint.NoticeHost
import dev.tint.StackHost
import dev.tint.Tint
import dev.tint.TintTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val state = remember { AppState.create(context) }
            val systemDark = isSystemInDarkTheme()
            val config = if (state.followSystem) state.config.copy(dark = systemDark) else state.config
            DisposableEffect(config.dark) {
                val style = if (config.dark) SystemBarStyle.dark(AColor.TRANSPARENT)
                else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            TintTheme(config) { App(state) }
        }
    }
}

@Composable
fun App(state: AppState) {
    val overlayOpen = state.createOpen || state.payOpen || state.lockOpen || state.menuFor != null || state.signOutOpen
    LaunchedEffect(state.workRun) { state.workRun?.let { (_, fails) -> playWork(fails) { state.work = it } } }
    Box(Modifier.fillMaxSize().background(Tint.colors.bg)) {
        // While a sheet or dialog is open, the pages behind it are hidden from accessibility.
        Box(Modifier.fillMaxSize().then(if (overlayOpen) Modifier.clearAndSetSemantics {} else Modifier)) {
        StackHost(state.pages) { route ->
            when (route) {
                Route.Tabs -> Tabs(state)
                is Route.ThingPage -> ThingPage(state, route.id)
                Route.Privacy -> PrivacyPage(state)
                Route.Calendar -> CalendarPage(state)
                Route.Insights -> InsightsPage(state)
                Route.Chat -> ChatPage(state)
                Route.Components -> ComponentsPage(state)
            }
        }
        }
        // App-wide layers, above every page.
        CreateSheet(state)
        PaySheet(state)
        LockSheet(state)
        ThingMenu(state)
        SignOutDialog(state)
        NoticeHost(state.notices)
    }
}

@Composable
private fun Tabs(state: AppState) {
    val motion = Tint.motion
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            state.tab,
            transitionSpec = { fadeIn(motion.page()) togetherWith fadeOut(motion.page()) },
            label = "tabs",
        ) { t ->
            when (t) {
                0 -> TodayScreen(state)
                1 -> InboxScreen(state)
                else -> YouScreen(state)
            }
        }
        Dock(
            items = listOf(DockItem(Icons.Home, "Today"), DockItem(Icons.Inbox, "Inbox"), DockItem(Icons.User, "You")),
            selected = state.tab,
            onSelect = { state.tab = it },
            onPlus = { state.createOpen = true },
            work = state.work,
            onWork = { state.push(Route.Components) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 14.dp),
        )
    }
}
