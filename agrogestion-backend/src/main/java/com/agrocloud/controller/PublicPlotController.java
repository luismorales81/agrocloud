package com.agrocloud.controller;

import com.agrocloud.core.application.port.ConsultaLotesPublicos;
import com.agrocloud.dto.PlotDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/public/lotes")
public class PublicPlotController {

    @Autowired
    private ConsultaLotesPublicos consultaLotesPublicos;

    /**
     * Obtiene todos los lotes (público para el balance)
     */
    @GetMapping
    public ResponseEntity<List<PlotDTO>> getAllPlots() {
        try {
            return ResponseEntity.ok(consultaLotesPublicos.activos());
        } catch (Exception e) {
            System.err.println("Error en getAllPlots: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }
    }

    /**
     * Obtiene lotes por usuario ID (público para el balance)
     */
    @GetMapping("/usuario/{userId}")
    public ResponseEntity<List<PlotDTO>> getPlotsByUser(@PathVariable Long userId) {
        try {
            return ResponseEntity.ok(consultaLotesPublicos.activosDeUsuario(userId));
        } catch (Exception e) {
            System.err.println("Error en getPlotsByUser: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }
    }

    /**
     * Endpoint de prueba
     */
    @GetMapping("/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("PublicPlotController funcionando correctamente");
    }

}
