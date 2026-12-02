package com.agrocloud.core.application.port;

import com.agrocloud.lecheria.model.entity.LecheriaAnimal;
import com.agrocloud.lecheria.model.entity.LecheriaEventoSanitario;
import com.agrocloud.lecheria.model.entity.LecheriaRegistroOrdene;
import com.agrocloud.lecheria.model.entity.LecheriaVentaLeche;

import java.util.List;

/**
 * Lecturas de lechería que el chat usa sin abrir los repositorios.
 */
public interface ConsultaLecheriaChat {

    List<LecheriaAnimal> animalesPorEmpresa(Long idEmpresa);

    List<LecheriaRegistroOrdene> ordenesPorEmpresa(Long idEmpresa);

    List<LecheriaEventoSanitario> eventosPorEmpresa(Long idEmpresa);

    List<LecheriaVentaLeche> ventasPorEmpresa(Long idEmpresa);
}
