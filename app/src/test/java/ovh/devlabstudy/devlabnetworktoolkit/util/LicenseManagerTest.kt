package ovh.devlabstudy.devlabnetworktoolkit.util

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.json.JSONObject

class LicenseManagerTest {
    private lateinit var server: MockWebServer
    private lateinit var stateStore: FakeLicenseStateStore

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        stateStore = FakeLicenseStateStore()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun activateKeyWithHttp200ActivatesLicense() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"message":"Licencja aktywowana"}""")
        )
        val manager = createManager()

        val result = manager.activateKey(" pro–key ")

        assertTrue(result.isSuccess)
        assertEquals("Licencja aktywowana", result.getOrNull())
        assertTrue(stateStore.isPremium())
        assertEquals("PRO-KEY", stateStore.activeKey)
        assertTrue(manager.isPremiumFlow.value)

        val request = server.takeRequest()
        assertEquals("/functions/v1/activate-license", request.path)
        assertEquals("POST", request.method)
        assertEquals("anon-key", request.getHeader("apikey"))
        assertEquals("Bearer anon-key", request.getHeader("Authorization"))
        val requestBody = JSONObject(request.body.readUtf8())
        assertEquals("device-123", requestBody.getString("device_id"))
        assertEquals("PRO-KEY", requestBody.getString("code"))
    }

    @Test
    fun activateKeyWithHttp401ReturnsInvalidKeyError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"message":"Błędny klucz licencyjny"}""")
        )

        val result = createManager().activateKey("WRONG-KEY")

        assertTrue(result.isFailure)
        assertEquals("Błędny klucz licencyjny", result.exceptionOrNull()?.message)
        assertFalse(stateStore.isPremium())
    }

    @Test
    fun activateKeyWithHttp404ReturnsMissingFunctionError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("""{"message":"Funkcja aktywacji nie istnieje"}""")
        )

        val result = createManager().activateKey("PRO-KEY")

        assertTrue(result.isFailure)
        assertEquals("Funkcja aktywacji nie istnieje", result.exceptionOrNull()?.message)
        assertFalse(stateStore.isPremium())
    }

    @Test
    fun activateKeyWithNetworkErrorReturnsConnectionFailure() = runBlocking {
        val manager = createManager()
        server.shutdown()

        val result = manager.activateKey("PRO-KEY")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().startsWith("Błąd połączenia: "))
        assertFalse(stateStore.isPremium())
    }

    @Test
    fun activateKeyWithBlankCodeReturnsValidationErrorWithoutRequest() = runBlocking {
        val result = createManager().activateKey("   ")

        assertTrue(result.isFailure)
        assertEquals("Wpisz kod licencyjny.", result.exceptionOrNull()?.message)
        assertEquals(0, server.requestCount)
        assertFalse(stateStore.isPremium())
    }

    private fun createManager(): LicenseManager =
        LicenseManager(
            supabaseUrl = server.url("/").toString().trimEnd('/'),
            supabaseAnonKey = "anon-key",
            stateStore = stateStore,
            deviceIdProvider = { "device-123" }
        )

    private class FakeLicenseStateStore : LicenseStateStore {
        private var premium = false
        var activeKey: String? = null
            private set

        override fun isPremium(): Boolean = premium

        override fun setPremium(isPremium: Boolean, key: String?) {
            premium = isPremium
            activeKey = key
        }
    }
}
