package com.agrocloud.core.application;

import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * Cliente HTTP de solo lectura para proveedores de clima.
 * Limita conexión y lectura. No reintenta: un segundo intento duplicaría
 * el consumo de cuota cuando el proveedor ya respondió tarde.
 */
@Component
public class ClienteHttpClima {

    public static final Duration TIEMPO_CONEXION = Duration.ofSeconds(5);
    public static final Duration TIEMPO_LECTURA = Duration.ofSeconds(10);

    private final RestTemplate cliente;

    public ClienteHttpClima() {
        this(TIEMPO_CONEXION, TIEMPO_LECTURA);
    }

    public ClienteHttpClima(Duration tiempoConexion, Duration tiempoLectura) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(tiempoConexion);
        fabrica.setReadTimeout(tiempoLectura);
        this.cliente = new RestTemplate(fabrica);
    }

    public ResponseEntity<String> obtener(String url) {
        return cliente.getForEntity(url, String.class);
    }
}
