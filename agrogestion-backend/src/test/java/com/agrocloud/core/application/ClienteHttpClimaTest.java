package com.agrocloud.core.application;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClienteHttpClimaTest {

    @Test
    void obtener_destinoInalcanzable_cortaPorTiempoDeConexion() {
        ClienteHttpClima cliente = new ClienteHttpClima(Duration.ofMillis(300), Duration.ofMillis(300));
        long inicio = System.nanoTime();

        assertThrows(ResourceAccessException.class,
                () -> cliente.obtener("http://192.0.2.1/clima"));

        long transcurridoMs = Duration.ofNanos(System.nanoTime() - inicio).toMillis();
        assertTrue(transcurridoMs < 3000, "La llamada tardó " + transcurridoMs + " ms");
    }
}
