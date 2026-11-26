<!-- cover -->
# ACTIVIDAD 2
## Cliente HTTP para TODO List

**Universidad Tecnológica del Norte de Aguascalientes**  
**Asignatura:** Desarrollo de Aplicaciones Móviles  
**Tema:** Cliente HTTP  
**Docente:** Gerardo Martínez Martínez  
**Estudiante:** ____________________________________  
**Grupo:** _________________________________________  
**Fecha:** _________________________________________

<!-- pagebreak -->

# 1. Objetivo

Preparar la aplicación TODO List para comunicarse con un servidor HTTP mediante una API REST. El cliente Android usa Kotlin, Retrofit y Gson para enviar solicitudes, recibir JSON y revisar los códigos de respuesta.

El proyecto todavía no cuenta con un servidor ni con una URL de API. Por eso este trabajo deja lista la capa cliente y propone un contrato de API para solicitarlo. Las rutas que aparecen en este documento son una propuesta, no direcciones confirmadas por un backend.

# 2. Conceptos solicitados

## 2.1 ¿Qué es la arquitectura cliente-servidor?

Es una forma de dividir el trabajo entre dos partes. El cliente, en este caso la aplicación Android, solicita información o una operación. El servidor recibe la solicitud, valida permisos y datos, consulta o modifica la base de datos y devuelve una respuesta. La aplicación no debe conectarse directamente a la base de datos del servidor.

## 2.2 ¿Qué es HTTP y cuál es su función?

HTTP es un protocolo de comunicación de tipo solicitud-respuesta. El cliente indica un método, una ruta, encabezados y, cuando se necesita, un cuerpo con datos. El servidor responde con un código de estado y, normalmente, un cuerpo con JSON.

## 2.3 ¿Qué diferencias existen entre HTTP y HTTPS?

HTTP transmite los datos sin cifrado de transporte. HTTPS utiliza TLS para cifrar la comunicación y autenticar el servidor. Para enviar contraseñas o tokens se debe usar HTTPS; no se deben enviar credenciales por HTTP en producción.

## 2.4 ¿Qué es una API REST?

Es una interfaz web organizada alrededor de recursos, por ejemplo `users` y `tasks`. Usa métodos HTTP para consultar o modificar esos recursos. Por ejemplo, `GET /tasks` consulta tareas y `POST /tasks` registra una nueva.

## 2.5 ¿Qué diferencia existe entre GET, POST, PUT, PATCH y DELETE?

| Método | Uso común | Ejemplo |
|---|---|---|
| `GET` | Consultar un recurso sin modificarlo | `GET /tasks` |
| `POST` | Crear un recurso o iniciar una operación | `POST /tasks` |
| `PUT` | Reemplazar los datos de un recurso existente | `PUT /tasks/15` |
| `PATCH` | Cambiar solo algunos campos | `PATCH /tasks/15` |
| `DELETE` | Eliminar un recurso | `DELETE /tasks/15` |

La API propuesta usa `PUT` para actualizar la tarea completa. Si el servidor implementa actualizaciones parciales, puede ofrecer además un endpoint `PATCH`.

## 2.6 ¿Qué es JSON y por qué se utiliza?

JSON es un formato de texto para representar datos con pares de nombre y valor, listas y objetos. Es legible y ampliamente compatible. Gson convierte el JSON recibido a objetos Kotlin y convierte objetos Kotlin a JSON para enviarlos.

Ejemplo:

```json
{
  "id": 15,
  "titulo": "Preparar entrega",
  "completada": false,
  "estado": "PENDIENTE"
}
```

## 2.7 ¿Qué función desempeñan los encabezados HTTP?

Los encabezados transportan metadatos de la solicitud o respuesta. Algunos ejemplos:

- `Content-Type: application/json`: el cuerpo contiene JSON.
- `Accept: application/json`: el cliente espera JSON.
- `Authorization: Bearer <token>`: identifica una sesión autenticada.

Los encabezados no deben incluir contraseñas ni tokens en registros de depuración.

## 2.8 ¿Qué significan los códigos HTTP 200, 201, 400, 401, 404 y 500?

| Código | Significado | Ejemplo |
|---|---|---|
| `200 OK` | Operación correcta | Consulta o actualización exitosa |
| `201 Created` | Recurso creado | Tarea registrada |
| `400 Bad Request` | Solicitud inválida | Falta un campo requerido |
| `401 Unauthorized` | No hay autenticación válida | Token ausente o vencido |
| `404 Not Found` | No se encontró el recurso | ID de tarea inexistente |
| `500 Internal Server Error` | Error inesperado del servidor | Fallo al procesar una operación |

El cliente debe revisar `isSuccessful` y `code()`; no debe asumir que una solicitud funcionó solo porque Retrofit no lanzó una excepción.

## 2.9 ¿Qué es Retrofit y qué ventajas ofrece?

Retrofit es una biblioteca para Android que transforma una interfaz Kotlin anotada en un cliente HTTP. Las anotaciones (`@GET`, `@POST`, `@Body`, `@Path`) describen las rutas y los parámetros. Un convertidor como Gson procesa el JSON. Las funciones `suspend` permiten invocar la red sin bloquear el hilo principal.

## 2.10 ¿Por qué no realizar peticiones HTTP en el hilo principal?

Una conexión puede tardar por la red o por el servidor. Si bloquea el hilo principal, la interfaz deja de responder y Android puede mostrar un error ANR (Application Not Responding). Las llamadas suspendidas de Retrofit realizan el trabajo de red de forma asíncrona; la pantalla debe llamarlas desde una corrutina ligada a su ciclo de vida.

# 3. Implementación en Android Studio

## Paso 1. Dependencias

El proyecto administra versiones en `gradle/libs.versions.toml`. Se agregaron Retrofit y el convertidor Gson:

```toml
[versions]
retrofit = "2.11.0"
gson = "2.11.0"

[libraries]
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
```

En `app/build.gradle.kts`:

```kotlin
dependencies {
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
}
```

Después de modificar dependencias, Android Studio debe sincronizar Gradle.

## Paso 2. Permiso de Internet

En `app/src/main/AndroidManifest.xml`, el permiso se declara antes de `<application>`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Este permiso no muestra una ventana de autorización al usuario. No se habilitó tráfico HTTP sin cifrar; la URL real debe usar HTTPS.

## Paso 3. Modelos de datos

**Archivo:** `app/src/main/java/com/example/todolist/api/ApiModels.kt`

Los modelos describen el JSON propuesto. Las peticiones de registro e inicio de sesión incluyen la contraseña para que el servidor la valide y almacene con hash seguro. La contraseña nunca se incluye en `UsuarioApi`.

```kotlin
package com.example.todolist.api

data class UsuarioApi(
    val id: Int,
    val nombre: String,
    val correo: String
)

data class RegistroUsuarioRequest(
    val nombre: String,
    val correo: String,
    val contrasena: String
)

data class InicioSesionRequest(
    val correo: String,
    val contrasena: String
)

data class ActualizarUsuarioRequest(
    val nombre: String,
    val correo: String
)

data class SesionApiResponse(
    val usuario: UsuarioApi,
    val token: String
)

data class TareaApi(
    val id: Int,
    val titulo: String,
    val fechaHora: String,
    val completada: Boolean,
    val estado: String,
    val prioridad: String,
    val categoria: String
)

data class GuardarTareaRequest(
    val titulo: String,
    val fechaHora: String,
    val estado: String,
    val prioridad: String,
    val categoria: String
)

data class ErrorApiResponse(
    val codigo: String? = null,
    val mensaje: String? = null
)
```

## Paso 4. Interfaz de comunicación

**Archivo:** `app/src/main/java/com/example/todolist/api/TodoApiService.kt`

Las rutas de esta interfaz son las rutas propuestas en el contrato de la sección 4. `Response<T>` permite revisar el código HTTP y el cuerpo recibido.

```kotlin
package com.example.todolist.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TodoApiService {
    @POST("auth/register")
    suspend fun registrar(
        @Body request: RegistroUsuarioRequest
    ): Response<SesionApiResponse>

    @POST("auth/login")
    suspend fun iniciarSesion(
        @Body request: InicioSesionRequest
    ): Response<SesionApiResponse>

    @GET("users/me")
    suspend fun obtenerUsuario(
        @Header("Authorization") authorization: String
    ): Response<UsuarioApi>

    @PUT("users/me")
    suspend fun actualizarUsuario(
        @Header("Authorization") authorization: String,
        @Body request: ActualizarUsuarioRequest
    ): Response<UsuarioApi>

    @DELETE("users/me")
    suspend fun eliminarUsuario(
        @Header("Authorization") authorization: String
    ): Response<Unit>

    @GET("tasks")
    suspend fun obtenerTareas(
        @Header("Authorization") authorization: String
    ): Response<List<TareaApi>>

    @POST("tasks")
    suspend fun crearTarea(
        @Header("Authorization") authorization: String,
        @Body request: GuardarTareaRequest
    ): Response<TareaApi>

    @PUT("tasks/{id}")
    suspend fun actualizarTarea(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int,
        @Body request: GuardarTareaRequest
    ): Response<TareaApi>

    @DELETE("tasks/{id}")
    suspend fun eliminarTarea(
        @Header("Authorization") authorization: String,
        @Path("id") id: Int
    ): Response<Unit>
}
```

## Paso 5. Configurar Retrofit

**Archivo:** `app/src/main/java/com/example/todolist/api/RetrofitProvider.kt`

```kotlin
package com.example.todolist.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitProvider {
    // URL de ejemplo; reemplazarla cuando el servidor real esté disponible.
    private const val BASE_URL = "https://api.example.com/v1/"

    val service: TodoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TodoApiService::class.java)
    }
}
```

`https://api.example.com/v1/` es un marcador de ejemplo, no un servidor funcional. Retrofit exige que la URL base termine con `/`. Cuando se entregue el servidor, hay que reemplazarla por la URL HTTPS real.

## Paso 6. Consumir la API

**Archivo:** `app/src/main/java/com/example/todolist/api/TodoApiRepository.kt`

Este repositorio centraliza las llamadas y construye el encabezado Bearer para las rutas protegidas:

```kotlin
package com.example.todolist.api

import retrofit2.Response

class TodoApiRepository(
    private val service: TodoApiService = RetrofitProvider.service
) {
    suspend fun registrar(request: RegistroUsuarioRequest): Response<SesionApiResponse> =
        service.registrar(request)

    suspend fun iniciarSesion(request: InicioSesionRequest): Response<SesionApiResponse> =
        service.iniciarSesion(request)

    suspend fun obtenerUsuario(token: String): Response<UsuarioApi> =
        service.obtenerUsuario(token.bearer())

    suspend fun actualizarUsuario(
        token: String,
        request: ActualizarUsuarioRequest
    ): Response<UsuarioApi> = service.actualizarUsuario(token.bearer(), request)

    suspend fun eliminarUsuario(token: String): Response<Unit> =
        service.eliminarUsuario(token.bearer())

    suspend fun obtenerTareas(token: String): Response<List<TareaApi>> =
        service.obtenerTareas(token.bearer())

    suspend fun crearTarea(
        token: String,
        request: GuardarTareaRequest
    ): Response<TareaApi> = service.crearTarea(token.bearer(), request)

    suspend fun actualizarTarea(
        token: String,
        id: Int,
        request: GuardarTareaRequest
    ): Response<TareaApi> = service.actualizarTarea(token.bearer(), id, request)

    suspend fun eliminarTarea(token: String, id: Int): Response<Unit> =
        service.eliminarTarea(token.bearer(), id)

    private fun String.bearer(): String {
        require(isNotBlank()) { "El token de sesión no puede estar vacío." }
        return "Bearer $this"
    }
}
```

Ejemplo de uso desde una pantalla o ViewModel. La solicitud se inicia dentro de una corrutina; el ejemplo verifica tanto el código de respuesta como la presencia del cuerpo:

```kotlin
import java.io.IOException

lifecycleScope.launch {
    val response = todoApiRepository.obtenerTareas(token)
    if (!response.isSuccessful) {
        val detail = response.errorBody()?.string()
        mostrarError("HTTP ${response.code()}: ${detail ?: "Error del servidor"}")
        return@launch
    }

    val tareas = response.body()
        ?: throw IOException("El servidor respondió sin una lista de tareas.")
    mostrarTareas(tareas)
}
```

La capa anterior está lista para utilizarse cuando haya un servidor real. La pantalla actual sigue usando Room para sus operaciones porque el proyecto no tiene todavía una URL ni una API real contra la cual probar la autenticación o el CRUD. No se inventó un servidor ni se sustituyeron las funciones locales por llamadas que fallarían.

# 4. Contrato propuesto para solicitar la API

Este contrato es una propuesta para entregar al equipo que implementará el servidor. El servidor debe confirmar o ajustar las rutas, nombres de campos, reglas de validación, autenticación y códigos de respuesta antes de integrar la app.

## 4.1 Requisitos generales

- Base URL HTTPS, por ejemplo `https://servidor-de-la-institucion/v1/`.
- JSON UTF-8 en solicitudes y respuestas.
- Para rutas privadas, usar `Authorization: Bearer <token>`.
- Identificar al propietario de las tareas usando el token autenticado, no un correo que el cliente pueda cambiar libremente.
- Validar que el usuario autenticado solo consulte o modifique sus propias tareas.
- Guardar contraseñas como hash seguro en el servidor; nunca devolverlas en respuestas.
- Devolver errores JSON consistentes, por ejemplo:

```json
{
  "codigo": "VALIDATION_ERROR",
  "mensaje": "El título es obligatorio"
}
```

## 4.2 Rutas de usuarios

| Método | Ruta propuesta | Autenticación | Respuesta esperada |
|---|---|---|---|
| `POST` | `/auth/register` | No | `201` con usuario y token |
| `POST` | `/auth/login` | No | `200` con usuario y token |
| `GET` | `/users/me` | Sí | `200` con perfil actual |
| `PUT` | `/users/me` | Sí | `200` con perfil actualizado |
| `DELETE` | `/users/me` | Sí | `204` al eliminar la cuenta |

Ejemplo de solicitud para iniciar sesión:

```json
{
  "correo": "ana@example.com",
  "contrasena": "contraseña"
}
```

Ejemplo de respuesta:

```json
{
  "usuario": {
    "id": 23,
    "nombre": "Ana",
    "correo": "ana@example.com"
  },
  "token": "token-de-ejemplo"
}
```

## 4.3 Rutas de tareas

| Método | Ruta propuesta | Autenticación | Respuesta esperada |
|---|---|---|---|
| `GET` | `/tasks` | Sí | `200` con las tareas del usuario autenticado |
| `POST` | `/tasks` | Sí | `201` con la tarea creada |
| `PUT` | `/tasks/{id}` | Sí | `200` con la tarea actualizada |
| `DELETE` | `/tasks/{id}` | Sí | `204` al eliminarla |

Ejemplo de solicitud para crear una tarea:

```json
{
  "titulo": "Preparar entrega",
  "fechaHora": "2026-11-27T18:00:00Z",
  "estado": "PENDIENTE",
  "prioridad": "Alta",
  "categoria": "Escuela"
}
```

Ejemplo de tarea devuelta por el servidor:

```json
{
  "id": 104,
  "titulo": "Preparar entrega",
  "fechaHora": "2026-11-27T18:00:00Z",
  "completada": false,
  "estado": "PENDIENTE",
  "prioridad": "Alta",
  "categoria": "Escuela"
}
```

## 4.4 Códigos y validaciones que debe confirmar el servidor

- `200`: consulta o actualización correcta.
- `201`: usuario o tarea creados.
- `204`: cuenta o tarea eliminadas sin cuerpo de respuesta.
- `400`: datos faltantes o inválidos.
- `401`: credenciales o token inválidos.
- `404`: usuario o tarea no encontrados.
- `409`: correo ya registrado o conflicto de datos.
- `500`: error interno; la respuesta no debe revelar trazas ni secretos.
- Título de tarea: de 1 a 120 caracteres.
- Estado: `PENDIENTE`, `EN_PROGRESO` o `COMPLETADA`.
- Prioridad: `Alta`, `Media` o `Baja`.
- El servidor debe asociar cada tarea al usuario autenticado.

# 5. Cómo ejecutar y probar

1. Abrir en Android Studio el proyecto `TodoList_AndroidStudio`.
2. Sincronizar Gradle para descargar Retrofit y Gson.
3. Ejecutar `testDebugUnitTest` o compilar la variante `app`.
4. Antes de hacer una petición real, reemplazar `BASE_URL` por la URL HTTPS que entregue el servidor y confirmar el contrato de endpoints.
5. Probar primero registro e inicio de sesión; conservar el token de la respuesta en almacenamiento seguro.
6. Usar el token en `GET /tasks`, crear, actualizar y eliminar una tarea.
7. Probar respuestas `400`, `401`, `404` y errores de servidor para que la interfaz muestre mensajes comprensibles.

La compilación del código se verificó con `testDebugUnitTest`. No se pudo verificar una llamada HTTP real porque todavía no existe servidor ni URL de API.

# 6. Estado y limitación del proyecto

La aplicación ya tenía una base de datos local Room para usuarios y tareas. Esta actividad agrega la configuración Retrofit, los modelos, la interfaz HTTP, el repositorio de solicitudes y el permiso de Internet. Room se conserva para no romper la aplicación actual.

Para que las tareas se sincronicen realmente entre dispositivos, falta que el responsable del servidor entregue la URL base y confirme o implemente el contrato de la sección 4. En ese momento se conectará el flujo de inicio de sesión y las operaciones de tareas a `TodoApiRepository`, y se decidirá cómo migrar los datos locales existentes.
