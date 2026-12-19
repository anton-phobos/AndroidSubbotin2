package com.example.androidsubbotin2

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class TodoBackendTest {
    private val id = "550e8400-e29b-41d4-a716-446655440000"

    @Test
    fun sendsBearerAndLatestRevisionAndRetriesConflict() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            fun obj(text: String) = """{"id":"$id","payload":{"text":"$text","color":-1},"created_at":100,"changed_at":100,"last_updated_by":"test-device"}"""
            fun respond(body: String, status: Int = 200) {
                server.enqueue(MockResponse().setResponseCode(status)
                    .addHeader("Content-Type", "application/json").setBody(body))
            }
            respond("""{"objects":[],"revision":0}""")
            respond("""{"object":${obj("first")},"revision":1}""")
            respond("""{"errors":["unsynchronizedData"]}""", 400)
            respond("""{"objects":[${obj("first")}],"revision":4}""")
            respond("""{"object":${obj("updated")},"revision":5}""")
            respond("""{"object":${obj("updated")},"revision":6}""")

            val backend = RetrofitTodoBackend(
                createTodoApi(server.url("/todo/").toString()) { "test-token" },
                "test-device", {}
            )
            assertTrue(backend.loadTodos().isEmpty())
            val task = TodoItem("first", Importance.NORMAL, uid = id, color = -1)
            backend.save(task)
            backend.save(task.copy(text = "updated"))
            backend.delete(id)

            val requests = List(6) { server.takeRequest() }
            assertEquals(listOf("GET", "POST", "PUT", "GET", "PUT", "DELETE"), requests.map { it.method })
            assertTrue(requests.all { it.getHeader("Authorization") == "Bearer test-token" })
            assertEquals(listOf(null, "0", "1", null, "4", "5"), requests.map { it.getHeader("X-Last-Known-Revision") })
            assertEquals("/todo/objects", requests[1].path)
            assertEquals("/todo/objects/$id", requests[4].path)
            assertTrue(requests[4].body.readUtf8().contains("updated"))
        }
    }

    @Test
    fun mapsUnauthorizedWithoutRevealingToken() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setResponseCode(401).setBody("""{"errors":["Unauthorized"]}"""))
            val backend = RetrofitTodoBackend(
                createTodoApi(server.url("/todo/").toString()) { null }, "test-device", {}
            )
            try {
                backend.loadTodos()
                fail("Expected BackendException")
            } catch (error: BackendException) {
                assertEquals(401, error.status)
            }
            assertNull(server.takeRequest().getHeader("Authorization"))
        }
    }
}
