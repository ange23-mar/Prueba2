package com.example.testutil

import android.app.Application
import com.example.Retrofit.ApiService
import com.example.Retrofit.RetrofitClient
import com.example.repository.data.AppDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Before
import org.junit.Rule

/**
 * Base para probar ViewModels sin dispositivo:
 * - Dispatchers.Main -> dispatcher de pruebas
 * - AppDatabase.getDatabase() -> mock (los repositorios se simulan con mockkConstructor)
 * - RetrofitClient.instance -> mock de ApiService (sin llamadas reales a Render)
 */
abstract class ViewModelTestBase {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Para pruebas JVM puras. Las pruebas con Robolectric usan ApplicationProvider. */
    protected val application: Application by lazy { mockk(relaxed = true) }
    protected val api: ApiService = mockk(relaxed = true)

    @Before
    fun setUpBase() {
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns mockk(relaxed = true)

        mockkObject(RetrofitClient)
        every { RetrofitClient.instance } returns api
    }

    @After
    fun tearDownBase() {
        unmockkAll()
    }
}
