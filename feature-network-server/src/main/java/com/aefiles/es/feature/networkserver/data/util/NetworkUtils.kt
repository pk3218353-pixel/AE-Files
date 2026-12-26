package com.aefiles.es.feature.networkserver.data.util

import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

object NetworkUtils {

    fun getLocalIpAddress(): String? {
        val allIps = getAllLanIps()
        // Prioritize Wi-Fi or Ethernet addresses (e.g. 192.168.x.x, 10.x.x.x, 172.16-31.x.x)
        return allIps.firstOrNull { it.startsWith("192.168.") }
            ?: allIps.firstOrNull { it.startsWith("10.") }
            ?: allIps.firstOrNull { it.startsWith("172.") }
            ?: allIps.firstOrNull()
    }

    fun getAllLanIps(): List<String> {
        val result = mutableListOf<String>()
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = Collections.list(intf.inetAddresses)
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val host = addr.hostAddress ?: continue
                        if (!host.startsWith("127.")) {
                            result.add(host)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }
}
