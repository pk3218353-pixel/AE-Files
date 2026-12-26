package com.aefiles.es.feature.networkclient.data.protocol

import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.KeyPairGenerator

class SftpClientManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `resolveRemotePath handles base paths and absolute paths`() {
        assertEquals("/", SftpClientManager.resolveRemotePath("", ""))
        assertEquals("/home/alice", SftpClientManager.resolveRemotePath("/home/alice/", "/"))
        assertEquals("/home/alice/docs", SftpClientManager.resolveRemotePath("/home/alice", "docs"))
        assertEquals("/var/log", SftpClientManager.resolveRemotePath("/home/alice", "/var/log"))
    }

    @Test
    fun `ServerConnection displayAddress formats sftp URL cleanly`() {
        val conn = ServerConnection(
            name = "Pi",
            protocol = NetworkProtocol.SFTP,
            host = "192.168.1.50",
            port = 22,
            basePath = "/home/pi"
        )
        assertEquals("sftp://192.168.1.50:22/home/pi", conn.displayAddress)
    }

    @Test
    fun `TOFU verifier pins first host key and rejects changed key`() {
        val store = File(tempFolder.root, "known_hosts.properties")
        val verifier = SftpClientManager.createTofuVerifier(store)

        val gen = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val key1 = gen.generateKeyPair().public
        val key2 = gen.generateKeyPair().public

        assertTrue("First connection should trust and pin host key", verifier.verify("nas.local", 22, key1))
        assertTrue("Subsequent matching key should succeed", verifier.verify("nas.local", 22, key1))
        assertFalse("Changed host key must be rejected", verifier.verify("nas.local", 22, key2))
    }
}
