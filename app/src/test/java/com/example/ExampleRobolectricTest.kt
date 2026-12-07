package com.example

import com.example.ui.navigation.NavRoutes
import com.example.ui.navigation.bottomNavDestinations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun bottomNavIncludesConnectRoute() {
        val routes = bottomNavDestinations.map { it.route }
        assertEquals(
            listOf(NavRoutes.HOME, NavRoutes.CONNECT, NavRoutes.DOWNLOADS, NavRoutes.SETTINGS),
            routes
        )
        assertTrue(routes.contains(NavRoutes.CONNECT))
    }
}
