package hu.aidstudio.promotion.bugs1212

import hu.aidstudio.promotion.media.MAX_MODEL_BYTES
import hu.aidstudio.promotion.media.MODEL_WORK_LIMIT
import hu.aidstudio.promotion.media.modelByteLimit
import hu.aidstudio.promotion.media.modelWorkLimit
import org.junit.Assert.assertEquals
import org.junit.Test

class AS3Test {
    @Test fun modelLimitsFollowFreeMemory() {
        assertEquals(MODEL_WORK_LIMIT, modelWorkLimit(64L shl 30))
        assertEquals(MAX_MODEL_BYTES, modelByteLimit(64L shl 30))
        assertEquals((960L shl 20) / 96, modelWorkLimit(960L shl 20))
        assertEquals(240L shl 20, modelByteLimit(960L shl 20))
    }

    @Test fun modelLimitsKeepAFloorWhenMemoryReadsLow() {
        assertEquals(1_000_000L, modelWorkLimit(0))
        assertEquals(16L shl 20, modelByteLimit(-1))
    }
}
