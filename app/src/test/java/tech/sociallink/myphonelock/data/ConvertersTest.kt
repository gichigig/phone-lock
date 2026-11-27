package tech.sociallink.myphonelock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sociallink.myphonelock.data.local.Converters
import tech.sociallink.myphonelock.data.model.SessionStatus

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun testPackageListConversion() {
        val packages = listOf("com.android.phone", "com.android.calculator2", "tech.sociallink.myphonelock")
        val serialized = converters.fromPackageList(packages)
        val deserialized = converters.toPackageList(serialized)

        assertEquals(packages, deserialized)
    }

    @Test
    fun testEmptyPackageListConversion() {
        val empty = emptyList<String>()
        val serialized = converters.fromPackageList(empty)
        val deserialized = converters.toPackageList(serialized)

        assertTrue(deserialized.isEmpty())
    }

    @Test
    fun testNullPackageListConversion() {
        val deserialized = converters.toPackageList(null)
        assertTrue(deserialized.isEmpty())
    }

    @Test
    fun testSessionStatusConversion() {
        for (status in SessionStatus.values()) {
            val str = converters.fromSessionStatus(status)
            val converted = converters.toSessionStatus(str)
            assertEquals(status, converted)
        }
    }

    @Test
    fun testInvalidSessionStatusConversion() {
        val converted = converters.toSessionStatus("UNKNOWN_INVALID_STATUS")
        assertEquals(SessionStatus.IDLE, converted)
    }
}

