package com.example.concurrent

import kotlinx.coroutines.runBlocking
import kotlin.time.measureTimedValue

fun main() = runBlocking {
    val service = DashboardService()

    val sequential = measureTimedValue { getSequentialDashboard(1) }
    val concurrent = measureTimedValue { service.getUserDashboard(1) }
    check(sequential.value == concurrent.value) {
        "Both versions should return the same dashboard."
    }

    val dashboard = concurrent.value
    println("User: ${dashboard.profile.name}")
    println("Orders: ${dashboard.orders.size}")
    println("Total spent: ${dashboard.totalSpent}")
    println("Sequential: ${sequential.duration.inWholeMilliseconds} ms")
    println("Concurrent: ${concurrent.duration.inWholeMilliseconds} ms")

    val batch = measureTimedValue { service.getMultipleDashboards((1..5).toList()) }
    println("Fetched ${batch.value.size} dashboards in ${batch.duration.inWholeMilliseconds} ms")
}

private suspend fun getSequentialDashboard(userId: Int): UserDashboard {
    val profile = ExternalServices.fetchUserProfile(userId)
    val orders = ExternalServices.fetchOrders(userId)
    val recommendations = ExternalServices.fetchRecommendations(userId)
    return UserDashboard(profile, orders, recommendations, orders.sumOf { it.amount })
}