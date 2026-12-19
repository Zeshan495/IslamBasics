package com.islambasics.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.islambasics.app.core.Updater
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

object Routes {
    const val HOME = "home"
    const val DUAS = "duas"
    const val TOPIC = "topic/{id}"
    const val DUA = "dua/{id}"
    const val MEMORISE = "memorise/{id}"
    const val TASBEEH = "tasbeeh"
    const val SETTINGS = "settings"
    const val QIBLA = "qibla"

    fun topic(id: String) = "topic/$id"
    fun dua(id: String) = "dua/$id"
    fun memorise(id: String) = "memorise/$id"
}

private fun NavHostController.back() {
    if (previousBackStackEntry != null) popBackStack()
}

/** Root of the UI: theme + RTL + in-app text size + navigation. */
@Composable
fun IslamBasicsApp() {
    // Quietly look for a new GitHub release once per launch.
    LaunchedEffect(Unit) { Updater.checkOnce() }
    IslamTheme {
        val base = LocalDensity.current
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalDensity provides Density(base.density, base.fontScale * LearningProgress.textScale),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = AppColors.Cream) {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = Routes.HOME) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            onTopic = { nav.navigate(Routes.topic(it)) },
                            onDuas = { nav.navigate(Routes.DUAS) },
                            onTasbeeh = { nav.navigate(Routes.TASBEEH) },
                            onSettings = { nav.navigate(Routes.SETTINGS) },
                            onQibla = { nav.navigate(Routes.QIBLA) },
                        )
                    }
                    composable(Routes.TOPIC) { entry ->
                        TopicScreen(
                            topicId = entry.arguments?.getString("id").orEmpty(),
                            onBack = { nav.back() },
                            onOpenDua = { nav.navigate(Routes.dua(it)) },
                            onMemorise = { nav.navigate(Routes.memorise(it)) },
                            onNextTopic = { next ->
                                nav.back()
                                nav.navigate(Routes.topic(next))
                            },
                        )
                    }
                    composable(Routes.QIBLA) {
                        QiblaScreen(onBack = { nav.back() })
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(onBack = { nav.back() })
                    }
                    composable(Routes.TASBEEH) {
                        TasbeehScreen(
                            onBack = { nav.back() },
                            onOpenDua = { nav.navigate(Routes.dua(it)) },
                        )
                    }
                    composable(Routes.DUAS) {
                        DuaListScreen(
                            onBack = { nav.back() },
                            onOpenDua = { nav.navigate(Routes.dua(it)) },
                        )
                    }
                    composable(Routes.DUA) { entry ->
                        DuaScreen(
                            duaId = entry.arguments?.getString("id").orEmpty(),
                            startTab = 0,
                            onBack = { nav.back() },
                        )
                    }
                    composable(Routes.MEMORISE) { entry ->
                        DuaScreen(
                            duaId = entry.arguments?.getString("id").orEmpty(),
                            startTab = 1,
                            onBack = { nav.back() },
                        )
                    }
                }
            }
        }
    }
}
