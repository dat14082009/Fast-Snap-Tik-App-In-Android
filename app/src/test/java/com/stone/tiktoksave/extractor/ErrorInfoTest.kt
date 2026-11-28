package com.stone.tiktoksave.extractor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ErrorInfoTest {

    @Test
    fun simpleExceptionsMapToTheirKind() {
        assertEquals(ErrorKind.INVALID_LINK, ErrorInfo.from(ExtractorException.InvalidLink()).kind)
        assertEquals(ErrorKind.UNAVAILABLE, ErrorInfo.from(ExtractorException.Unavailable()).kind)
        assertEquals(ErrorKind.NO_MEDIA, ErrorInfo.from(ExtractorException.NoMedia()).kind)
        assertEquals(ErrorKind.NETWORK, ErrorInfo.from(ExtractorException.Network(IOException("x"))).kind)
        assertEquals(ErrorInfo.INVALID_LINK, ErrorInfo(ErrorKind.INVALID_LINK))
    }

    @Test
    fun blockedKeepsTheSiteAndTheTechnicalDetail() {
        val info = ErrorInfo.from(ExtractorException.Blocked("HTTP 403", "Douyin"))
        assertEquals(ErrorKind.BLOCKED, info.kind)
        assertEquals("Douyin", info.site)
        assertEquals("HTTP 403", info.detail)
        val plain = ErrorInfo.from(ExtractorException.Blocked())
        assertEquals("TikTok", plain.site)
        assertEquals("", plain.detail)
    }

    @Test
    fun verificationAndParseKeepTheirSite() {
        val verification = ErrorInfo.from(ExtractorException.VerificationRequired("Douyin"))
        assertEquals(ErrorKind.VERIFICATION, verification.kind)
        assertEquals("Douyin", verification.site)
        val parse = ErrorInfo.from(ExtractorException.Parse("missing itemStruct", "TikTok"))
        assertEquals(ErrorKind.PARSE, parse.kind)
        assertEquals("TikTok", parse.site)
        assertEquals("missing itemStruct", parse.detail)
    }

    @Test
    fun anyOtherThrowableBecomesUnknownWithADiagnosticDetail() {
        val info = ErrorInfo.from(IllegalStateException("boom"))
        assertEquals(ErrorKind.UNKNOWN, info.kind)
        assertTrue(info.detail.contains("IllegalStateException") && info.detail.contains("boom"))
    }

    @Test
    fun backendMessagesStayInEnglish() {
        // The exception messages feed the log, so they must not contain Vietnamese.
        val messages = listOf(
            ExtractorException.InvalidLink(), ExtractorException.Unavailable(), ExtractorException.NoMedia(),
            ExtractorException.Blocked("x"), ExtractorException.VerificationRequired(), ExtractorException.Parse("x")
        ).map { it.message.orEmpty() }
        val vietnamese = Regex("[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]", RegexOption.IGNORE_CASE)
        assertTrue(messages.joinToString("\n"), messages.none { vietnamese.containsMatchIn(it) })
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
