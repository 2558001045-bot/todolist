package com.example.todolist.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RetrofitProviderTest {
    @Test
    fun acceptsHttpAndHttpsBaseUrlsWithTrailingSlash() {
        assertEquals(
            "https://api.example.test/v1/",
            RetrofitProvider.validarBaseUrl(" https://api.example.test/v1/ ")
        )
        assertEquals(
            "http://api.example.test/v1/",
            RetrofitProvider.validarBaseUrl("http://api.example.test/v1/")
        )
    }

    @Test
    fun rejectsMissingOrInsecureBaseUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            RetrofitProvider.validarBaseUrl("")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RetrofitProvider.validarBaseUrl("ftp://api.example.test/")
        }
    }

    @Test
    fun rejectsBaseUrlWithoutTrailingSlash() {
        assertThrows(IllegalArgumentException::class.java) {
            RetrofitProvider.validarBaseUrl("https://api.example.test/v1")
        }
    }

    @Test
    fun rejectsCredentialsEmbeddedInBaseUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            RetrofitProvider.validarBaseUrl("https://user:password@api.example.test/v1/")
        }
    }
}
