package com.example.license

enum class LicenseTier(val code: Int, val label: String, val rank: Int) {
    STANDARD(0, "Standard", 1),
    PRO(1, "Pro", 2),
    FREE(2, "Free", 0);

    fun allows(required: LicenseTier): Boolean = rank >= required.rank

    companion object {
        fun fromCode(code: Int): LicenseTier? = entries.firstOrNull { it.code == code }
    }
}

enum class LicenseError(val message: String) {
    MISSING("Belum ada lisensi. Masukkan key untuk mengaktifkan."),
    MALFORMED("Format key tidak valid. Gunakan format MZX-XXXX-XXXX."),
    WRONG_DEVICE("Key ini untuk perangkat lain."),
    EXPIRED("Lisensi sudah kedaluwarsa."),
    KEY_NOT_FOUND("Kode lisensi tidak ditemukan."),
    KEY_REVOKED("Kode lisensi telah dinonaktifkan."),
    NETWORK_ERROR("Gagal terhubung ke server. Periksa koneksi internet Anda.")
}

data class LicenseInfo(
    val tier: LicenseTier,
    /** Hari (sejak epoch, UTC) terakhir lisensi berlaku. 0 = seumur hidup. */
    val expiryDay: Long,
    val deviceBound: Boolean,
    val serial: String
) {
    val isLifetime: Boolean get() = expiryDay == 0L

    /**
     * Sisa hari sampai hari terakhir berlaku (0 = berakhir hari ini, UTC).
     * null untuk lisensi seumur hidup.
     */
    fun daysLeft(nowMs: Long): Long? =
        if (isLifetime) null else (expiryDay - nowMs / 86_400_000L).coerceAtLeast(0L)
}

sealed interface LicenseResult {
    data class Valid(val info: LicenseInfo) : LicenseResult
    data class Invalid(val error: LicenseError) : LicenseResult

    val isValid: Boolean get() = this is Valid
}

/**
 * Validasi & normalisasi format Online Short-Key (MZX-XXXX-XXXX).
 */
object LicenseVerifier {
    private val SHORT_KEY_REGEX = Regex("^MZX-[A-Z0-9]{4}-[A-Z0-9]{4}$")

    /**
     * Memeriksa dan menormalisasi kode pendek MZX-XXXX-XXXX.
     * Mengembalikan null bila format tidak sesuai.
     */
    fun normalizeShortKey(raw: String): String? {
        val cleaned = raw.uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (!cleaned.startsWith("MZX") || cleaned.length != 11) return null
        val formatted = "MZX-${cleaned.substring(3, 7)}-${cleaned.substring(7, 11)}"
        return formatted.takeIf { SHORT_KEY_REGEX.matches(it) }
    }

    fun isShortKey(raw: String): Boolean = normalizeShortKey(raw) != null

    /** Bentuk tampilan key yang sudah dinormalisasi: MZX-XXXX-XXXX. */
    fun formatKey(normalized: String): String =
        normalizeShortKey(normalized) ?: normalized.trim().uppercase()
}
