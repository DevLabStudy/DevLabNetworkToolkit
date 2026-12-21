package ovh.devlabstudy.devlabnetworktoolkit

import org.junit.Assert.assertTrue
import org.junit.Test
import ovh.devlabstudy.devlabnetworktoolkit.ui.HttpStatusException
import ovh.devlabstudy.devlabnetworktoolkit.ui.networkErrorMessage
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class DiagnosticNetworkErrorsTest {
    @Test
    fun unknownHostExplainsPossibleConnectivityOrAddressProblem() {
        val message = networkErrorMessage(UnknownHostException("missing.example"), "DNS")

        assertTrue(message.contains("Brak internetu"))
        assertTrue(message.contains("hosta"))
    }

    @Test
    fun timeoutHasDistinctRetryGuidance() {
        val message = networkErrorMessage(SocketTimeoutException(), "HTTP")

        assertTrue(message.contains("limit czasu"))
        assertTrue(message.contains("Spróbuj ponownie"))
    }

    @Test
    fun connectionRefusalIsDistinguishedFromTimeout() {
        val message = networkErrorMessage(ConnectException("refused"), "HTTP")

        assertTrue(message.contains("Serwer odrzucił połączenie"))
        assertTrue(!message.contains("limit czasu"))
    }

    @Test
    fun serverErrorIncludesHttpStatus() {
        val message = networkErrorMessage(HttpStatusException(503), "pobieranie IP")

        assertTrue(message.contains("HTTP 503"))
        assertTrue(message.contains("Serwer"))
    }
}
