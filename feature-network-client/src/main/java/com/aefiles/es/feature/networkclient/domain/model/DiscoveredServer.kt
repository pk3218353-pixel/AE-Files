package com.aefiles.es.feature.networkclient.domain.model

data class DiscoveredServer(
    val id: String,
    val host: String,
    val name: String,
    val protocol: NetworkProtocol,
    val port: Int,
    val serviceDescription: String,
    val isReachable: Boolean = true,
    val discoveredTime: Long = System.currentTimeMillis()
)
