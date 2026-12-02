package com.agrocloud.lecheria.application;

import com.agrocloud.core.application.port.ConsultaLecheriaChat;
import com.agrocloud.lecheria.model.entity.LecheriaAnimal;
import com.agrocloud.lecheria.model.entity.LecheriaEventoSanitario;
import com.agrocloud.lecheria.model.entity.LecheriaRegistroOrdene;
import com.agrocloud.lecheria.model.entity.LecheriaVentaLeche;
import com.agrocloud.lecheria.repository.LecheriaAnimalRepository;
import com.agrocloud.lecheria.repository.LecheriaEventoSanitarioRepository;
import com.agrocloud.lecheria.repository.LecheriaRegistroOrdeneRepository;
import com.agrocloud.lecheria.repository.LecheriaVentaLecheRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lee lechería sin que el chat abra los repositorios.
 */
@Service
public class AdaptadorConsultaLecheriaChat implements ConsultaLecheriaChat {

    private final LecheriaAnimalRepository animales;
    private final LecheriaRegistroOrdeneRepository ordenes;
    private final LecheriaEventoSanitarioRepository eventos;
    private final LecheriaVentaLecheRepository ventas;

    public AdaptadorConsultaLecheriaChat(
            LecheriaAnimalRepository animales,
            LecheriaRegistroOrdeneRepository ordenes,
            LecheriaEventoSanitarioRepository eventos,
            LecheriaVentaLecheRepository ventas) {
        this.animales = animales;
        this.ordenes = ordenes;
        this.eventos = eventos;
        this.ventas = ventas;
    }

    @Override
    public List<LecheriaAnimal> animalesPorEmpresa(Long idEmpresa) {
        return animales.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<LecheriaRegistroOrdene> ordenesPorEmpresa(Long idEmpresa) {
        return ordenes.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<LecheriaEventoSanitario> eventosPorEmpresa(Long idEmpresa) {
        return eventos.listarPorEmpresaId(idEmpresa);
    }

    @Override
    public List<LecheriaVentaLeche> ventasPorEmpresa(Long idEmpresa) {
        return ventas.listarPorEmpresaId(idEmpresa);
    }
}
