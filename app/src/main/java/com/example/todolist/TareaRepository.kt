package com.example.todolist

import android.os.Handler
import android.os.Looper
import com.example.todolist.api.GuardarTareaRequest
import com.example.todolist.api.TareaApi
import com.example.todolist.api.TodoApiRepository
import java.text.DateFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

class TareaRepository(
    private val database: AppDatabase,
    private val serverUserId: String,
    private val api: TodoApiRepository = TodoApiRepository()
) {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun buscar(
        correo: String,
        mostrarCompletadas: Boolean,
        estado: EstadoTarea?,
        query: String,
        orden: OrdenTareas,
        callback: (Result<List<TareaEntity>>) -> Unit
    ) {
        executor.execute {
            val result = captureResult {
                asegurarUsuarioLocal(correo)
                buscarLocal(correo, mostrarCompletadas, estado, query, orden)
            }
            mainHandler.post { callback(result) }
        }
    }

    fun sincronizar(
        correo: String,
        mostrarCompletadas: Boolean,
        estado: EstadoTarea?,
        query: String,
        orden: OrdenTareas,
        callback: (Result<List<TareaEntity>>) -> Unit
    ) {
        executor.execute {
            val result = captureResult {
                asegurarUsuarioLocal(correo)
                val localTasks = database.tareaDao().tareasDeUsuario(correo)
                val cachedByServerId = localTasks.mapNotNull { task ->
                    task.serverId?.let { it to task }
                }.toMap()
                val remoteTasks = runBlocking { api.obtenerTareas(serverUserId) }

                database.runInTransaction {
                    database.tareaDao().eliminarTareasRemotas(correo)
                    remoteTasks.forEach { remote ->
                        database.tareaDao().guardarTarea(remote.toLocalTask(
                            correo = correo,
                            cached = cachedByServerId[remote.id]
                        ))
                    }
                }
                buscarLocal(correo, mostrarCompletadas, estado, query, orden)
            }
            mainHandler.post { callback(result) }
        }
    }

    fun insertar(tarea: TareaEntity, callback: (Result<Unit>) -> Unit) {
        executor.execute {
            val result = captureResult {
                TareaValidator.validar(tarea)
                asegurarUsuarioLocal(requireNotNull(tarea.propietarioEmail))
                val remote = runBlocking {
                    api.crearTarea(
                        GuardarTareaRequest(
                            title = tarea.titulo.trim(),
                            userId = serverUserId,
                            completed = tarea.completada,
                            fechaHora = fechaHoraIso(tarea.fechaHora),
                            estado = tarea.estado,
                            prioridad = tarea.prioridad,
                            categoria = tarea.categoria.trim()
                        )
                    )
                }
                database.tareaDao().insertarTarea(tarea.copy(serverId = remote.id))
                Unit
            }
            mainHandler.post { callback(result) }
        }
    }

    fun actualizar(tarea: TareaEntity, callback: (Result<Unit>) -> Unit) {
        executor.execute {
            val result = captureResult {
                TareaValidator.validar(tarea)
                asegurarUsuarioLocal(requireNotNull(tarea.propietarioEmail))
                val serverId = tarea.serverId
                if (serverId == null) {
                    actualizarLocal(tarea)
                } else {
                    runBlocking {
                        api.actualizarTarea(
                            serverId,
                            GuardarTareaRequest(
                                title = tarea.titulo.trim(),
                                completed = tarea.completada,
                                fechaHora = fechaHoraIso(tarea.fechaHora),
                                estado = tarea.estado,
                                prioridad = tarea.prioridad,
                                categoria = tarea.categoria.trim()
                            )
                        )
                    }
                    actualizarLocal(tarea)
                }
                Unit
            }
            mainHandler.post { callback(result) }
        }
    }

    fun eliminar(id: Int, correo: String, callback: (Result<Unit>) -> Unit) {
        executor.execute {
            val result = captureResult {
                asegurarUsuarioLocal(correo)
                val task = requireNotNull(database.tareaDao().buscarTarea(id, correo)) {
                    "La tarea ya no existe o no pertenece a esta cuenta."
                }
                task.serverId?.let { serverId -> runBlocking { api.eliminarTarea(serverId) } }
                check(database.tareaDao().eliminarTareaLocal(id, correo) == 1) {
                    "La tarea ya no existe o no pertenece a esta cuenta."
                }
                Unit
            }
            mainHandler.post { callback(result) }
        }
    }

    fun close() {
        executor.shutdown()
    }

    private fun buscarLocal(
        correo: String,
        mostrarCompletadas: Boolean,
        estado: EstadoTarea?,
        query: String,
        orden: OrdenTareas
    ) = database.tareaDao().buscarTareas(
        correo,
        mostrarCompletadas,
        estado?.name,
        query.trim(),
        orden.name
    )

    private fun actualizarLocal(tarea: TareaEntity) {
        check(database.tareaDao().actualizarTarea(
            id = tarea.id,
            correo = requireNotNull(tarea.propietarioEmail),
            titulo = tarea.titulo.trim(),
            fechaHora = tarea.fechaHora,
            completada = tarea.estado == EstadoTarea.COMPLETADA.name,
            estado = tarea.estado,
            prioridad = tarea.prioridad,
            categoria = tarea.categoria.trim()
        ) == 1) { "La tarea ya no existe o no pertenece a esta cuenta." }
    }

    private fun asegurarUsuarioLocal(correo: String) {
        database.usuarioDao().insertarUsuarioRemoto(
            UsuarioEntity(
                nombre = correo.substringBefore("@"),
                correo = correo,
                contrasenaSalt = "",
                contrasenaHash = ""
            )
        )
    }

    private fun fechaHoraIso(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return ""
        if (ISO_DATE_TIME.matches(trimmed)) return trimmed

        val date = sequenceOf(
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT),
            DateFormat.getDateInstance(DateFormat.SHORT),
            SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        ).mapNotNull { format ->
            val position = ParsePosition(0)
            format.parse(trimmed, position)?.takeIf { position.index == trimmed.length }
        }.firstOrNull() ?: throw IllegalArgumentException(
            "La fecha de la tarea no se puede convertir a ISO 8601."
        )
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US).format(date)
    }

    private fun TareaApi.toLocalTask(correo: String, cached: TareaEntity?): TareaEntity {
        val estadoRemoto = estado?.takeIf { value ->
            EstadoTarea.entries.any { it.name == value.uppercase(Locale.ROOT) }
        }?.uppercase(Locale.ROOT)
        val prioridadLocal = when (prioridad?.uppercase(Locale.ROOT)) {
            "ALTA" -> "Alta"
            "MEDIA" -> "Media"
            "BAJA" -> "Baja"
            else -> null
        }
        val status = when {
            completed == true || estadoRemoto == EstadoTarea.COMPLETADA.name ->
                EstadoTarea.COMPLETADA.name
            estadoRemoto != null -> estadoRemoto
            completed == false && cached?.estado == EstadoTarea.COMPLETADA.name ->
                EstadoTarea.PENDIENTE.name
            cached?.estado == EstadoTarea.EN_PROGRESO.name -> EstadoTarea.EN_PROGRESO.name
            cached?.estado == EstadoTarea.COMPLETADA.name -> EstadoTarea.COMPLETADA.name
            else -> EstadoTarea.PENDIENTE.name
        }
        return TareaEntity(
            id = cached?.id ?: 0,
            titulo = title,
            fechaHora = fechaHora?.takeIf(String::isNotBlank) ?: cached?.fechaHora ?: "",
            completada = status == EstadoTarea.COMPLETADA.name,
            estado = status,
            prioridad = prioridadLocal ?: cached?.prioridad ?: "Media",
            categoria = categoria?.takeIf(String::isNotBlank)
                ?: cached?.categoria?.takeIf(String::isNotBlank)
                ?: "General",
            propietarioEmail = correo,
            createdAt = cached?.createdAt ?: System.currentTimeMillis(),
            serverId = id
        )
    }

    private companion object {
        val ISO_DATE_TIME = Regex(
            """\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?(?:Z|[+-]\d{2}:\d{2})?"""
        )
    }
}
