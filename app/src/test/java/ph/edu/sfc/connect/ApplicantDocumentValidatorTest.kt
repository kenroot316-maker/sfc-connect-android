package ph.edu.sfc.connect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import ph.edu.sfc.connect.domain.validation.ApplicantDocumentValidator

class ApplicantDocumentValidatorTest {
    @Test
    fun detectsPdfJpegPngAndWebpFromFileBytes() {
        assertEquals(
            "application/pdf",
            ApplicantDocumentValidator.validate("birth-certificate.pdf", "%PDF-1.7\n".toByteArray()).contentType
        )
        assertEquals(
            "image/jpeg",
            ApplicantDocumentValidator.validate(
                "photo.jpg",
                byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00)
            ).contentType
        )
        assertEquals(
            "image/png",
            ApplicantDocumentValidator.validate(
                "photo.png",
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            ).contentType
        )
        assertEquals(
            "image/webp",
            ApplicantDocumentValidator.validate("photo.webp", "RIFFxxxxWEBP".toByteArray()).contentType
        )
    }

    @Test
    fun addsAnExtensionWhenTheProviderDoesNotSupplyOne() {
        val validated = ApplicantDocumentValidator.validate(
            "scan",
            "%PDF-1.7\n".toByteArray()
        )

        assertEquals("scan.pdf", validated.fileName)
        assertEquals("application/pdf", validated.contentType)
    }

    @Test
    fun stripsPathComponentsAndRejectsMismatchedExtensions() {
        val validated = ApplicantDocumentValidator.validate(
            "../../birth-certificate.pdf",
            "%PDF-1.7\n".toByteArray()
        )
        assertEquals("birth-certificate.pdf", validated.fileName)

        assertThrows(IllegalArgumentException::class.java) {
            ApplicantDocumentValidator.validate(
                "renamed-image.png",
                byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00)
            )
        }
    }

    @Test
    fun rejectsEmptyOversizedAndUnsupportedFiles() {
        assertThrows(IllegalArgumentException::class.java) {
            ApplicantDocumentValidator.validate("empty.pdf", byteArrayOf())
        }
        assertThrows(IllegalArgumentException::class.java) {
            ApplicantDocumentValidator.validate(
                "too-large.pdf",
                ByteArray(ApplicantDocumentValidator.MAX_BYTES + 1)
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ApplicantDocumentValidator.validate("malware.exe", "MZ".toByteArray())
        }
    }
}
