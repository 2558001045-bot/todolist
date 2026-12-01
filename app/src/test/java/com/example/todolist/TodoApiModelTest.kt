package com.example.todolist

import com.example.todolist.api.GuardarTareaRequest
import com.example.todolist.api.TareaApi
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TodoApiModelTest {
    private val gson = Gson()

    @Test
    fun taskRequestUsesTheServerFieldNames() {
        val request = GuardarTareaRequest(
            title = "Entregar proyecto",
            userId = "user-1",
            completed = false,
            fechaHora = "2026-12-01 08:00",
            estado = "EN_PROGRESO",
            prioridad = "Alta",
            categoria = "Escuela"
        )

        val json = gson.toJsonTree(request).asJsonObject

        assertEquals("2026-12-01 08:00", json.get("fechaHora").asString)
        assertEquals("EN_PROGRESO", json.get("estado").asString)
        assertEquals("Alta", json.get("prioridad").asString)
        assertEquals("Escuela", json.get("categoria").asString)
    }

    @Test
    fun taskResponseAcceptsLegacyPayloadsWithoutLocalMetadata() {
        val response = gson.fromJson(
            """{"id":"task-1","title":"Tarea","userId":"user-1","completed":false}""",
            TareaApi::class.java
        )

        assertNull(response.fechaHora)
        assertNull(response.estado)
        assertNull(response.prioridad)
        assertNull(response.categoria)
    }

    @Test
    fun taskResponseReadsAllServerMetadataFields() {
        val response = gson.fromJson(
            """{"id":"task-1","title":"Tarea","userId":"user-1","completed":false,"fechaHora":"2026-12-01T08:00:00.000Z","estado":"EN_PROGRESO","prioridad":"MEDIA","categoria":""}""",
            TareaApi::class.java
        )

        assertEquals("2026-12-01T08:00:00.000Z", response.fechaHora)
        assertEquals("EN_PROGRESO", response.estado)
        assertEquals("MEDIA", response.prioridad)
        assertEquals("", response.categoria)
    }
}
