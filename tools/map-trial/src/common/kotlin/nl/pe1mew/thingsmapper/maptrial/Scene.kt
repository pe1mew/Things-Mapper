// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// The numbers below only make up a scene and move it
@file:Suppress("MagicNumber")

package nl.pe1mew.thingsmapper.maptrial

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapScene
import nl.pe1mew.thingsmapper.map.PointLook
import nl.pe1mew.thingsmapper.map.TileId
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.WebMercator
import kotlin.random.Random

internal const val LAT = 52.0
internal const val LON = 5.0
private const val GATEWAYS = 200

internal fun syntheticScene(points: Int): MapScene {
    val random = Random(1)
    val scene = MapScene()
    repeat(GATEWAYS) {
        val lat = LAT + random.nextDouble(-0.1, 0.1)
        scene.addGateway(lat, LON + random.nextDouble(-0.16, 0.16), "gateway-$it")
    }
    var lat = LAT
    var lon = LON
    repeat(points) { i ->
        lat += random.nextDouble(-0.0006, 0.0006) + (LAT - lat) * 0.0005
        lon += random.nextDouble(-0.001, 0.001) + (LON - lon) * 0.0005
        val level = LevelClass.entries[random.nextInt(LevelClass.entries.size)]
        val look = if (i % 10 == 0) PointLook.entries[i / 10 % PointLook.entries.size] else PointLook.LIVE
        val point = scene.addPoint(lat, lon, level, look)
        scene.addLine(point, random.nextInt(GATEWAYS), level)
    }
    return scene
}

internal fun MapScene.addMeasurement(
    random: Random,
    camera: Camera,
) {
    val level = LevelClass.entries[random.nextInt(LevelClass.entries.size)]
    val point = addPoint(WebMercator.lat(camera.y), WebMercator.lon(camera.x), level)
    val gateway = random.nextInt(GATEWAYS)
    addLine(point, gateway, level)
    latest(mapOf(gateway to level))
}

/** Tiles drawn here: a measurement must not load the servers of OpenStreetMap. */
class SyntheticTiles(
    private val finish: (ImageBitmap) -> Unit,
) : TileImages {
    private val images = List(4) { draw(it) }

    override fun image(id: TileId): ImageBitmap = images[(id.x % 2) + 2 * (id.y % 2)]

    private fun draw(seed: Int): ImageBitmap {
        val random = Random(seed)
        val image = ImageBitmap(256, 256)
        val canvas = Canvas(image)
        canvas.drawRect(Rect(0f, 0f, 256f, 256f), Paint().apply { color = Color(0xFFEEF1F4) })
        val road = Paint().apply { color = Color(0xFFC7CCD1) }
        repeat(12) {
            road.strokeWidth = 1f + random.nextInt(4)
            canvas.drawLine(random.nextOffset(), random.nextOffset(), road)
        }
        // As the loader does: a picture that may still change is copied for every frame
        finish(image)
        return image
    }

    private fun Random.nextOffset() = Offset(nextFloat() * 256, nextFloat() * 256)
}
