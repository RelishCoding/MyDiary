package com.mydiary.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Editor : Screen("editor") {
        const val ARG_DIARY_ID = "diaryId"
        const val ARG_DATE = "date"
        const val ROUTE = "editor?${ARG_DIARY_ID}={${ARG_DIARY_ID}}&${ARG_DATE}={${ARG_DATE}}"
        fun createRoute(diaryId: Long? = null, date: String? = null): String {
            val id = diaryId ?: -1L
            val d = date ?: ""
            return "editor?$ARG_DIARY_ID=$id&$ARG_DATE=$d"
        }
    }
    data object Viewer : Screen("viewer") {
        const val ARG_DIARY_ID = "diaryId"
        const val ROUTE = "viewer?${ARG_DIARY_ID}={${ARG_DIARY_ID}}"
        fun createRoute(diaryId: Long): String = "viewer?$ARG_DIARY_ID=$diaryId"
    }
    data object Search : Screen("search")
    data object Tags : Screen("tags")
    data object Settings : Screen("settings")
}
