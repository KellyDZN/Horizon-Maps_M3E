package com.headunit.launcher

import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Whether a service takes a key: asked once as it's pasted in, so a wrong one is noticed there and not on the road. */
internal object KeyCheck {
    /** True or false as the service says; null when it couldn't be asked. */
    suspend fun ok(service: String, key: String): Boolean? = withContext(Dispatchers.IO) {
        try {
            val k = URLEncoder.encode(key, "UTF-8")
            val r = when (service) {
                "github" -> Http.request("https://api.github.com/gists?per_page=1", headers = mapOf("Authorization" to "Bearer $key", "Accept" to "application/vnd.github+json"), what = "Key check")
                "mapbox" -> Http.request("https://api.mapbox.com/tokens/v2?access_token=$k", what = "Key check")
                else -> Http.request("https://api.tomtom.com/search/2/geocode/Berlin.json?limit=1&key=$k", what = "Key check")
            }
            when {
                r.code == 429 || r.code >= 500 -> null
                service == "mapbox" -> r.body.contains("TokenValid")
                else -> r.ok
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
    }
}
