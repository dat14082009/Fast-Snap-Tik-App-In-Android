package com.stone.tiktoksave.extractor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkParserTest {

    private val douyinShareText =
        "0.51 复制打开抖音，看看【坏了（11.27）的作品】今天喝了奶茶啊 吃了泡芙啊 但是还是忍不住对你心动... " +
            "https://v.douyin.com/tJC1Wv7-oGg/ :6pm q@E.hb 01/05 jPx:/ "

    // ---- Douyin share text ----

    @Test
    fun extractsTheLinkFromARealDouyinShareText() {
        assertEquals("https://v.douyin.com/tJC1Wv7-oGg/", LinkParser.findSupportedUrl(douyinShareText))
        assertEquals("https://v.douyin.com/tJC1Wv7-oGg/", LinkParser.findDouyinUrl(douyinShareText))
        assertNull(LinkParser.findTikTokUrl(douyinShareText))
    }

    @Test
    fun dropsTheCodeGluedRightAfterTheLink() {
        assertEquals(
            "https://v.douyin.com/tJC1Wv7-oGg/",
            LinkParser.findSupportedUrl("0.51 复制打开抖音https://v.douyin.com/tJC1Wv7-oGg/:6pm q@E.hb jPx:/")
        )
        assertEquals(
            "https://v.douyin.com/tJC1Wv7-oGg",
            LinkParser.findSupportedUrl("https://v.douyin.com/tJC1Wv7-oGg:6pm")
        )
    }

    @Test
    fun stopsAtChineseTextAttachedToTheLink() {
        assertEquals(
            "https://v.douyin.com/tJC1Wv7-oGg/",
            LinkParser.findSupportedUrl("看看这个https://v.douyin.com/tJC1Wv7-oGg/复制此链接，打开Dou音搜索")
        )
    }

    @Test
    fun keepsColonsThatBelongToTheQueryString() {
        val url = "https://www.douyin.com/video/7123456789?previous_page=app_code_link&t=12:30"
        assertEquals(url, LinkParser.findSupportedUrl("看看 $url 好看"))
    }

    // ---- TikTok share text ----

    @Test
    fun extractsATikTokShortLinkAndTrimsTrailingPunctuation() {
        assertEquals("https://vm.tiktok.com/ZMabc123/", LinkParser.findSupportedUrl("Look at this https://vm.tiktok.com/ZMabc123/)."))
        assertEquals("https://www.tiktok.com/@user/video/7234567890123456789", LinkParser.findTikTokUrl("watch: https://www.tiktok.com/@user/video/7234567890123456789, wow"))
    }

    @Test
    fun returnsNullWhenThereIsNoSupportedLink() {
        assertNull(LinkParser.findSupportedUrl("no link here"))
        assertNull(LinkParser.findSupportedUrl("https://example.com/video/123"))
    }

    // ---- domain safety ----

    @Test
    fun acceptsOnlyOfficialDomains() {
        assertEquals(Platform.TIKTOK, LinkParser.platformOf("https://tiktok.com/@a/video/1"))
        assertEquals(Platform.TIKTOK, LinkParser.platformOf("https://vt.tiktok.com/ZS123/"))
        assertEquals(Platform.DOUYIN, LinkParser.platformOf("https://v.douyin.com/abc/"))
        assertEquals(Platform.DOUYIN, LinkParser.platformOf("https://www.iesdouyin.com/share/video/1"))
    }

    @Test
    fun rejectsLookAlikeDomains() {
        assertNull(LinkParser.platformOf("https://tiktok.com.evil.com/x"))
        assertNull(LinkParser.platformOf("https://evil.com/?u=tiktok.com"))
        assertNull(LinkParser.platformOf("https://tiktok.com@evil.com/x"))
        assertNull(LinkParser.platformOf("https://nottiktok.com/x"))
        assertFalse(LinkParser.isDouyinUrl("https://douyin.com.evil.com/x"))
        assertTrue(LinkParser.isDouyinUrl("https://douyin.com/video/1"))
    }

    // ---- video id ----

    @Test
    fun readsTheVideoIdFromTheKnownUrlShapes() {
        assertEquals("123", LinkParser.videoId("https://www.tiktok.com/@u/video/123"))
        assertEquals("456", LinkParser.videoId("https://www.iesdouyin.com/share/video/456/"))
        assertEquals("789", LinkParser.videoId("https://www.tiktok.com/@u/photo/789"))
        assertEquals("321", LinkParser.videoId("https://www.douyin.com/note/321"))
        assertEquals("55", LinkParser.videoId("https://www.douyin.com/jingxuan?modal_id=55"))
        assertNull(LinkParser.videoId("https://v.douyin.com/abc/"))
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
