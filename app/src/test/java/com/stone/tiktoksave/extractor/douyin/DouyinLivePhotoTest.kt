package com.stone.tiktoksave.extractor.douyin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The live photo shape (a "video" object next to each still) is modelled on how Douyin names things. It could
 * not be checked against a real post, so these tests pin down what the parser does with that shape.
 */
class DouyinLivePhotoTest {

    private val id = "7000000000000000001"

    private val livePost = """
        {"aweme_detail":{"aweme_id":"$id","desc":"live demo","author":{"nickname":"someone"},
         "image_post_info":{"images":[
           {"display_image":{"url_list":["https://p3.example.com/a.jpeg"],"width":1080,"height":1440},
            "video":{"play_addr":{"url_list":["https://v26.example.com/clip-a.mp4"]},"width":720,"height":960,"bit_rate":900000,
                     "download_addr":{"url_list":["https://wm.example.com/watermarked.mp4"]}}},
           {"display_image":{"url_list":["https://p3.example.com/b.jpeg"],"width":1080,"height":1440}}
         ]},
         "music":{"play_url":{"url_list":["https://sf.example.com/music.mp3"]}}}}
    """.trimIndent()

    @Test
    fun aPhotoWithAVideoIsRecognisedAsAnimated() {
        val info = DouyinPageParser.parse(livePost, id, emptyMap())!!
        assertEquals(2, info.images.size)
        assertTrue(info.images[0].isLive)
        assertEquals(listOf("https://v26.example.com/clip-a.mp4"), info.images[0].clipUrls)
        assertFalse(info.images[1].isLive)
        assertEquals(1, info.liveCount)
        assertEquals("https://p3.example.com/a.jpeg", info.images[0].urls.first())
    }

    @Test
    fun theWatermarkedDownloadAddressIsNeverUsed() {
        val info = DouyinPageParser.parse(livePost, id, emptyMap())!!
        assertTrue(info.images.flatMap { it.clipUrls }.none { "wm.example.com" in it })
    }

    @Test
    fun theBestQualityClipIsChosen() {
        val json = """
            {"aweme_detail":{"aweme_id":"$id","desc":"d","image_post_info":{"images":[
              {"display_image":{"url_list":["https://p3.example.com/a.jpeg"]},
               "video":{"bit_rate":[
                 {"play_addr":{"url_list":["https://v.example.com/540.mp4"],"width":540,"height":960},"bit_rate":500000},
                 {"play_addr":{"url_list":["https://v.example.com/1080.mp4"],"width":1080,"height":1920},"bit_rate":2000000}]}}
            ]}}}
        """.trimIndent()
        val info = DouyinPageParser.parse(json, id, emptyMap())!!
        assertEquals(listOf("https://v.example.com/1080.mp4"), info.images.single().clipUrls)
    }

    @Test
    fun aPlainPhotoPostHasNoClips() {
        val json = """
            {"aweme_detail":{"aweme_id":"$id","desc":"d","image_post_info":{"images":[
              {"display_image":{"url_list":["https://p3.example.com/a.jpeg"]}},
              {"display_image":{"url_list":["https://p3.example.com/b.jpeg"]}}]}}}
        """.trimIndent()
        val info = DouyinPageParser.parse(json, id, emptyMap())!!
        assertEquals(0, info.liveCount)
        assertEquals(2, info.images.size)
    }

    @Test
    fun theClipBecomesAnExportOption() {
        val info = DouyinPageParser.parse(livePost, id, emptyMap())!!
        val options = com.stone.tiktoksave.extractor.ExportOptions.build(info)
        assertNotNull(options.firstOrNull { it.id == "clip_1" })
        assertEquals(null, options.firstOrNull { it.id == "clip_2" })
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
