package co.edu.unab.dracofocusapp.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {

    @Test
    fun `safeSuspendCall returns Success when block succeeds`() = runBlocking {
        val result = safeSuspendCall { 42 }
        assertTrue(result is AppResult.Success)
        assertEquals(42, result.getOrNull())
    }

    @Test
    fun `safeSuspendCall returns Error when block throws`() = runBlocking {
        val result = safeSuspendCall(fallbackMessage = "Fallo") {
            throw IllegalStateException("Sin conexión")
        }
        assertTrue(result is AppResult.Error)
        assertNull(result.getOrNull())
        assertEquals("Sin conexión", (result as AppResult.Error).message)
    }

    @Test(expected = CancellationException::class)
    fun `safeSuspendCall rethrows CancellationException`(): Unit = runBlocking {
        safeSuspendCall {
            throw CancellationException("cancelled")
        }
    }
}
