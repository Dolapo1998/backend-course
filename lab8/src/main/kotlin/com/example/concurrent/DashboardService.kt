package com.example.concurrent

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class DashboardService {
    suspend fun getUserDashboard(userId: Int): UserDashboard = coroutineScope {
        val profile = async { ExternalServices.fetchUserProfile(userId) }
        val orders = async { ExternalServices.fetchOrders(userId) }
        val recommendations = async { ExternalServices.fetchRecommendations(userId) }

        val orderList = orders.await()
        UserDashboard(
            profile = profile.await(),
            orders = orderList,
            recommendations = recommendations.await(),
            totalSpent = orderList.sumOf { it.amount }
        )
    }

    suspend fun getMultipleDashboards(userIds: List<Int>): List<UserDashboard> =
        coroutineScope {
            userIds.map { userId -> async { getUserDashboard(userId) } }.awaitAll()
        }
}