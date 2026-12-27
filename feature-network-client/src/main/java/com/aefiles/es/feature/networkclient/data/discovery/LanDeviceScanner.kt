package com.aefiles.es.feature.networkclient.data.discovery

import com.aefiles.es.feature.networkclient.domain.model.DiscoveredServer
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ScanProgress {
    data class Scanning(val progress: Float, val statusMessage: String, val foundSoFar: List<DiscoveredServer>) : ScanProgress
    data class Completed(val devices: List<DiscoveredServer>, val message: String) : ScanProgress
}

@Singleton
class LanDeviceScanner @Inject constructor() {

    fun scanNetwork(): Flow<ScanProgress> = flow {
        val localIps = getLocalIpAddresses()
        if (localIps.isEmpty()) {
            emit(ScanProgress.Completed(emptyList(), "No active Wi-Fi / LAN network detected"))
            return@flow
        }

        val discoveredList = mutableListOf<DiscoveredServer>()
        val primaryIp = localIps.first()
        val subnetBase = primaryIp.substringBeforeLast(".") + "."

        emit(ScanProgress.Scanning(0.05f, "Scanning subnet " + subnetBase + "0/24...", emptyList()))

        val totalHosts = 254
        val batchSize = 32

        for (start in 1..totalHosts step batchSize) {
            val end = (start + batchSize - 1).coerceAtMost(totalHosts)
            val batchResults = withContext(Dispatchers.IO) {
                (start..end).map { hostNum ->
                    val targetIp = subnetBase + hostNum
                    async {
                        probeHost(targetIp, isSelf = targetIp == primaryIp)
                    }
                }.awaitAll().flatten()
            }

            if (batchResults.isNotEmpty()) {
                discoveredList.addAll(batchResults)
            }

            val progress = end.toFloat() / totalHosts.toFloat()
            emit(ScanProgress.Scanning(progress, "Probing " + subnetBase + "1 - " + subnetBase + end + "...", discoveredList.toList()))
        }

        emit(ScanProgress.Completed(discoveredList.toList(), "Discovered " + discoveredList.size + " service(s) on " + subnetBase + "*"))
    }.flowOn(Dispatchers.IO)

    private fun probeHost(ip: String, isSelf: Boolean): List<DiscoveredServer> {
        val portsToProbe = listOf(
            Triple(445, NetworkProtocol.SMB, "Windows SMB / Samba (Port 445)"),
            Triple(139, NetworkProtocol.SMB, "NetBIOS SMB (Port 139)"),
            Triple(21, NetworkProtocol.FTP, "FTP Server (Port 21)"),
            Triple(2121, NetworkProtocol.FTP, "AeFiles FTP (Port 2121)"),
            Triple(8080, NetworkProtocol.WEBDAV, "WebDAV / HTTP (Port 8080)"),
            Triple(22, NetworkProtocol.SFTP, "SSH / SFTP (Port 22)")
        )

        val openServices = portsToProbe.filter { (port, _, _) ->
            isPortOpen(ip, port, timeoutMs = 350)
        }
        if (openServices.isEmpty()) return emptyList()

        // Prefer SMB port 445 over legacy NetBIOS port 139 when both are open on the same host.
        val filteredServices = if (openServices.any { it.first == 445 }) {
            openServices.filterNot { it.first == 139 }
        } else {
            openServices
        }

        val hostName = try {
            val addr = InetAddress.getByName(ip)
            val canonical = addr.canonicalHostName
            if (!canonical.equals(ip, ignoreCase = true) && canonical.isNotBlank()) {
                canonical.substringBefore(".")
            } else {
                val h = addr.hostName
                if (!h.equals(ip, ignoreCase = true) && h.isNotBlank()) h else ip
            }
        } catch (e: Exception) {
            ip
        }

        return filteredServices.map { (port, protocol, serviceDesc) ->
            val displayName = if (hostName != ip) {
                hostName
            } else {
                when (protocol) {
                    NetworkProtocol.SMB -> "SMB Host ($ip)"
                    NetworkProtocol.FTP -> "FTP Host ($ip)"
                    NetworkProtocol.WEBDAV -> "WebDAV Host ($ip)"
                    NetworkProtocol.SFTP -> "SFTP / SSH Host ($ip)"
                }
            }

            DiscoveredServer(
                id = "disc_" + ip.replace('.', '_') + "_" + port,
                host = ip,
                name = displayName,
                protocol = protocol,
                port = port,
                serviceDescription = serviceDesc,
                isReachable = true
            )
        }
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun getLocalIpAddresses(): List<String> {
        val result = mutableListOf<Pair<Boolean, String>>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val isWifi = intf.name.startsWith("wlan", ignoreCase = true)
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress
                        if (host != null && (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172."))) {
                            result.add(isWifi to host)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
        return result.sortedByDescending { it.first }.map { it.second }.distinct()
    }
}
