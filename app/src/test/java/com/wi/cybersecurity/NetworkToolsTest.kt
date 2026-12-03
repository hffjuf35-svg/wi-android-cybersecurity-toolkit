package com.wi.cybersecurity

import com.wi.cybersecurity.data.NetworkTools
import org.junit.Assert.*
import org.junit.Test

class NetworkToolsTest {
    @Test fun privateAddressClassification() {
        assertTrue(NetworkTools.isPrivateIpv4("192.168.1.12"))
        assertTrue(NetworkTools.isPrivateIpv4("10.0.0.2"))
        assertTrue(NetworkTools.isPrivateIpv4("172.20.1.1"))
        assertFalse(NetworkTools.isPrivateIpv4("8.8.8.8"))
        assertFalse(NetworkTools.isPrivateIpv4("not-an-ip"))
    }

    @Test fun portParserIsBoundedAndValidatesRange() {
        assertEquals(listOf(22, 80, 443), NetworkTools.parsePorts("22,80,443"))
        assertEquals(listOf(53, 443), NetworkTools.parsePorts("53 443 53"))
        assertThrows(IllegalArgumentException::class.java) { NetworkTools.parsePorts("0") }
        assertThrows(IllegalArgumentException::class.java) { NetworkTools.parsePorts("1,2,3,4,5,6,7,8,9") }
    }
}
