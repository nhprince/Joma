package com.drdisagree.teledrive.core.transfer

/**
 * VERIFIED means every plaintext byte in every uploaded piece was read back and matched.
 * SAMPLED means only a prefix matched; it must never authorize deletion of a local source.
 */
enum class UploadCheck { VERIFIED, SAMPLED, DAMAGED, UNVERIFIED }
