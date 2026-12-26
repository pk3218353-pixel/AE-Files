package com.aefiles.es.feature.localfiles.data.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsbOtgPathTest {

    @Test
    fun `normalizeUsbPath strips traversal and duplicate slashes`() {
        assertEquals("/", UsbOtgManager.normalizeUsbPath(""))
        assertEquals("/", UsbOtgManager.normalizeUsbPath("///..//."))
        assertEquals("/DCIM/Camera", UsbOtgManager.normalizeUsbPath("DCIM//./Camera/"))
        assertEquals("/docs/file.txt", UsbOtgManager.normalizeUsbPath("\\docs\\..\\file.txt"))
    }

    @Test
    fun `parentUsbPath traverses cleanly to root and stops`() {
        assertNull(UsbOtgManager.parentUsbPath("/"))
        assertEquals("/", UsbOtgManager.parentUsbPath("/DCIM"))
        assertEquals("/DCIM", UsbOtgManager.parentUsbPath("/DCIM/Camera"))
    }
}
