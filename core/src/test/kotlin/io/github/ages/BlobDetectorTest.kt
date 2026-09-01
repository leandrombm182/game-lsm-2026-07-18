package io.github.ages

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BlobDetectorTest {

    @Test
    fun `finds a single connected blob and returns its bounding box`() {
        // 5x5 grid, foreground square from (1,1) to (3,3)
        val blobs = BlobDetector.findBlobs(width = 5, height = 5, minBlobArea = 1) { x, y ->
            x in 1..3 && y in 1..3
        }
        assertEquals(1, blobs.size)
        assertEquals(PixelRect(1, 1, 3, 3), blobs[0])
    }

    @Test
    fun `finds two separate blobs`() {
        // Two 2x2 squares, far apart: (0,0)-(1,1) and (3,3)-(4,4)
        val blobs = BlobDetector.findBlobs(width = 5, height = 5, minBlobArea = 1) { x, y ->
            (x in 0..1 && y in 0..1) || (x in 3..4 && y in 3..4)
        }
        assertEquals(2, blobs.size)
        assertEquals(PixelRect(0, 0, 1, 1), blobs[0])
        assertEquals(PixelRect(3, 3, 4, 4), blobs[1])
    }

    @Test
    fun `filters out blobs smaller than minBlobArea`() {
        // A 1x1 "label" blob at (0,0) and a 4x4 "character" blob at (2,2)-(5,5)
        val blobs = BlobDetector.findBlobs(width = 8, height = 8, minBlobArea = 10) { x, y ->
            (x == 0 && y == 0) || (x in 2..5 && y in 2..5)
        }
        assertEquals(1, blobs.size)
        assertEquals(PixelRect(2, 2, 5, 5), blobs[0])
    }

    @Test
    fun `sorts blobs in reading order across two rows`() {
        // Row 2 (bottom, higher minY) inserted first to prove sorting, not insertion order, wins.
        // Row 2: two blobs at y=10..14
        // Row 1: two blobs at y=0..4
        val blobs = BlobDetector.findBlobs(width = 20, height = 20, minBlobArea = 1) { x, y ->
            (x in 8..9 && y in 10..14) ||  // row 2, right
                (x in 0..1 && y in 10..14) ||  // row 2, left
                (x in 8..9 && y in 0..4) ||    // row 1, right
                (x in 0..1 && y in 0..4)       // row 1, left
        }
        assertEquals(4, blobs.size)
        assertEquals(PixelRect(0, 0, 1, 4), blobs[0])    // row 1, left
        assertEquals(PixelRect(8, 0, 9, 4), blobs[1])    // row 1, right
        assertEquals(PixelRect(0, 10, 1, 14), blobs[2])  // row 2, left
        assertEquals(PixelRect(8, 10, 9, 14), blobs[3])  // row 2, right
    }
}
