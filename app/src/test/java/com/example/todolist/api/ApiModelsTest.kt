package com.example.todolist.api

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiModelsTest {
    private val gson = Gson()

    @Test
    fun loginUsesNameAndPasswordAndDoesNotExpectAToken() {
        val request = JsonParser.parseString(
            gson.toJson(InicioSesionRequest(name = "Ana", password = "test-password"))
        ).asJsonObject
        val response = gson.fromJson(
            """{"success":true}""",
            InicioSesionApiResponse::class.java
        )

        assertEquals("Ana", request.get("name").asString)
        assertEquals("test-password", request.get("password").asString)
        assertFalse(request.has("email"))
        assertTrue(response.success)
        assertNull(response.access)
    }

    @Test
    fun parsesUuidUserAndBackendTaskFields() {
        val user = gson.fromJson(
            """{            "id":"2d2b564d-3e1a-4675-8a08-03b429fc5be1","name":"Ana","email":"ana@example.test"}""",
            UsuarioApi::class.java
        )
        val task = gson.fromJson(
            """
                {
                  "id":"25c558bc-964b-46de-a4e0-f942fd22bd60",
                  "title":"Preparar entrega",
                  "userId":"2d2b564d-3e1a-4675-8a08-03b429fc5be1",
                  "description":"Revisar el documento",
                  "completed":false,
                  "fechaHora":"2026-12-05T12:00:00Z",
                  "estado":"PENDIENTE",
                  "prioridad":"MEDIA",
                  "categoria":"Escuela",
                  "groupId":null,
                  "assigneeIds":[]
                }
            """.trimIndent(),
            TareaApi::class.java
        )

        assertEquals("2d2b564d-3e1a-4675-8a08-03b429fc5be1", user.id)
        assertEquals("ana@example.test", user.email)
        assertEquals("25c558bc-964b-46de-a4e0-f942fd22bd60", task.id)
        assertEquals("2d2b564d-3e1a-4675-8a08-03b429fc5be1", task.userId)
        assertEquals("Preparar entrega", task.title)
        assertEquals("PENDIENTE", task.estado)
        assertEquals("MEDIA", task.prioridad)
        assertEquals("Escuela", task.categoria)
    }
}
