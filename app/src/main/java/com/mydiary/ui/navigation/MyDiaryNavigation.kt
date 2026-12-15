package com.mydiary.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.mydiary.ui.screen.editor.DiaryEditorScreen
import com.mydiary.ui.screen.home.HomeScreen
import com.mydiary.ui.screen.search.SearchScreen
import com.mydiary.ui.screen.settings.SettingsScreen
import com.mydiary.ui.screen.statistics.StatisticsScreen
import com.mydiary.ui.screen.tags.TaggedDiariesScreen
import com.mydiary.ui.screen.tags.TagsScreen
import com.mydiary.ui.screen.trash.TrashScreen
import com.mydiary.ui.screen.viewer.DiaryViewerScreen

@Composable
fun MyDiaryNavigation(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Determine if the bottom bar should be shown
    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Search.route,
        Screen.Tags.route,
        Screen.Settings.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                MyDiaryBottomBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onDiaryClick = { diaryId ->
                        navController.navigate(Screen.Viewer.createRoute(diaryId = diaryId))
                    },
                    onCreateDiary = { date ->
                        navController.navigate(Screen.Editor.createRoute(date = date))
                    }
                )
            }

            composable(
                route = Screen.Editor.ROUTE,
                arguments = listOf(
                    navArgument(Screen.Editor.ARG_DIARY_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument(Screen.Editor.ARG_DATE) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                DiaryEditorScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.Viewer.ROUTE,
                arguments = listOf(
                    navArgument(Screen.Viewer.ARG_DIARY_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument(Screen.Viewer.ARG_KEYWORD) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                // 从搜索页进来时带关键词，阅读页据此高亮；其它入口为空
                val keyword = backStackEntry.arguments?.getString(Screen.Viewer.ARG_KEYWORD).orEmpty()
                DiaryViewerScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { diaryId ->
                        navController.navigate(Screen.Editor.createRoute(diaryId = diaryId))
                    },
                    keyword = keyword
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    onDiaryClick = { diaryId, keyword ->
                        navController.navigate(Screen.Viewer.createRoute(diaryId = diaryId, keyword = keyword))
                    }
                )
            }

            composable(Screen.Tags.route) {
                TagsScreen(
                    onTagClick = { tagId, tagName ->
                        navController.navigate(Screen.TaggedDiaries.createRoute(tagId, tagName))
                    }
                )
            }

            composable(
                route = Screen.TaggedDiaries.ROUTE,
                arguments = listOf(
                    navArgument(Screen.TaggedDiaries.ARG_TAG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument(Screen.TaggedDiaries.ARG_TAG_NAME) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                TaggedDiariesScreen(
                    onBack = { navController.popBackStack() },
                    onDiaryClick = { diaryId ->
                        navController.navigate(Screen.Viewer.createRoute(diaryId = diaryId))
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToStatistics = {
                        navController.navigate(Screen.Statistics.route)
                    },
                    onNavigateToTrash = {
                        navController.navigate(Screen.Trash.route)
                    }
                )
            }

            composable(Screen.Trash.route) {
                TrashScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Statistics.route) {
                StatisticsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
