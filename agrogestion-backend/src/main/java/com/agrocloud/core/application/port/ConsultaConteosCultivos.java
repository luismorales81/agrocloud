package com.agrocloud.core.application.port;

/**
 * Conteos de cultivos para el tablero del core.
 * La implementación está en cultivos. El core no abre esos repositorios.
 */
public interface ConsultaConteosCultivos {

    long contarCampos(Long idUsuario);

    /** Tamaño de la lista de campos activos, igual que el tablero de administrador. */
    long contarCamposActivos(Long idUsuario);

    long contarLotesActivos(Long idUsuario);

    /** Tamaño de la lista de lotes del usuario, incluidos los inactivos. */
    long contarLotes(Long idUsuario);

    long contarCultivos(Long idUsuario);

    /** Tamaño de la lista usada para estimar el valor de cultivos. */
    long contarCultivosListados(Long idUsuario);

    long contarMaquinaria(Long idUsuario);

    /** Tamaño de la lista usada para estimar el valor de maquinaria. */
    long contarMaquinariaListada(Long idUsuario);

    long contarLabores(Long idUsuario);

    long contarCosechas(Long idUsuario);

    long contarCamposTotales();

    long contarLotesTotales();

    long contarCultivosTotales();

    long contarMaquinariaTotal();

    long contarLaboresTotales();
}
