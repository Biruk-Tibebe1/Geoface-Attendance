package com.example.du_attendace_system.data.api

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal object RestApiConfiguration {

    fun resolveBaseUrl(configuredUrl: String, allowLocalEmulatorHttp: Boolean): HttpUrl? {
        val parsed = configuredUrl.trim().toHttpUrlOrNull() ?: return null
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty() ||
            parsed.query != null || parsed.fragment != null
        ) {
            return null
        }

        val isEmulatorHost = parsed.host == EMULATOR_HOST
        val isAllowedHttps = parsed.scheme == "https" && !isEmulatorHost
        val isAllowedDebugHttp =
            allowLocalEmulatorHttp && parsed.scheme == "http" && isEmulatorHost
        if (!isAllowedHttps && !isAllowedDebugHttp) return null

        return if (parsed.encodedPath.endsWith("/")) {
            parsed
        } else {
            parsed.newBuilder().addPathSegment("").build()
        }
    }

    private const val EMULATOR_HOST = "10.0.2.2"
}
