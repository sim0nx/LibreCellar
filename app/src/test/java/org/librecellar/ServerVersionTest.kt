package org.librecellar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.librecellar.data.api.ApiJson
import org.librecellar.data.api.REQUIRED_SERVER_API_VERSION
import org.librecellar.data.api.ServerCompatibility
import org.librecellar.data.model.ServerHealth
import org.librecellar.data.api.problem

/** The app works only with a server of exactly its API level; anything else is read-only. */
class ServerVersionTest {

    private fun health(json: String) = ApiJson.decodeFromString(ServerHealth.serializer(), json)

    @Test
    fun matchingApiLevelIsCompatible() {
        val h = health("""{"status":"ok","app":"LibreCellar Server","version":"1.3.0","api_version":$REQUIRED_SERVER_API_VERSION}""")
        assertEquals("1.3.0", h.version)
        assertEquals(ServerCompatibility.Compatible, ServerCompatibility.of(h))
        assertNull(ServerCompatibility.of(h).problem)
    }

    @Test
    fun serverWithoutVersionIsTooOld() {
        // Servers before 1.3.0 only answer status and app
        val h = health("""{"status":"ok","app":"LibreCellar Server"}""")
        val c = ServerCompatibility.of(h)
        assertEquals(ServerCompatibility.ServerTooOld(null), c)
        assertTrue(c.problem!!.contains("Upgrade the server"))
    }

    @Test
    fun lowerApiLevelMeansUpgradeTheServer() {
        val h = ServerHealth(version = "1.2.9", apiVersion = REQUIRED_SERVER_API_VERSION - 1)
        val c = ServerCompatibility.of(h)
        assertEquals(ServerCompatibility.ServerTooOld("1.2.9"), c)
        assertTrue(c.problem!!.contains("(1.2.9) is too old"))
    }

    @Test
    fun higherApiLevelMeansUpdateTheApp() {
        val h = ServerHealth(version = "9.0.0", apiVersion = REQUIRED_SERVER_API_VERSION + 1)
        val c = ServerCompatibility.of(h)
        assertEquals(ServerCompatibility.AppTooOld("9.0.0"), c)
        assertTrue(c.problem!!.contains("Update the app"))
    }
}
