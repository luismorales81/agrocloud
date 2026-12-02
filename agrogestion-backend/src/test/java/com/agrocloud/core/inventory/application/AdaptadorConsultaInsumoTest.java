package com.agrocloud.core.inventory.application;

import com.agrocloud.core.domain.User;
import com.agrocloud.core.inventory.domain.Insumo;
import com.agrocloud.core.inventory.infrastructure.InsumoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdaptadorConsultaInsumoTest {

    @Mock
    private InsumoRepository repositorio;

    @InjectMocks
    private AdaptadorConsultaInsumo adaptador;

    @Test
    void porId_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.findById(3L)).thenReturn(Optional.of(insumo));

        assertSame(insumo, adaptador.porId(3L).orElseThrow());
    }

    @Test
    void contarTodos_delegaCount() {
        when(repositorio.count()).thenReturn(11L);

        assertEquals(11L, adaptador.contarTodos());
    }

    @Test
    void contarPorUsuario_delegaLaMismaConsulta() {
        when(repositorio.countByUserId(2L)).thenReturn(4L);

        assertEquals(4L, adaptador.contarPorUsuario(2L));
    }

    @Test
    void porUsuario_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.findByUserId(2L)).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.porUsuario(2L).get(0));
    }

    @Test
    void todosConUsuario_traeElUsuarioEnLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.listarTodosConUsuario()).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.todosConUsuario().get(0));
    }

    @Test
    void porIdConUsuario_traeElUsuarioEnLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.buscarPorIdConUsuario(8L)).thenReturn(Optional.of(insumo));

        assertSame(insumo, adaptador.porIdConUsuario(8L).orElseThrow());
    }

    @Test
    void guardarConUsuario_leeElNombreAntesDeSalir() {
        Insumo insumo = new Insumo();
        User usuario = org.mockito.Mockito.mock(User.class);
        insumo.setUser(usuario);
        when(repositorio.save(insumo)).thenReturn(insumo);
        when(usuario.getUsername()).thenReturn("ana");

        assertSame(insumo, adaptador.guardarConUsuario(insumo));
        verify(usuario).getUsername();
    }

    @Test
    void todos_delegaFindAll() {
        Insumo insumo = new Insumo();
        when(repositorio.findAll()).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.todos().get(0));
    }

    @Test
    void activosPorEmpresa_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.findByEmpresaIdAndActivoTrue(6L)).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.activosPorEmpresa(6L).get(0));
    }

    @Test
    void porIdConEmpresa_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.buscarPorIdConEmpresa(5L)).thenReturn(Optional.of(insumo));

        assertSame(insumo, adaptador.porIdConEmpresa(5L).orElseThrow());
    }

    @Test
    void guardar_delegaSave() {
        Insumo insumo = new Insumo();
        when(repositorio.save(insumo)).thenReturn(insumo);

        assertSame(insumo, adaptador.guardar(insumo));
    }

    @Test
    void filasPorEmpresa_delegaLaMismaConsulta() {
        Object[] fila = new Object[] {1L, "Urea"};
        when(repositorio.listarFilasPorEmpresa(6L)).thenReturn(List.<Object[]>of(fila));

        assertSame(fila, adaptador.filasPorEmpresa(6L).get(0));
    }

    @Test
    void activos_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.findByActivoTrue()).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.activos().get(0));
    }

    @Test
    void accesiblesPorUsuario_delegaLaMismaConsulta() {
        User usuario = new User();
        Insumo insumo = new Insumo();
        when(repositorio.findAccessibleByUser(usuario)).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.accesiblesPorUsuario(usuario).get(0));
    }

    @Test
    void stockBajoPorUsuario_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        when(repositorio.findStockBajoByUserId(2L)).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.stockBajoPorUsuario(2L).get(0));
    }

    @Test
    void proximosAVencerPorUsuario_delegaLaMismaConsulta() {
        Insumo insumo = new Insumo();
        LocalDate limite = LocalDate.of(2026, 12, 18);
        when(repositorio.findProximosAVencerByUserId(2L, limite)).thenReturn(List.of(insumo));

        assertSame(insumo, adaptador.proximosAVencerPorUsuario(2L, limite).get(0));
    }

    @Test
    void existe_delegaLaMismaConsulta() {
        when(repositorio.existsById(9L)).thenReturn(false);

        assertFalse(adaptador.existe(9L));
    }

    @Test
    void eliminar_delegaDelete() {
        Insumo insumo = new Insumo();

        adaptador.eliminar(insumo);

        verify(repositorio).delete(insumo);
    }

    @Test
    void eliminarPorId_delegaDeleteById() {
        adaptador.eliminarPorId(9L);

        verify(repositorio).deleteById(9L);
    }
}
