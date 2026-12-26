package com.aefiles.es.feature.networkserver.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FtpServerConfigTest {

    @Test
    fun `default config disables anonymous and write access`() {
        val config = FtpServerConfig(rootFolderPath = "/tmp")
        assertFalse(config.anonymousAccess)
        assertFalse(config.allowWrite)
        assertEquals(2121, config.port)
    }
}
