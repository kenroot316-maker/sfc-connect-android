package ph.edu.sfc.connect.domain.validation

/**
 * Validates applicant documents using their bytes, not the provider-supplied
 * MIME type. The API performs its own independent validation; this is an
 * early client-side guard for clarity and resource protection.
 */
object ApplicantDocumentValidator {
    const val MAX_BYTES: Int = 5 * 1024 * 1024

    data class ValidatedDocument(
        val fileName: String,
        val contentType: String
    )

    fun validate(fileName: String, bytes: ByteArray): ValidatedDocument {
        require(bytes.isNotEmpty()) { "The selected document is empty." }
        require(bytes.size <= MAX_BYTES) { "The document must be 5 MiB or smaller." }

        val contentType = when {
            bytes.startsWith(byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D)) ->
                "application/pdf"
            bytes.startsWith(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())) ->
                "image/jpeg"
            bytes.startsWith(
                byteArrayOf(
                    0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
                )
            ) -> "image/png"
            bytes.size >= 12 &&
                bytes.ascii(0, 4) == "RIFF" &&
                bytes.ascii(8, 12) == "WEBP" -> "image/webp"
            else -> throw IllegalArgumentException(
                "The file contents are not a supported PDF, JPG, PNG, or WebP document."
            )
        }

        val extension = when (contentType) {
            "application/pdf" -> "pdf"
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            else -> "webp"
        }
        val allowedExtensions = when (contentType) {
            "application/pdf" -> setOf("pdf")
            "image/jpeg" -> setOf("jpg", "jpeg")
            "image/png" -> setOf("png")
            else -> setOf("webp")
        }

        val originalName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\u0000-\\u001F\\u007F\"\\\\/]"), "_")
            .trim()
            .take(180)
            .ifBlank { "applicant-document" }
        val suppliedExtension = originalName.substringAfterLast('.', "").lowercase()

        require(
            suppliedExtension.isBlank() || suppliedExtension in allowedExtensions
        ) { "The file extension does not match its actual contents." }

        val safeName = if (suppliedExtension.isBlank()) {
            "$originalName.$extension"
        } else {
            originalName
        }
        return ValidatedDocument(safeName, contentType)
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun ByteArray.ascii(start: Int, end: Int): String =
        copyOfRange(start, end).toString(Charsets.US_ASCII)
}
