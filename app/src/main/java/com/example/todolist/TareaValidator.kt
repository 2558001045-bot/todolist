package com.example.todolist

object TareaValidator {
    private val validStates = EstadoTarea.entries.mapTo(mutableSetOf()) { it.name }
    private val validPriorities = setOf("Alta", "Media", "Baja")

fun validar(tarea: TareaEntity) {
    require(tarea.titulo.isNotBlank()) { "El título de la tarea es obligatorio; escribe un nombre para continuar." }
    require(tarea.titulo.trim().length <= 120) {
        "El título es demasiado largo; usa máximo 120 caracteres."
    }
    require(tarea.estado in validStates) { "Selecciona un estado válido para la tarea (Pendiente, En progreso o Completada)." }
    require(tarea.prioridad in validPriorities) { "Selecciona una prioridad válida: Alta, Media o Baja." }
    require(tarea.categoria.isNotBlank() && tarea.categoria.trim().length <= 40) {
        "La categoría es obligatoria y debe tener entre 1 y 40 caracteres."
    }
    require(!tarea.propietarioEmail.isNullOrBlank()) {
        "Inicia sesión con una cuenta válida antes de guardar la tarea."
    }
}
