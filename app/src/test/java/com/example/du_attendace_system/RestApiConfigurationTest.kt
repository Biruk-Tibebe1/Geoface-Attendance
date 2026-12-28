package com.example.du_attendace_system

import com.example.du_attendace_system.data.api.RestApiConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestApiConfigurationTest {

    @Test
    fun acceptsHttpsBackendAndAddsTrailingSlash() {
        assertEquals(
            "https://api.example.test/api/v1/",
            RestApiConfiguration.resolveBaseUrl(
                " https://api.example.test/api/v1 ",
                allowLocalEmulatorHttp = false
            ).toString()
        )
    }

    @Test
    fun acceptsOnlyEmulatorHttpWhenDebugPolicyIsEnabled() {
        assertEquals(
            "http://10.0.2.2:8080/api/v1/",
            RestApiConfiguration.resolveBaseUrl(
                "http://10.0.2.2:8080/api/v1",
                allowLocalEmulatorHttp = true
            ).toString()
        )
        assertNull(
            RestApiConfiguration.resolveBaseUrl(
                "http://10.0.2.2:8080/api/v1",
                allowLocalEmulatorHttp = false
            )
        )
    }

    @Test
    fun rejectsOtherHttpHostsAndEmulatorHttpsForRelease() {
        assertNull(
            RestApiConfiguration.resolveBaseUrl(
                "http://api.example.test/api/v1/",
                allowLocalEmulatorHttp = true
            )
        )
        assertNull(
            RestApiConfiguration.resolveBaseUrl(
                "https://10.0.2.2:8080/api/v1/",
                allowLocalEmulatorHttp = false
            )
        )
    }

    @Test
    fun rejectsMissingMalformedAndCredentialBearingUrls() {
        assertNull(RestApiConfiguration.resolveBaseUrl("", allowLocalEmulatorHttp = false))
        assertNull(
            RestApiConfiguration.resolveBaseUrl(
                "not a URL",
                allowLocalEmulatorHttp = false
            )
        )
        assertNull(
            RestApiConfiguration.resolveBaseUrl(
                "https://user:password@api.example.test/api/",
                allowLocalEmulatorHttp = false
            )
        )
    }
}
