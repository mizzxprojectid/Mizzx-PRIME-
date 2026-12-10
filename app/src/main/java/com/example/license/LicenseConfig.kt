package com.example.license

/** Konfigurasi lisensi online (MZX-XXXX-XXXX). */
object LicenseConfig {
    /** Toleransi mundur jam (ms) sebelum dianggap manipulasi jam. */
    const val CLOCK_ROLLBACK_TOLERANCE_MS = 24L * 60 * 60 * 1000

    /** Tautan WhatsApp resmi untuk pemesanan key/lisensi. */
    const val ORDER_WHATSAPP_URL = "https://wa.me/message/2ZEKXHODTY3TG1"
}
