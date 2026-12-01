package io.github.kost0806.taskdispenser.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.kost0806.taskdispenser.app.ui.edit.EditScreen
import io.github.kost0806.taskdispenser.app.ui.list.ListScreen
import io.github.kost0806.taskdispenser.app.ui.next.NextScreen
import io.github.kost0806.taskdispenser.app.ui.settings.SettingsScreen
import io.github.kost0806.taskdispenser.core.model.ItemKind

/** 화면 안쪽 Scaffold 들이 시스템 인셋을 이중으로 먹지 않도록 쓰는 빈 인셋. */
val NoInsets = WindowInsets(0, 0, 0, 0)

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    NOW("now", "지금", Icons.Filled.PlayArrow),
    LIST("list", "목록", Icons.AutoMirrored.Filled.List),
    SETTINGS("settings", "설정", Icons.Filled.Settings),
}

private const val EDIT_ROUTE = "edit?id={id}&kind={kind}"

private fun NavHostController.openEditor(id: String? = null, kind: ItemKind = ItemKind.TASK) {
    val kindArg = if (kind == ItemKind.SHOULD_DO) "should_do" else "task"
    navigate(if (id == null) "edit?kind=$kindArg" else "edit?id=$id&kind=$kindArg")
}

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = Tab.entries.any { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = NoInsets,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = Tab.NOW.route, modifier = Modifier.padding(padding)) {
            composable(Tab.NOW.route) {
                NextScreen(
                    onAdd = { kind -> nav.openEditor(kind = kind) },
                    onOpen = { id -> nav.openEditor(id = id) },
                    onOpenList = { nav.navigate(Tab.LIST.route) { launchSingleTop = true } },
                )
            }
            composable(Tab.LIST.route) {
                ListScreen(
                    onAdd = { kind -> nav.openEditor(kind = kind) },
                    onOpen = { id -> nav.openEditor(id = id) },
                )
            }
            composable(Tab.SETTINGS.route) { SettingsScreen() }
            composable(
                route = EDIT_ROUTE,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("kind") {
                        type = NavType.StringType
                        defaultValue = "task"
                    },
                ),
            ) { entry ->
                val id = entry.arguments?.getString("id")
                val kind = if (entry.arguments?.getString("kind") == "should_do") ItemKind.SHOULD_DO else ItemKind.TASK
                EditScreen(id = id, initialKind = kind, onClose = { nav.popBackStack() })
            }
        }
    }
}
