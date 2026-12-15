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
        const val ARG_KEYWORD = "keyword"
        const val ROUTE = "viewer?${ARG_DIARY_ID}={${ARG_DIARY_ID}}&${ARG_KEYWORD}={${ARG_KEYWORD}}"

        /**
         * [keyword] 是从搜索页带过来的关键词，阅读页据此高亮并支持在多处匹配间跳转；
         * 从首页 / 标签页进入时不传。
         */
        fun createRoute(diaryId: Long, keyword: String = ""): String {
            // URLEncoder 把空格编码成 '+'，而路由参数按 Uri 解码不会把 '+' 还原成空格，
            // 关键词里带空格时会在阅读页显示成加号，所以这里换回 %20
            val encodedKeyword = java.net.URLEncoder.encode(keyword, "UTF-8").replace("+", "%20")
            return "viewer?$ARG_DIARY_ID=$diaryId&$ARG_KEYWORD=$encodedKeyword"
        }
    }
    data object Search : Screen("search")
    data object Tags : Screen("tags")
    data object TaggedDiaries : Screen("tagged_diaries") {
        const val ARG_TAG_ID = "tagId"
        const val ARG_TAG_NAME = "tagName"
        const val ROUTE = "tagged_diaries?${ARG_TAG_ID}={${ARG_TAG_ID}}&${ARG_TAG_NAME}={${ARG_TAG_NAME}}"
        fun createRoute(tagId: Long, tagName: String): String {
            val encodedName = java.net.URLEncoder.encode(tagName, "UTF-8")
            return "tagged_diaries?$ARG_TAG_ID=$tagId&$ARG_TAG_NAME=$encodedName"
        }
    }
    data object Settings : Screen("settings")
    data object Statistics : Screen("statistics")
    data object Trash : Screen("trash")
}
