package com.supershade.util

/**
 * Marketing name for a `WifiInfo.getWifiStandard()` value (ScanResult.WIFI_STANDARD_*), or null
 * for old or unknown standards. Wi-Fi 6 on the 6 GHz band is sold as 6E.
 */
fun wifiGenerationLabel(standard: Int, frequencyMhz: Int): String? = when (standard) {
    4 -> "Wi-Fi 4"
    5 -> "Wi-Fi 5"
    6 -> if (frequencyMhz > 5925) "Wi-Fi 6E" else "Wi-Fi 6"
    8 -> "Wi-Fi 7" // 7 is 802.11ad (60 GHz), not Wi-Fi 7.
    else -> null
}
