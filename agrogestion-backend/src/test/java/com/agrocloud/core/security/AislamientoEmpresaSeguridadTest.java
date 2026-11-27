package com.agrocloud.core.security;

import com.agrocloud.core.application.JwtService;
import com.agrocloud.core.domain.Egreso;
import com.agrocloud.core.domain.Empresa;
import com.agrocloud.core.domain.Ingreso;
import com.agrocloud.core.domain.User;
import com.agrocloud.core.domain.UsuarioEmpresa;
import com.agrocloud.core.infrastructure.EgresoRepository;
import com.agrocloud.core.infrastructure.EmpresaRepository;
import com.agrocloud.core.infrastructure.IngresoRepository;
import com.agrocloud.core.infrastructure.UserRepository;
import com.agrocloud.core.infrastructure.UsuarioEmpresaRepository;
import com.agrocloud.cultivos.domain.Field;
import com.agrocloud.cultivos.domain.Plot;
import com.agrocloud.cultivos.infrastructure.FieldRepository;
import com.agrocloud.cultivos.infrastructure.PlotRepository;
import com.agrocloud.model.enums.EstadoUsuarioEmpresa;
import com.agrocloud.model.enums.RolEmpresa;
import com.agrocloud.trazabilidad.domain.TrazabilidadReporte;
import com.agrocloud.trazabilidad.infrastructure.TrazabilidadReporteRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Aislamiento entre empresas y autenticación contra el backend de test, con filtros activos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AislamientoEmpresaSeguridadTest {

    @Autowired private MockMvc mockMvc;
    @Autowired @Qualifier("jwtServiceCore") private JwtService jwtService;
    @Autowired private ServicioSesionToken servicioSesionToken;
    @Autowired @Qualifier("userRepositoryCore") private UserRepository userRepository;
    @Autowired @Qualifier("empresaRepositoryCore") private EmpresaRepository empresaRepository;
    @Autowired @Qualifier("usuarioEmpresaRepositoryCore") private UsuarioEmpresaRepository usuarioEmpresaRepository;
    @Autowired @Qualifier("ingresoRepositoryCore") private IngresoRepository ingresoRepository;
    @Autowired @Qualifier("egresoRepositoryCore") private EgresoRepository egresoRepository;
    @Autowired @Qualifier("fieldRepositoryCultivos") private FieldRepository fieldRepository;
    @Autowired @Qualifier("plotRepositoryCultivos") private PlotRepository plotRepository;
    @Autowired private TrazabilidadReporteRepository trazabilidadReporteRepository;

    @Value("${jwt.secret}")
    private String secretoJwt;

    private String sufijo;
    private User usuarioA;
    private User usuarioB;
    private Empresa empresaB;
    private Ingreso ingresoB;
    private Plot loteB;
    private String tokenA;
    private String conceptoAjeno;

    @BeforeEach
    void preparar() {
        sufijo = String.valueOf(System.nanoTime());
        conceptoAjeno = "INGRESO-AJENO-" + sufijo;
        usuarioA = guardarUsuario("op-a-" + sufijo, "op-a-" + sufijo + "@test.local");
        usuarioB = guardarUsuario("op-b-" + sufijo, "op-b-" + sufijo + "@test.local");
        Empresa empresaA = guardarEmpresa("Empresa A " + sufijo);
        empresaB = guardarEmpresa("Empresa B " + sufijo);
        vincular(usuarioA, empresaA);
        vincular(usuarioB, empresaB);
        ingresoB = new Ingreso(conceptoAjeno, Ingreso.TipoIngreso.OTROS_INGRESOS, new BigDecimal("10.00"),
                LocalDate.of(2026, 1, 15), usuarioB);
        ingresoB.setEmpresaId(empresaB.getId());
        ingresoB = ingresoRepository.save(ingresoB);

        Field campo = new Field("Campo B " + sufijo, "Sur", new BigDecimal("10.00"));
        campo.setUser(usuarioB);
        campo.setEmpresa(empresaB);
        campo.setFechaCreacion(LocalDateTime.now());
        campo = fieldRepository.save(campo);
        loteB = new Plot("Lote B " + sufijo, new BigDecimal("5.00"), campo);
        loteB.setUser(usuarioB);
        loteB.setActivo(true);
        loteB = plotRepository.save(loteB);

        Egreso egreso = new Egreso();
        egreso.setConcepto("EGRESO-AJENO-" + sufijo);
        egreso.setTipo(Egreso.TipoEgreso.OTROS);
        egreso.setFecha(LocalDate.of(2026, 1, 15));
        egreso.setCostoTotal(new BigDecimal("8.00"));
        egreso.setUser(usuarioB);
        egreso.setEmpresaId(empresaB.getId());
        egreso.setLote(loteB);
        egresoRepository.save(egreso);

        tokenA = tokenDe(usuarioA);
    }

    @Test
    void usuarioDeEmpresaANoConsultaIngresoDeEmpresaB() throws Exception {
        mockMvc.perform(get("/api/v1/ingresos/" + ingresoB.getId()).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    @Test
    void usuarioDeEmpresaANoModificaIngresoDeEmpresaB() throws Exception {
        String cuerpo = """
                {"concepto":"cambiado","tipoIngreso":"OTROS_INGRESOS","monto":1,"fecha":"2026-01-15","estado":"REGISTRADO"}
                """;
        mockMvc.perform(put("/api/v1/ingresos/" + ingresoB.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isNotFound());
    }

    @Test
    void usuarioDeEmpresaANoEliminaIngresoDeEmpresaB() throws Exception {
        mockMvc.perform(delete("/api/v1/ingresos/" + ingresoB.getId()).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    @Test
    void usuarioSinRolAdminNoEntraAAdministracion() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());
    }

    @Test
    void usuarioComunNoEntraASuperAdmin() throws Exception {
        mockMvc.perform(get("/api/admin-global/dashboard").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenVencidoEsRechazado() throws Exception {
        String vencido = Jwts.builder()
                .setSubject(usuarioA.getEmail())
                .setIssuedAt(new Date(System.currentTimeMillis() - 7_200_000))
                .setExpiration(new Date(System.currentTimeMillis() - 3_600_000))
                .signWith(Keys.hmacShaKeyFor(secretoJwt.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
        mockMvc.perform(get("/api/v1/ingresos").header("Authorization", "Bearer " + vencido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoEsRechazado() throws Exception {
        mockMvc.perform(get("/api/v1/ingresos").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRevocadoNoSeReutiliza() throws Exception {
        String refresco = servicioSesionToken.emitirRefresco(usuarioA.getId());
        MvcResult primero = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("agro_refresco", refresco)))
                .andExpect(status().isOk())
                .andReturn();
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("agro_refresco", refresco)))
                .andExpect(status().isUnauthorized());
        String renovado = extraerCookie(primero, "agro_refresco");
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("agro_refresco", renovado)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonimoNoEntraAEndpointProtegido() throws Exception {
        mockMvc.perform(get("/api/v1/ingresos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noDescargaPdfDeOtraEmpresa() throws Exception {
        TrazabilidadReporte reporte = new TrazabilidadReporte();
        reporte.setEmpresa(empresaB);
        reporte.setUsuario(usuarioB);
        reporte.setEntidadTipo(TrazabilidadReporte.TipoEntidadAlcance.LOTE);
        reporte.setEntidadId(loteB.getId());
        reporte.setCertificacionCodigo("TRC-" + sufijo);
        reporte.setResultado(TrazabilidadReporte.ResultadoReporte.VALIDO);
        reporte.setVersionMotor(TrazabilidadReporte.VERSION_MOTOR);
        reporte.setSnapshotJson("{}");
        reporte.setHashSnapshot("a".repeat(64));
        reporte.setHashPdf("b".repeat(64));
        reporte.setContenidoPdf(new byte[]{1, 2, 3});
        reporte.setGeneradoEn(LocalDateTime.now());
        reporte = trazabilidadReporteRepository.save(reporte);

        mockMvc.perform(get("/api/trazabilidad/reportes/" + reporte.getId() + "/pdf")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    @Test
    void noAceptaEmpresaAjenaEnLaCabecera() throws Exception {
        mockMvc.perform(get("/api/v1/ingresos")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("X-Company-Id", empresaB.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void listadosNoIncluyenDatosDeOtraEmpresa() throws Exception {
        mockMvc.perform(get("/api/v1/ingresos/tipo/OTROS_INGRESOS").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(conceptoAjeno))));
        mockMvc.perform(get("/api/v1/egresos/por-lote/" + loteB.getId())
                        .param("fechaInicio", "2026-01-01")
                        .param("fechaFin", "2026-01-31")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/public/egresos").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutRevocaElAccessToken() throws Exception {
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/ingresos").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isUnauthorized());
    }

    private User guardarUsuario(String username, String email) {
        User usuario = new User();
        usuario.setUsername(username);
        usuario.setEmail(email);
        usuario.setPassword("clave-test-12");
        usuario.setFirstName("Test");
        usuario.setLastName("Seg");
        usuario.setActivo(true);
        usuario.setEmailVerified(true);
        return userRepository.save(usuario);
    }

    private Empresa guardarEmpresa(String nombre) {
        Empresa empresa = new Empresa();
        empresa.setNombre(nombre);
        empresa.setCuit("30-" + sufijo.substring(Math.max(0, sufijo.length() - 6)) + "-" + nombre.charAt(8));
        return empresaRepository.save(empresa);
    }

    private void vincular(User usuario, Empresa empresa) {
        UsuarioEmpresa vinculo = new UsuarioEmpresa(usuario, empresa, RolEmpresa.OPERARIO);
        vinculo.setEstado(EstadoUsuarioEmpresa.ACTIVO);
        usuarioEmpresaRepository.save(vinculo);
    }

    private String tokenDe(User usuario) {
        UserDetails detalles = org.springframework.security.core.userdetails.User
                .withUsername(usuario.getEmail())
                .password("clave-test-12")
                .roles("OPERARIO")
                .build();
        return jwtService.generateToken(detalles);
    }

    private String extraerCookie(MvcResult resultado, String nombre) {
        return resultado.getResponse().getHeaders("Set-Cookie").stream()
                .filter(valor -> valor.startsWith(nombre + "="))
                .map(valor -> valor.substring((nombre + "=").length(), valor.indexOf(';')))
                .findFirst()
                .orElseThrow();
    }
}
