package com.supershade.domain.system

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiShellParserTest {
    @Test fun `scan results keep the strongest of each named network`() {
        val out = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
          aa:bb:cc:dd:ee:01       5180    -60(0:-61/1:-62)    2.345    Home Net                             [WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]
          aa:bb:cc:dd:ee:02       2412    -40                 >1000.0  Home Net                             [RSN-PSK+SAE-CCMP][ESS]
          aa:bb:cc:dd:ee:03       2412    -70                 1.0      Cafe                                 [ESS]
          aa:bb:cc:dd:ee:04       2412    -30                 1.0                                           [ESS]
        """.trimIndent()
        assertEquals(
            listOf(WifiNetwork("Home Net", -40, WifiSecurity.WPA2), WifiNetwork("Cafe", -70, WifiSecurity.OPEN)),
            parseScanResults(out),
        )
    }

    @Test fun `saved networks map names to ids`() {
        val out = "Network Id      SSID                         Security type\n0            Home Net        wpa2-psk\n12           Cafe            open"
        assertEquals(mapOf("Home Net" to 0, "Cafe" to 12), parseSavedNetworks(out))
    }
}
