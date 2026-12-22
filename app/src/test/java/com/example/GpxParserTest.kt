package com.example

import com.example.data.model.GpxTrack
import com.example.data.model.TrackPoint
import com.example.util.GpxParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParserException
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GpxParserTest {

    @Test
    fun `parses valid track with metadata and elevation gain`() {
        val gpx = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1">
              <trk>
                <name>Morning Loop</name>
                <desc>Park run</desc>
                <trkseg>
                  <trkpt lat="55.7500" lon="37.6100"><ele>150.0</ele></trkpt>
                  <trkpt lat="55.7590" lon="37.6100"><ele>160.5</ele></trkpt>
                  <trkpt lat="55.7590" lon="37.6200"><ele>155.0</ele></trkpt>
                  <wpt lat="55.7600" lon="37.6200"><ele>162.0</ele></wpt>
                </trkseg>
              </trk>
            </gpx>
        """.trimIndent()

        val track = GpxParser.parse(gpx.byteInputStream())
        assertEquals("Morning Loop", track.title)
        assertEquals("Park run", track.description)
        assertEquals(4, track.points.size)
        assertTrue(track.distanceKm > 1.5f && track.distanceKm < 2.0f)
        assertEquals(17, track.elevationGainM)
    }

    @Test
    fun `empty gpx returns fallback title and zero stats`() {
        val gpx = """<?xml version="1.0" encoding="UTF-8"?><gpx version="1.1"></gpx>"""
        val track = GpxParser.parse(gpx.byteInputStream(), fallbackTitle = "Пустой")
        assertEquals("Пустой", track.title)
        assertTrue(track.points.isEmpty())
        assertEquals(0f, track.distanceKm, 0.001f)
        assertEquals(0, track.elevationGainM)
    }

    @Test(expected = XmlPullParserException::class)
    fun `malformed xml throws parser exception`() {
        val broken = "<gpx><trkpt lat=\"55.0\" lon=\"37.0\" <broken></gpx>"
        GpxParser.parse(broken.byteInputStream())
    }

    @Test
    fun `filters out of range and invalid coordinates`() {
        val gpx = """
            <gpx>
              <trkpt lat="91.0" lon="37.0"><ele>10</ele></trkpt>
              <trkpt lat="-91.0" lon="37.0"><ele>10</ele></trkpt>
              <trkpt lat="55.0" lon="181.0"><ele>10</ele></trkpt>
              <trkpt lat="abc" lon="37.0"><ele>10</ele></trkpt>
              <trkpt lat="55.75" lon="37.61"><ele>bad</ele></trkpt>
            </gpx>
        """.trimIndent()

        val track = GpxParser.parse(gpx.byteInputStream())
        assertEquals(1, track.points.size)
        assertEquals(0.0, track.points[0].ele, 0.001)
        assertEquals(0f, track.distanceKm, 0.001f)
    }

    @Test
    fun `distance calculation handles zero, single, identical, and 1 degree points`() {
        assertEquals(0f, GpxParser.calculateTotalDistanceKm(emptyList()), 0.001f)
        assertEquals(0f, GpxParser.calculateTotalDistanceKm(listOf(TrackPoint(55.0, 37.0))), 0.001f)
        assertEquals(
            0f,
            GpxParser.calculateTotalDistanceKm(listOf(TrackPoint(55.0, 37.0), TrackPoint(55.0, 37.0))),
            0.001f
        )
        val oneDegLat = GpxParser.calculateTotalDistanceKm(
            listOf(TrackPoint(0.0, 0.0), TrackPoint(1.0, 0.0))
        )
        assertEquals(111.19f, oneDegLat, 0.2f)
    }

    @Test
    fun `elevation gain ignores minor noise and drops`() {
        val points = listOf(
            TrackPoint(0.0, 0.0, 100.0),
            TrackPoint(0.0, 0.0, 100.4),
            TrackPoint(0.0, 0.0, 95.0),
            TrackPoint(0.0, 0.0, 105.0)
        )
        assertEquals(10, GpxParser.calculateElevationGainMeters(points))
        assertEquals(0, GpxParser.calculateElevationGainMeters(listOf(TrackPoint(0.0, 0.0, 10.0))))
    }

    @Test
    fun `caps parsed track points at 25000`() {
        val sb = StringBuilder("<gpx><trk><trkseg>")
        repeat(25050) {
            sb.append("<trkpt lat=\"55.0\" lon=\"37.0\"/>")
        }
        sb.append("</trkseg></trk></gpx>")

        val track = GpxParser.parse(sb.toString().byteInputStream())
        assertEquals(25000, track.points.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects payload larger than 5 mb`() {
        val oversized = ByteArray(5 * 1024 * 1024 + 1) { ' '.code.toByte() }
        GpxParser.parse(ByteArrayInputStream(oversized))
    }

    @Test
    fun `export escapes xml characters and round-trips`() {
        val track = GpxTrack(
            id = "t1",
            title = "A & B <Run> \"1\" '2'",
            description = "Desc & <tag>",
            points = listOf(
                TrackPoint(55.75, 37.61, 140.0),
                TrackPoint(55.76, 37.62, 155.0)
            )
        )
        val xml = GpxParser.exportToGpxString(track)
        assertTrue(xml.contains("&amp;"))
        assertTrue(xml.contains("&lt;Run&gt;"))
        assertTrue(xml.contains("&quot;1&quot;"))
        assertTrue(xml.contains("&apos;2&apos;"))

        val parsed = GpxParser.parse(xml.byteInputStream())
        assertEquals(2, parsed.points.size)
        assertEquals(15, parsed.elevationGainM)
    }

    @Test
    fun `doctype xxe declaration does not expand external entities`() {
        val xxe = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE gpx [
              <!ENTITY ext SYSTEM "file:///etc/passwd">
            ]>
            <gpx>
              <name>&ext;</name>
              <trkpt lat="55.75" lon="37.61"/>
            </gpx>
        """.trimIndent()

        val result = try {
            val track = GpxParser.parse(xxe.byteInputStream())
            assertFalse(track.title.contains("root:"))
            true
        } catch (_: Exception) {
            true
        }
        assertTrue(result)
    }
}
