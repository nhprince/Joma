package com.drdisagree.teledrive.core.media

/**
 * Lightweight ISO BMFF `ftyp` header validator for HEIF/HEIC/AVIF media (`CORE-06`).
 *
 * Inspects only the leading box header (typically 16–64 bytes) so invalid or disguised files are
 * rejected before invoking platform image decoders.
 */
object HeicValidator {

    private const val MIN_FTYP_SIZE = 16
    private val SUPPORTED_BRANDS = setOf(
        "heic", "heix", "hevc", "hevx",
        "heim", "heis", "hevm", "hevs",
        "mif1", "msf1",
        "avif", "avis"
    )

    fun isValidHeader(header: ByteArray): Boolean {
        if (header.size < MIN_FTYP_SIZE) return false
        val boxSize = readUInt32BE(header, 0)
        if (boxSize < MIN_FTYP_SIZE || (boxSize != 0L && boxSize > 4096L)) return false
        val boxType = header.decodeToString(4, 8)
        if (boxType != "ftyp") return false

        val majorBrand = header.decodeToString(8, 12).lowercase()
        if (majorBrand in SUPPORTED_BRANDS) return true

        val limit = minOf(header.size, boxSize.toInt())
        var offset = 16
        while (offset + 4 <= limit) {
            val brand = header.decodeToString(offset, offset + 4).lowercase()
            if (brand in SUPPORTED_BRANDS) return true
            offset += 4
        }
        return false
    }

    private fun readUInt32BE(bytes: ByteArray, offset: Int): Long =
        ((bytes[offset].toLong() and 0xFFL) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFFL) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFFL) shl 8) or
            (bytes[offset + 3].toLong() and 0xFFL)
}
