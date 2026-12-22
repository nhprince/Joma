package com.drdisagree.teledrive.core.logging

/**
 * Strips sensitive identifiers (tokens, secrets, real chat IDs, OS user paths, phone numbers,
 * emails) from diagnostic logs before they leave the device.
 */
object DiagnosticRedactor {

    private val SECRET_PARAM = Regex(
        """(?i)\b(token|api_hash|api_id|secret|password|passphrase|authorization|bearer|key)(\s*[:=]\s*)(?:"[^"]*"|'[^']*'|[^\s,;&)]+)"""
    )
    private val BEARER_HEADER = Regex("""(?i)\bBearer\s+[A-Za-z0-9\-._~+/]+=*""")
    private val CHAT_ID = Regex("""(?i)\b(chat(?:Id)?\s*[:=]\s*)(-?\d{5,})\b""")
    private val WINDOWS_USER_PATH = Regex("""([A-Za-z]:\\Users\\)[^\\/\s]+""")
    private val UNIX_USER_PATH = Regex("""(/(?:home|Users)/)[^/\s]+""")
    private val PHONE_NUMBER = Regex("""(?<!\w)\+\d{7,15}\b""")
    private val EMAIL = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")

    fun redact(text: String): String = text
        .replace(BEARER_HEADER, "Bearer [REDACTED]")
        .replace(SECRET_PARAM) { "${it.groupValues[1]}${it.groupValues[2]}[REDACTED]" }
        .replace(CHAT_ID) { "${it.groupValues[1]}[REDACTED]" }
        .replace(WINDOWS_USER_PATH) { "${it.groupValues[1]}[USER]" }
        .replace(UNIX_USER_PATH) { "${it.groupValues[1]}[USER]" }
        .replace(PHONE_NUMBER, "[PHONE]")
        .replace(EMAIL, "[EMAIL]")
}
