package cl.duoc.gestionmovil.ui.dashboard

import cl.duoc.gestionmovil.network.ClimaActual
import cl.duoc.gestionmovil.network.ClimaApiService
import cl.duoc.gestionmovil.network.ClimaResponse
import cl.duoc.gestionmovil.network.IndicadorDetalle
import cl.duoc.gestionmovil.network.IndicadoresApiService
import cl.duoc.gestionmovil.network.IndicadoresResponse
import cl.duoc.gestionmovil.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import javax.net.ssl.SSLHandshakeException

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var indicadoresApi: IndicadoresApiService
    private lateinit var climaApi: ClimaApiService

    @Before
    fun setUp() {
        indicadoresApi = mockk()
        climaApi = mockk()
    }

    @Test
    fun `cargarIndicadores emite Exito cuando ambas APIs responden correctamente`() = runTest {
        coEvery { indicadoresApi.obtenerIndicadores() } returns IndicadoresResponse(
            dolar = IndicadorDetalle(
                codigo = "dolar",
                nombre = "Dólar observado",
                unidadMedida = "Pesos",
                fecha = "2026-12-03",
                valor = 950.5
            )
        )
        coEvery { climaApi.obtenerClimaActual() } returns ClimaResponse(
            currentWeather = ClimaActual(temperature = 25.0, windspeed = 10.0, weathercode = 0)
        )

        val viewModel = DashboardViewModel(indicadoresApi, climaApi)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is IndicadoresUiState.Exito)
        state as IndicadoresUiState.Exito
        assertEquals("950.5", state.valorDolar)
        assertEquals("25.0", state.temperatura)
        assertEquals("10.0", state.viento)
        assertEquals("Despejado", state.descripcionClima)
    }

    @Test
    fun `cargarIndicadores no crashea y mantiene clima si mindicador falla con SSLHandshakeException`() = runTest {
        coEvery { indicadoresApi.obtenerIndicadores() } throws SSLHandshakeException("connection closed")
        coEvery { climaApi.obtenerClimaActual() } returns ClimaResponse(
            currentWeather = ClimaActual(temperature = 26.7, windspeed = 5.5, weathercode = 1)
        )

        val viewModel = DashboardViewModel(indicadoresApi, climaApi)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is IndicadoresUiState.Exito)
        state as IndicadoresUiState.Exito
        assertEquals("N/D", state.valorDolar)
        assertEquals("26.7", state.temperatura)
        assertEquals("Parcialmente nublado", state.descripcionClima)
    }

    @Test
    fun `cargarIndicadores emite Error si ambas APIs fallan`() = runTest {
        coEvery { indicadoresApi.obtenerIndicadores() } throws IOException("unexpected end of stream")
        coEvery { climaApi.obtenerClimaActual() } throws IOException("timeout")

        val viewModel = DashboardViewModel(indicadoresApi, climaApi)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is IndicadoresUiState.Error)
    }
}
