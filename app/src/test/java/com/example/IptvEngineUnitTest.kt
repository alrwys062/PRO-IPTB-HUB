package com.example

import com.example.domain.IptvEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvEngineUnitTest {

    private val engine = IptvEngine()

    @Test
    fun parseM3u_extractsChannelsAndGroups() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="Sports",beIN Sports 1
            http://demo.example.com:8080/live/101.ts
            #EXTINF:-1 group-title="News",Al Jazeera
            http://demo.example.com:8080/live/202.m3u8
        """.trimIndent()

        val channels = engine.parseM3u(sample)
        assertEquals(2, channels.size)
        assertEquals("beIN Sports 1", channels[0].name)
        assertEquals("Sports", channels[0].group)
        assertEquals("Al Jazeera", channels[1].name)
    }

    @Test
    fun xtreamConverter_convertsBothDirections() = runTest {
        val toM3u = engine.runXtreamConverter(
            toM3uMode = true,
            host = "http://srv.example.com",
            port = "8080",
            username = "u1",
            password = "p1",
            outputFormat = "ts",
            m3uInput = ""
        ) { _, _ -> }
        assertTrue(toM3u.outputText.contains("get.php?username=u1&password=p1&type=m3u_plus&output=ts"))

        val toXtream = engine.runXtreamConverter(
            toM3uMode = false,
            host = "",
            port = "",
            username = "",
            password = "",
            outputFormat = "ts",
            m3uInput = "http://srv.example.com:8080/get.php?username=u1&password=p1&type=m3u_plus"
        ) { _, _ -> }
        assertTrue(toXtream.outputText.contains("Username: u1"))
        assertTrue(toXtream.outputText.contains("Password: p1"))
    }

    @Test
    fun multiFormatAndMerger_produceExpectedOutputs() = runTest {
        val m1 = "#EXTM3U\n#EXTINF:-1 group-title=\"A\",Ch1\nhttp://s.example.com/1.ts"
        val m2 = "#EXTM3U\n#EXTINF:-1 group-title=\"B\",Ch2\nhttp://s.example.com/2.ts\n#EXTINF:-1 group-title=\"A\",Ch1\nhttp://s.example.com/1.ts"

        val merged = engine.runMultiIptvMerger(listOf(m1, m2), deduplicateByUrl = true) { _, _ -> }
        assertEquals(2, engine.parseM3u(merged.outputText).size)

        val jsonRes = engine.runMultiFormatConverter(m1, "JSON") { _, _ -> }
        assertTrue(jsonRes.outputText.contains("\"name\": \"Ch1\""))
    }
}
