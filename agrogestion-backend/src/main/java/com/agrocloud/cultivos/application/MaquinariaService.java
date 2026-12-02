package com.agrocloud.cultivos.application;
import com.agrocloud.core.domain.Empresa;

import com.agrocloud.cultivos.domain.Maquinaria;
import com.agrocloud.core.domain.User;
import com.agrocloud.model.enums.RolEmpresa;
import com.agrocloud.cultivos.infrastructure.MaquinariaRepository;
import com.agrocloud.core.security.ServicioSeguridadContexto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service("maquinariaServiceCultivos")
@Transactional
public class MaquinariaService {

    @Autowired
    private MaquinariaRepository maquinariaRepository;

    @Autowired
    private ServicioSeguridadContexto servicioSeguridadContexto;


    // Obtener todas las maquinarias (para administración global)
    public List<Maquinaria> getAllMaquinaria() {
        return maquinariaRepository.findAll();
    }

    // Obtener todas las maquinarias accesibles por un usuario
    public List<Maquinaria> getMaquinariasByUser(User user) {
        try {
            System.out.println("[MAQUINARIA_SERVICE] Iniciando getMaquinariasByUser para usuario: " + user.getEmail());
            System.out.println("[MAQUINARIA_SERVICE] Usuario esAdmin: " + user.isAdmin());
            
            List<Maquinaria> maquinarias;
            
            if (user.isAdmin() || 
                user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO) || 
                user.tieneRolEnEmpresa(RolEmpresa.OPERARIO) ||
                user.tieneRolEnEmpresa(RolEmpresa.CONSULTOR_EXTERNO)) {
                // Admin, JEFE_CAMPO, OPERARIO y CONSULTOR_EXTERNO ven todas las maquinarias de la empresa (solo lectura para OPERARIO y CONSULTOR_EXTERNO)
                System.out.println("[MAQUINARIA_SERVICE] Usuario es admin/JEFE_CAMPO/OPERARIO/CONSULTOR_EXTERNO, obteniendo todas las maquinarias");
                maquinarias = maquinariaRepository.findAll();
                System.out.println("[MAQUINARIA_SERVICE] Total de maquinarias encontradas: " + maquinarias.size());
            } else {
                // Usuario ve sus maquinarias y las de sus sub-usuarios
                System.out.println("[MAQUINARIA_SERVICE] Usuario no es admin, obteniendo maquinarias accesibles");
                maquinarias = maquinariaRepository.findAccessibleByUser(user);
                System.out.println("[MAQUINARIA_SERVICE] Maquinarias accesibles encontradas: " + maquinarias.size());
            }

            // Excluir registros dados de baja (activo = false)
            maquinarias = maquinarias.stream()
                    .filter(m -> Boolean.TRUE.equals(m.getActivo()))
                    .toList();
            
            // Inicializar relaciones lazy para evitar LazyInitializationException en serialización JSON
            if (maquinarias != null) {
                maquinarias.forEach(maquinaria -> {
                    if (maquinaria.getEmpresa() != null) {
                        maquinaria.getEmpresa().getId(); // Inicializar empresa
                    }
                    if (maquinaria.getUser() != null) {
                        maquinaria.getUser().getId(); // Inicializar usuario
                    }
                });
            }
            
            return maquinarias;
        } catch (Exception e) {
            System.err.println("[MAQUINARIA_SERVICE] ERROR en getMaquinariasByUser: " + e.getMessage());
            System.err.println("[MAQUINARIA_SERVICE] Stack trace completo:");
            e.printStackTrace();
            throw new RuntimeException("Error al obtener maquinarias del usuario: " + e.getMessage(), e);
        }
    }

    // Obtener maquinaria por ID (con validación de acceso)
    public Optional<Maquinaria> getMaquinariaById(Long id, User user) {
        Optional<Maquinaria> maquinaria = maquinariaRepository.findById(id);
        
        if (maquinaria.isPresent()) {
            Maquinaria m = maquinaria.get();
            if (user.isAdmin() || user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO) || user.canAccessUser(m.getUser())) {
                return maquinaria;
            }
        }
        
        return Optional.empty();
    }

    // Crear nueva maquinaria
    public Maquinaria createMaquinaria(Maquinaria maquinaria, User user) {
        maquinaria.setUser(user);
        maquinaria.setEmpresa(empresaDeAlta(user));
        return maquinariaRepository.save(maquinaria);
    }

    // Actualizar maquinaria (con validación de acceso)
    public Optional<Maquinaria> updateMaquinaria(Long id, Maquinaria maquinariaData, User user) {
        Optional<Maquinaria> existingMaquinaria = maquinariaRepository.findById(id);
        
        if (existingMaquinaria.isPresent()) {
            Maquinaria maquinaria = existingMaquinaria.get();
            
            // Verificar acceso
            if (user.isAdmin() || user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO) || user.canAccessUser(maquinaria.getUser())) {
                // Actualizar campos básicos
                maquinaria.setNombre(maquinariaData.getNombre());
                maquinaria.setDescripcion(maquinariaData.getDescripcion());
                maquinaria.setMarca(maquinariaData.getMarca());
                maquinaria.setModelo(maquinariaData.getModelo());
                maquinaria.setAnioFabricacion(maquinariaData.getAnioFabricacion());
                maquinaria.setNumeroSerie(maquinariaData.getNumeroSerie());
                maquinaria.setEstado(maquinariaData.getEstado());
                
                // Actualizar campos de costos
                maquinaria.setKilometrosUso(maquinariaData.getKilometrosUso());
                maquinaria.setCostoPorHora(maquinariaData.getCostoPorHora());
                maquinaria.setKilometrosMantenimientoIntervalo(maquinariaData.getKilometrosMantenimientoIntervalo());
                maquinaria.setUltimoMantenimientoKilometros(maquinariaData.getUltimoMantenimientoKilometros());
                maquinaria.setRendimientoCombustible(maquinariaData.getRendimientoCombustible());
                maquinaria.setUnidadRendimiento(maquinariaData.getUnidadRendimiento());
                maquinaria.setCostoCombustiblePorLitro(maquinariaData.getCostoCombustiblePorLitro());
                maquinaria.setValorActual(maquinariaData.getValorActual());
                maquinaria.setFechaCompra(maquinariaData.getFechaCompra());
                maquinaria.setTipo(maquinariaData.getTipo());
                
                return Optional.of(maquinariaRepository.save(maquinaria));
            }
        }
        
        return Optional.empty();
    }

    // Eliminar maquinaria lógicamente (con validación de acceso)
    public boolean deleteMaquinaria(Long id, User user) {
        Optional<Maquinaria> maquinaria = maquinariaRepository.findById(id);
        
        if (maquinaria.isPresent()) {
            Maquinaria m = maquinaria.get();
            if (user.isAdmin() || user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO) || user.canAccessUser(m.getUser())) {
                m.setActivo(false);
                maquinariaRepository.save(m);
                return true;
            }
        }
        
        return false;
    }

    // Eliminar maquinaria físicamente (solo para administradores y JEFE_CAMPO)
    public boolean deleteMaquinariaFisicamente(Long id, User user) {
        if (!user.isAdmin() && !user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO)) {
            return false;
        }
        
        Optional<Maquinaria> maquinaria = maquinariaRepository.findById(id);
        if (maquinaria.isPresent()) {
            maquinariaRepository.delete(maquinaria.get());
            return true;
        }
        
        return false;
    }

    // Buscar maquinaria por nombre
    public List<Maquinaria> searchMaquinariaByName(String nombre, User user) {
        if (user.isAdmin() || user.tieneRolEnEmpresa(RolEmpresa.JEFE_CAMPO)) {
            // Admin o JEFE_CAMPO buscan en todas las maquinarias
            return maquinariaRepository.findAll().stream()
                    .filter(m -> m.getNombre().toLowerCase().contains(nombre.toLowerCase()))
                    .toList();
        } else {
            // Usuario busca solo en sus maquinarias accesibles
            return maquinariaRepository.findAccessibleByUser(user).stream()
                    .filter(m -> m.getNombre().toLowerCase().contains(nombre.toLowerCase()))
                    .toList();
        }
    }

    // Obtener estadísticas de maquinaria por usuario
    public MaquinariaStats getMaquinariaStats(User user) {
        List<Maquinaria> maquinarias = getMaquinariasByUser(user);
        
        long total = maquinarias.size();
        long activas = maquinarias.stream().filter(m -> Maquinaria.EstadoMaquinaria.ACTIVA.equals(m.getEstado())).count();
        long operativas = maquinarias.stream()
                .filter(m -> Maquinaria.EstadoMaquinaria.ACTIVA.equals(m.getEstado()))
                .count();
        
        return new MaquinariaStats(total, activas, operativas);
    }

    private Empresa empresaDeAlta(User user) {
        try {
            return servicioSeguridadContexto.obtenerEmpresaActual();
        } catch (RuntimeException ex) {
            return user.getEmpresa();
        }
    }

    // Clase interna para estadísticas
    public static class MaquinariaStats {
        private final long total;
        private final long activas;
        private final long operativas;

        public MaquinariaStats(long total, long activas, long operativas) {
            this.total = total;
            this.activas = activas;
            this.operativas = operativas;
        }

        public long getTotal() { return total; }
        public long getActivas() { return activas; }
        public long getOperativas() { return operativas; }
    }
}
