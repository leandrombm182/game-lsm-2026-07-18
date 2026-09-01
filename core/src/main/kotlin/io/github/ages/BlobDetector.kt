package io.github.ages

data class PixelRect(val minX: Int, val minY: Int, val maxX: Int, val maxY: Int) {
    val width: Int get() = maxX - minX + 1
    val height: Int get() = maxY - minY + 1
    val area: Int get() = width * height
}

/**
 * Finds connected regions of "foreground" pixels in a width x height grid using
 * 8-connectivity flood fill, and returns their bounding boxes sorted in reading
 * order (top-to-bottom, left-to-right within a row).
 */
object BlobDetector {

    fun findBlobs(width: Int, height: Int, minBlobArea: Int, isForeground: (x: Int, y: Int) -> Boolean): List<PixelRect> {
        val visited = BooleanArray(width * height)
        val blobs = mutableListOf<PixelRect>()

        for (startY in 0 until height) {
            for (startX in 0 until width) {
                val startIndex = startY * width + startX
                if (visited[startIndex] || !isForeground(startX, startY)) continue

                var minX = startX
                var maxX = startX
                var minY = startY
                var maxY = startY

                val stack = ArrayDeque<Int>()
                stack.addLast(startIndex)
                visited[startIndex] = true

                while (stack.isNotEmpty()) {
                    val index = stack.removeLast()
                    val x = index % width
                    val y = index / width

                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y

                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nx = x + dx
                            val ny = y + dy
                            if (nx !in 0 until width || ny !in 0 until height) continue
                            val nIndex = ny * width + nx
                            if (visited[nIndex] || !isForeground(nx, ny)) continue
                            visited[nIndex] = true
                            stack.addLast(nIndex)
                        }
                    }
                }

                val rect = PixelRect(minX, minY, maxX, maxY)
                if (rect.area >= minBlobArea) blobs.add(rect)
            }
        }

        return sortReadingOrder(blobs)
    }

    internal fun sortReadingOrder(rects: List<PixelRect>): List<PixelRect> {
        val byTop = rects.sortedBy { it.minY }
        val rows = mutableListOf<MutableList<PixelRect>>()

        for (rect in byTop) {
            val lastRow = rows.lastOrNull()
            val fitsLastRow = lastRow != null && lastRow.any { existing ->
                rect.minY <= existing.maxY && rect.maxY >= existing.minY
            }
            if (fitsLastRow) {
                lastRow!!.add(rect)
            } else {
                rows.add(mutableListOf(rect))
            }
        }

        return rows.flatMap { row -> row.sortedBy { it.minX } }
    }
}
