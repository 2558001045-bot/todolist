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

Preparar la aplicación TODO List en Android Studio con Kotlin para comunicarse con la API HTTP que proporcionó el profesor. El cliente debe poder enviar solicitudes, recibir JSON y revisar los códigos de respuesta del servidor.

La aplicación tiene una base de datos local Room. Para conectar Retrofit a la API del profesor todavía se necesita su contrato exacto: URL base, rutas, métodos HTTP, autenticación y formato JSON. Esos datos no aparecen en el proyecto ni en el PDF de la Actividad 2 compartido aquí. Por ese motivo este documento no inventa rutas ni afirma que la conexión real ya funciona.

# 2. Conceptos solicitados

## 2.1 ¿Qué es la arquitectura cliente-servidor?

Es una forma de dividir el trabajo entre dos partes. El cliente, en este caso la aplicación Android, solicita información o una operación. El servidor recibe la solicitud, valida permisos y datos, consulta o modifica la base de datos y devuelve una respuesta. La aplicación no debe conectarse directamente a la base de datos del servidor.

## 2.2 ¿Qué es HTTP y cuál es su función?

HTTP es un protocolo de comunicación de tipo solicitud-respuesta. El cliente indica un método, una ruta, encabezados y, cuando se necesita, un cuerpo con datos. El servidor responde con un código de estado y, normalmente, un cuerpo con JSON.

## 2.3 ¿Qué diferencias existen entre HTTP y HTTPS?

HTTP transmite los datos sin cifrado de transporte. HTTPS utiliza TLS para cifrar la comunicación y autenticar el servidor. Para enviar contraseñas o tokens se debe usar HTTPS; no se deben enviar credenciales por HTTP en producción.

## 2.4 ¿Qué es una API REST?

Es una interfaz web organizada alrededor de recursos, por ejemplo usuarios y tareas. Usa métodos HTTP para consultar o modificar esos recursos. Las rutas y reglas concretas dependen de la API que proporcione el servidor.

## 2.5 ¿Qué diferencia existe entre GET, POST, PUT, PATCH y DELETE?

| Método | Uso común |
|---|---|
| `GET` | Consultar un recurso sin modificarlo |
| `POST` | Crear un recurso o iniciar una operación |
| `PUT` | Reemplazar los datos de un recurso existente |
| `PATCH` | Cambiar solo algunos campos |
| `DELETE` | Eliminar un recurso |

El servidor determina cuáles de estos métodos implementa en cada ruta.

## 2.6 ¿Qué es JSON y por qué se utiliza?

JSON es un formato de texto para representar datos con pares de nombre y valor, listas y objetos. Es legible y ampliamente compatible. Gson permite convertir JSON a objetos Kotlin y objetos Kotlin a JSON. Los nombres y tipos exactos deben coincidir con la API del profesor.

## 2.7 ¿Qué función desempeñan los encabezados HTTP?

Los encabezados transportan metadatos de la solicitud o respuesta. Ejemplos habituales son:

- `Content-Type: application/json`: el cuerpo contiene JSON.
- `Accept: application/json`: el cliente espera JSON.
- `Authorization: Bearer <token>`: identifica una sesión autenticada, si la API usa tokens.

La API del profesor debe confirmar qué encabezados requiere.

## 2.8 ¿Qué significan los códigos HTTP 200, 201, 400, 401, 404 y 500?

| Código | Significado habitual |
|---|---|
| `200 OK` | Operación correcta |
| `201 Created` | Recurso creado |
| `400 Bad Request` | Solicitud inválida |
| `401 Unauthorized` | No hay autenticación válida |
| `404 Not Found` | No se encontró el recurso |
| `500 Internal Server Error` | Error inesperado del servidor |

El cliente debe revisar `isSuccessful` y `code()`; no debe asumir que una solicitud funcionó solo porque Retrofit no lanzó una excepción.

## 2.9 ¿Qué es Retrofit y qué ventajas ofrece?

Retrofit es una biblioteca para Android que transforma una interfaz Kotlin anotada en un cliente HTTP. Las anotaciones describen rutas, métodos y parámetros. Un convertidor como Gson procesa el JSON. Las funciones `suspend` permiten integrar las llamadas de red sin bloquear el hilo principal.

## 2.10 ¿Por qué no realizar peticiones HTTP en el hilo principal?

Una conexión puede tardar por la red o por el servidor. Si bloquea el hilo principal, la interfaz deja de responder y Android puede mostrar un error ANR (Application Not Responding). Las llamadas suspendidas de Retrofit realizan el trabajo de red de forma asíncrona; la pantalla debe llamarlas desde una corrutina ligada a su ciclo de vida.

# 3. Preparación realizada en Android Studio

## Paso 1. Dependencias

Se agregaron Retrofit y el convertidor Gson al catálogo `gradle/libs.versions.toml`:

```toml
[versions]
retrofit = "2.11.0"

[libraries]
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
```

Y a `app/build.gradle.kts`:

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

Este permiso no muestra una ventana de autorización al usuario.

## Paso 3. Modelos de datos

El proyecto ya tiene el modelo local `TareaEntity` en `app/src/main/java/com/example/todolist/AppDatabase.kt`. Ese modelo se usa con Room y no se debe asumir que su JSON coincide con el servidor. Los DTOs de Retrofit se crearán cuando se conozcan los nombres, tipos y campos que devuelve la API.

## Paso 4. Interfaz de comunicación

La interfaz Retrofit no se ha definido todavía. Necesita las rutas y métodos reales del servidor. Inventarlos podría producir un cliente que compile, pero que siempre falle al solicitar datos.

## Paso 5. Configurar Retrofit

**Archivo:** `app/src/main/java/com/example/todolist/api/RetrofitProvider.kt`

```kotlin
package com.example.todolist.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitProvider {
    // URL temporal; sustituir por la URL HTTPS que compartió el profesor.
    private const val BASE_URL = "https://api.example.com/"

    val client: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
```

`https://api.example.com/` es un marcador, no el servidor del profesor. Retrofit exige que la URL base termine con `/`. No se deben ejecutar llamadas hasta reemplazarla por la URL real.

## Paso 6. Consumir la API

La interfaz de servicio, los modelos de respuesta y el repositorio de solicitudes quedan pendientes de la documentación real de la API. Cuando se reciba, se crearán las funciones Retrofit con las rutas y tipos correctos, y se llamarán desde una corrutina para mantener libre la interfaz.

La aplicación actual conserva Room para que inicio de sesión y tareas sigan funcionando localmente mientras se obtiene el contrato correcto. Todavía no sincroniza datos con el servidor.

# 4. Información necesaria de la API del profesor

Para terminar el cliente sin adivinar, se necesita compartir alguno de estos materiales: URL o IP y puerto del servidor, documentación Swagger/OpenAPI, colección Postman, PDF, README o capturas de los endpoints.

La documentación debe indicar:

1. La URL base y si usa HTTPS o HTTP.
2. Las rutas y métodos para registro, inicio de sesión y operaciones de usuarios/tareas.
3. Los parámetros de ruta o consulta requeridos.
4. El JSON exacto de cada solicitud y respuesta, con nombres y tipos de campos.
5. Si la autenticación usa token, cómo se obtiene, cómo se envía y cuándo vence.
6. Los códigos de respuesta y el formato de los errores.
7. Datos de prueba y cómo acceder al servidor desde la laptop o emulador.

Si el servidor está en la laptop de un compañero, el emulador debe usar la dirección IPv4 de esa laptop y el puerto del servidor, no `localhost`. Ambos equipos deben estar en la red permitida, el servidor debe aceptar conexiones desde otros dispositivos y el firewall debe permitir ese puerto. Si el servidor solo admite HTTP, Android puede bloquear tráfico sin cifrar; se debe confirmar con el profesor cómo habilitarlo únicamente para pruebas o usar HTTPS.

# 5. Cómo terminar la integración

1. Obtener la documentación/API que compartió el profesor y confirmar la URL desde el dispositivo o emulador.
2. Sustituir `BASE_URL` por la URL real.
3. Crear DTOs que coincidan exactamente con los JSON documentados.
4. Definir la interfaz Retrofit con las rutas y métodos reales.
5. Conectar autenticación y operaciones de tareas de la app a ese servicio.
6. Verificar respuestas exitosas y errores, y probar consulta, registro, actualización y eliminación.
7. Completar estudiante, grupo y fecha en la portada del documento antes de entregar.

La configuración Retrofit compila, pero no se pudo probar una llamada HTTP real porque la URL y el contrato del profesor no se han compartido en este proyecto/conversación. La aplicación todavía usa Room para sus operaciones.
