package com.pesthub.ui.navigation

object Routes {
    const val HOME    = "home"
    const val SCAN    = "scan"
    const val CATALOG = "catalog"
    const val DETAIL  = "detail/{pestLabel}"

    fun detailRoute(label: String) = "detail/$label"
}