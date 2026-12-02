# Auditoría arquitectónica — AgroCloud (Fase 0)

Fecha: 2026-11-17  
Rama: `architecture-improvements`  
Alcance: solo lectura del backend. Este documento no autoriza cambios de código.

El árbol de trabajo estaba limpio al auditar. El trabajo de WhatsApp permanece en el stash `wip whatsapp-registro-por-voz` y no forma parte de esta línea base. No se ejecutó la suite de pruebas.

## 1. Arquitectura actual

Monolito Maven `agrogestion-backend`:

- Aproximadamente 1074 clases Java bajo `com.agrocloud`.
- Spring Boot 3.5.6, Java 17.
- Spring Data JPA, Hibernate, MySQL, Flyway, Spring Security, JWT (jjwt 0.11.5).
- Artefacto `com.agrocloud:agrocloud-backend:1.1.0`.
- Sin Lombok, MapStruct ni Resilience4j.
- Punto de entrada: `agrogestion-backend/src/main/java/com/agrocloud/AgroCloudApplication.java`.

Módulos presentes en código: `core`, `cultivos`, `porcinos`, `feedlot`, `avicola` (crianza, huevos, ponedoras), `lecheria`, más `trazabilidad` y `chatia`.

### Conteo por paquete de primer nivel

| Paquete | Clases Java |
| --- | ---: |
| porcinos | 222 |
| feedlot | 142 |
| avicola | 134 |
| core | 111 |
| dto | 101 |
| lecheria | 85 |
| controller | 82 |
| cultivos | 79 |
| chatia | 31 |
| trazabilidad | 28 |
| config | 27 |
| model | 22 |
| exception | 7 |
| annotation | 1 |

### Tres estilos conviven

No es un monolito modular uniforme.

- Hexagonal parcial: `core`, `cultivos` y `trazabilidad` (`application` / `domain` / `infrastructure`). El inventario vive en `core.inventory`.
- Capas Spring clásicas: `feedlot`, `lecheria` y avícola ponedoras (`controller` / `service` / `repository` / `model`).
- Transición dual en porcinos: stack legacy `porcinos.application` + `porcinos.domain` + `porcinos.infrastructure`, y stack nuevo `porcinos.service` + `porcinos.model` + `porcinos.repository`. Dentro de avícola, crianza y huevos usan `application`; ponedoras usa `service`.

La API HTTP está mayormente en el paquete plano `com.agrocloud.controller` (82 controladores). Controladores dentro del módulo: `FeedlotController`, `LecheriaController`, `AvicolaPonedorasController`, `ChatIaController`, `TrazabilidadComercialController`, `TrazabilidadConsultaController`.

Hay stubs o controladores vacíos: `FormulaController`, `ConsumoController`, `AplicacionAgroquimicaController`. `AgroquimicoController` está marcado como obsoleto.

### Diagrama de dependencias

```mermaid
flowchart LR
  porcinos --> core
  feedlot --> core
  avicola --> core
  lecheria --> core
  cultivos --> core
  core --> cultivos
  core --> porcinos
  porcinos --> cultivos
  feedlot --> cultivos
  avicola --> cultivos
  lecheria --> cultivos
```

Los módulos ganaderos (porcinos, feedlot, lechería, avícola) no se importan entre sí. Dentro de avícola, ponedoras importa el repositorio de establecimientos de crianza. `avicola.comun.ComposicionRazasLote` es el único tipo compartido explícito entre submódulos avícolas.

El grafo de dominio es una estrella hacia `core`. `cultivos` es el segundo hub: georreferencia (`UtilCentroideCoordenadasCampo`), insumos y entidades de lote/campo.

El único desacople explícito ya existente:

- Puerto `core.application.port.LoteParaPorcinosQuery` y `CrearLotePorcinoPort`.
- Adapters `cultivos.application.LoteParaPorcinosQueryAdapter` y `CrearLotePorcinoAdapter`.
- Consumo desde porcinos (`DesteteService`, `RecriaService`, `EventoSanitarioService`, catálogos).

`package-info` de `core.application.port` documenta el patrón: puerto en core, adapter en cultivos, consumo en porcinos. No hay otros `*Adapter` en el árbol.

### Patrones ya presentes

| Patrón | Estado | Dónde |
| --- | --- | --- |
| Strategy | Presente | `feedlot.service.manga.EstrategiaConfirmacionManga` y confirmaciones de enrolamiento, sanidad, pesada, recuento y baja. Orquesta `ServicioFeedlotSesionManga`. |
| Puertos y adapters | Presente | `core.application.port` y adapters de cultivos citados arriba. |
| Proveedores intercambiables | Presente | `chatia.herramientas.ProveedorHerramientasChatIa` y `ServicioOrquestadorChatIa`. |
| Interceptores MVC | Presente | `CampanaEscrituraInterceptor`, `ModuleAccessInterceptor`, `LoggingSecurityInterceptor`, `TransactionMonitoringInterceptor`, registrados en `WebMvcConfig`. |
| Eventos de aplicación | Ausente | Sin `ApplicationEventPublisher` ni `@EventListener`. |
| AOP `@Aspect` | Ausente | |
| Circuit breaker / Resilience4j | Ausente | |

### Seguridad y multiempresa

- Filtro: `com.agrocloud.config.JwtAuthenticationFilter`, antes de `UsernamePasswordAuthenticationFilter`.
- Token: cabecera `Authorization: Bearer` o cookie de `ConfiguracionCookieJwt`.
- Validación: `JwtService` (`jwtServiceCore`) más `AuthService.sesionSigueVigente`. El subject es el email. Hay un claim `alcance` para tickets EULA, rechazado como sesión. El JWT no lleva `empresaId`.
- Token inválido en el filtro: se registra un aviso y la cadena sigue sin autenticar. Una excepción al parsear responde 401.
- Empresa actual: `ServicioSeguridadContexto`. Orden: cabecera `X-Company-Id` si el usuario puede acceder (o es superadmin); si no hay cabecera, la empresa principal (`EmpresaContextService.obtenerEmpresaPrincipalDelUsuario`).
- No hay `ThreadLocal` de empresa. La campaña sí usa `CampanaRequestContext` (`ThreadLocal`), cabecera `X-Campaign-Id`, limpiado en el `finally` del filtro.
- `AuthService.loadUserByUsername` arma los roles con el primer `UsuarioEmpresa` activo. En un usuario multiempresa, las autoridades HTTP pueden no coincidir con la empresa del header.
- No se encontraron beans singleton con estado mutable de usuario o empresa entre requests.

`permitAll` en `SecurityConfig`: login, registro, reset de contraseña, logout, verificación de email, `/api/health`, `/api/version`, texto y aceptación de EULA, `/actuator/health` e `/actuator/info`. El resto exige autenticación. `/api/admin-global/**` y `/api/empresas/**` exigen `ROLE_SUPERADMIN`. `EmpresaController` está en `/api/v1/empresas` y cae en `anyRequest().authenticated()`, no en la regla de superadmin. `/api/test/**` está en `denyAll`.

### Flyway

- Ubicación: `agrogestion-backend/src/main/resources/db/migration`.
- 130 scripts. Baseline `V1_0__Baseline_Core_Schema.sql`. Última de la serie `V1_196__Avicola_lote_composicion_razas.sql`.
- No hay dos archivos con el mismo número `V1_`.
- Convención paralela: `V20241216_001`, `V20241227_*`, `V20241230_*`, `V20251030_*`.
- `spring.flyway.out-of-order=true`. En perfiles de producción y Railway, Flyway puede ir desactivado (`SPRING_FLYWAY_ENABLED` por defecto `false` en prod).
- Hay `DROP` históricos (`V1_12` elimina `cosechas`, limpiezas y drops posteriores). No se modifican migraciones ya ejecutadas.

### Pruebas existentes

66 clases `*Test.java`. Predomina `@SpringBootTest` + MockMvc contra MySQL (perfil `test`, `ddl-auto=none`, Flyway desactivado en tests). Hay unitarios Mockito sobre todo en feedlot, avícola y lechería, y unos pocos JUnit puros de cálculo. No hay `@DataJpaTest`, `@WebMvcTest` ni Testcontainers. Cero `@Disabled`.

La mayoría de las integraciones CRUD usa `addFilters = false`: el filtro de seguridad no se ejerce. CI en `.github/workflows/maven-tests.yml` migra un MySQL de integración antes de `mvn test`.

Cobertura visible: CRUD de cultivos, feedlot (la más densa), avícola y lechería en menor medida, cálculos de estado de lote y costo de insumo. Huecos: `AuthService`, `JwtService`, `AuthController`, tenant (`EmpresaService`, `ServicioSeguridadContexto`, `MultiTenantController`), `InventoryServiceImpl`, `BalanceService`, parto, gestación, destete y `DashboardService`.

`OPTIMIZACIONES_TESTS.md` describe clases de test que ya no están en el árbol. Es documentación desalineada, no una suite fallida.

## 2. Hallazgos comprobados

Estos puntos se observaron en el código. No son propuestas.

1. Ciclo core ↔ cultivos. `DashboardService`, `AdminDashboardService`, `BalanceService` y `ServicioLibroEmpresa` usan repositorios de cultivos (`FieldRepository`, `PlotRepository`, `LaborRepository`, `CultivoRepository`, `MaquinariaRepository`, `HistorialCosechaRepository`). Entidades de core referencian tipos de cultivos: `Ingreso` y `Egreso` → `Plot`; `InventarioGrano` → `Cultivo`, `HistorialCosecha`, `Plot`; `Insumo` → `DosisAgroquimico`. Cultivos, a su vez, depende de usuarios, empresa e inventario de core.
2. Ciclo core ↔ porcinos. `InsumoCompuestoService` usa `RecetaAlimentacionPorEtapaRepository`. `PreparacionRecetaService` usa `InventarioPorcinoService`. `CompanyModuleService` llama `InicializacionPorcinoService`. Porcinos depende de forma extensiva de core.
3. Porcinos legacy lee `CultivoRepository` directo: `ConsumoDiarioAutomaticoService`, `DerramePerdidaService`, `CalendarioAlimentacionService`, `DashboardPorcinosService`.
4. Controladores que abren repositorios: `EgresoController` (`PlotRepository`, `EgresoRepository`), `IngresoController` y `PublicPlotController` (`PlotRepository`), `PlotController` (`CultivoRepository`).
5. Servicios y controladores con demasiadas responsabilidades, por líneas aproximadas: `LaborService` (2601), `ReportesPorcinoService` (1177), `AdminUsuarioService` (1133), `ConsumoDiarioAutomaticoService` (933), `AdminUsuarioController` (867), `ConfiguracionEstadosService` (852), `DashboardPorcinosService` (808), `FeedlotController` (745), `ReportesPorcinoController` (744), `InsumoService` (676).
6. Seis `Servicio*Operaciones` repiten el mismo esqueleto (lote activo, pesada, consumo, muerte, venta o equivalente, sanidad, `InventoryService`, `ServicioLibroEmpresa`): porcinos, feedlot, crianza, huevos, ponedoras y lechería. Es duplicación estructural. Los repos de cada uno son del propio módulo; el inventario compartido entra por `InventoryService`.
7. La misma partición Panel / Catálogos / Reportes / Closeout se replica en porcinos, feedlot y lechería.
8. Aislamiento multiempresa incompleto:
   - `EstadoLoteController.recalcularTodosLosLotes` acepta `empresaId` por query. Si viene informado, llama `recalcularLotesPorEmpresa` sin validar acceso. Si viene vacío, llama `recalcularTodosLosLotesActivos`.
   - `ConfiguracionEstadosController` toma `empresaId` opcional del cliente en numerosos endpoints. `obtenerEstadoPorId` busca solo por id.
   - Varios flujos usan `user.getEmpresa()` e ignoran `X-Company-Id` (por ejemplo `CatalogosPorcinoController.listarLotesPorcinos` y `LaborController.getTareasDisponiblesPorLote`).
   - Los roles del `UserDetails` salen del primer `UsuarioEmpresa` activo, no de la empresa del header.
9. El patrón seguro existe y se usa en otros puntos: `CampanaController` y `ServicioAvicolaPonedorasGalpon` pasan por `obtenerEmpresaIdActual()` y consultan por id y empresa. `InventoryServiceImpl` compara `insumo.getEmpresa().getId()` con el `empresaId` recibido. El riesgo está en los llamadores que arman ese id desde el cliente.
10. Integración HTTP real sin resiliencia: `WeatherService` y `ControladorClimaSimple` construyen un `RestTemplate` propio, sin timeout configurado en ese constructor. No hay otros clientes HTTP de negocio en el barrido realizado.
11. `DashboardService` no declara `@Transactional`. Varios controladores de porcinos declaran `@Transactional` en la capa HTTP (`ReportesPorcinoController`, `RecriaController`, `CatalogosPorcinoController`, `PublicInsumoController`).

## 3. Recomendaciones

Estas no están implementadas. No son defectos por sí solas.

- Introducir puertos de lectura, del mismo estilo que `LoteParaPorcinosQuery`, para que core deje de abrir repositorios de cultivos y para que porcinos legacy deje de abrir `CultivoRepository`. Un cruce por iteración.
- No reorganizar los 82 controladores ni unificar los tres estilos de paquetes en un solo movimiento.
- Tratar la corrección del `empresaId` enviado por el cliente como un defecto de seguridad con autorización explícita. Cerrar ese hueco cambia el comportamiento actual: hoy un cliente autenticado puede indicar otra empresa o disparar un recálculo global.
- Caracterizar `LaborService`, reportes porcinos, inventario y libro antes de extraerlos.
- Unificar clima detrás de un puerto solo porque `WeatherService` ya existe. No crear adapters de IA, visión, sensores, balanzas ni RFID sin un proveedor concreto.
- Elegir un único efecto secundario antes de publicar eventos Spring, y mantenerlos síncronos dentro de la transacción mientras la consistencia lo exija.
- Medir una consulta de reporte (candidatos: `ReportesPorcinoService`, `DashboardService`, `LaborService`) antes de hablar de CQRS. Una base de datos.

## 4. Patrones que conviene aplicar

Solo donde el código ya muestra el problema:

- Contratos entre módulos al estilo de `core.application.port`, para lecturas de cultivos desde core y desde porcinos legacy.
- Strategy únicamente si aparece otro condicional de variantes. La manga de feedlot ya lo tiene y no se reescribe.
- Adapter y timeouts alrededor de `WeatherService`.
- Eventos internos síncronos de Spring cuando se elija un efecto secundario y se fije el límite transaccional, el manejo de error y la idempotencia si el efecto no puede repetirse.

## 5. Patrones que no conviene aplicar

Con la evidencia de esta rama:

- Microservicios.
- Kafka o RabbitMQ.
- CQRS con dos bases de datos, duplicación de lecturas o transactional outbox.
- Circuit breaker sobre métodos internos.
- Reintentos sobre operaciones que no son idempotentes (stock, asientos, registros productivos).
- Factories, builders o singletons genéricos. Un singleton no debe guardar empresa ni usuario.
- Mover de paquete los 82 controladores.
- Partir `LaborService` de una sola vez.
- Migraciones Flyway para “ordenar” el modelo. No se renombran ni eliminan tablas o columnas existentes.

## 6. Riesgos

- Extraer `LaborService`, reportes porcinos o el libro de empresa puede cambiar cálculos, stock o asientos si no hay tests de caracterización.
- Un evento, aunque sea síncrono, cambia el orden de los efectos y el rollback si el oyente queda fuera de la transacción del publicador.
- Corregir el `empresaId` del cliente cambia comportamiento observable. Requiere autorización y tests de empresa ajena, empresa ausente y recálculo global.
- La Fase 1 puede fallar por MySQL o por el esquema local (`ddl-auto=none`, Flyway apagado en el perfil de test). Esos fallos son de entorno o preexistentes. No se modifica lógica productiva para hacerlos pasar.
- Reordenar paquetes o renombrar beans rompe la inyección aunque el JSON de la API no cambie.
- `X-Company-Id` solo aísla datos cuando el endpoint pasa por `ServicioSeguridadContexto` o un chequeo equivalente. Donde el id sale del query o de `user.getEmpresa()`, el cliente define el tenant.

## 7. Roadmap recomendado

Cada fase se detiene y espera autorización. Ninguna fase de este roadmap está autorizada por la existencia de este archivo.

1. Fase 1 — Línea base. Compilar y ejecutar la suite existente. Registrar comandos, resultado, fallos previos y huecos en `docs/architecture/ARCHITECTURE_BASELINE.md`. Sin cambios de lógica.
2. Seguridad multiempresa, aparte de la Fase 2 y solo con autorización. Cerrar `EstadoLoteController`, `ConfiguracionEstadosController` y el uso de `user.getEmpresa()` frente a `X-Company-Id`. Tests de caracterización antes del cambio.
3. Fase 2 acotada. Un solo cruce por vez: porcinos legacy hacia un puerto de cultivo, o el dashboard de core hacia un puerto de lectura. Sin mover paquetes.
4. Clima. Adapter y timeouts en `WeatherService` y `ControladorClimaSimple` (lo que las fases 5 y 6 pueden justificar hoy).
5. Fases 3 y 4 solo con un caso elegido después de la línea base. No reescribir la manga de feedlot.
6. Fase 7. Una consulta de reporte medida, no un CQRS general.
7. Fase 8. `docs/architecture/ARCHITECTURE_FINAL_REPORT.md` al cierre de lo que se haya implementado.

### Complejidad

| Fase | Complejidad | Nota |
| --- | --- | --- |
| 0 Auditoría | Baja | Este documento. |
| 1 Línea base | Media | Depende de MySQL local. Sin diseño. |
| 2 Límites | Alta si se ataca el ciclo completo; baja si es un puerto por iteración | |
| 3 Strategy | Media | Fácil de sobrediseñar. El uso justificado ya está en feedlot. |
| 4 Eventos | Alta | Consistencia transaccional. |
| 5 Adapter de clima | Baja | Un proveedor real. |
| 6 Resiliencia del clima | Baja a media | Sin reintentos ciegos. |
| 7 Consultas | Alta | `LaborService` y `ReportesPorcinoService`. |
| 8 Informe final | Baja | |
| Corrección multiempresa | Media | Mayor valor frente al riesgo. Altera comportamiento. Fuera de alcance hasta autorización explícita. |

## 8. Archivos que se tocarían más adelante

Ninguno queda modificado por esta fase, salvo este informe.

- Fase 1: solo `docs/architecture/ARCHITECTURE_BASELINE.md`.
- Seguridad, si se autoriza: `EstadoLoteController`, `ConfiguracionEstadosController`, `CatalogosPorcinoController`, `LaborController`, `ServicioSeguridadContexto`, `AuthService`.
- Fase 2: `DashboardService`, `BalanceService`, `ServicioLibroEmpresa`, `ConsumoDiarioAutomaticoService`, `InsumoCompuestoService`, y puertos nuevos junto a `core.application.port`.
- Clima: `WeatherService`, `ControladorClimaSimple`.
- No entran migraciones Flyway ni el frontend, salvo un hallazgo nuevo que se autorice aparte.

## 9. Pruebas necesarias antes de tocar comportamiento

- Caracterización del recálculo de estados de lote y de la configuración de estados: empresa propia, empresa ajena y ausencia de `empresaId`.
- Tests de `ServicioSeguridadContexto` con y sin `X-Company-Id`.
- Regresión de inventario y libro antes de extraer cualquier `Servicio*Operaciones`.
- Comparación de resultados de `LaborService` y de los reportes porcinos antes de partirlos.
- La suite actual (66 tests, perfil `test`, MySQL) como red mínima de la Fase 1. No cubre autenticación ni aislamiento de empresa.

## 10. Control de versiones

- Rama de trabajo: `architecture-improvements`.
- No se ejecutó reset, clean ni checkout destructivo durante la auditoría.
- El stash `wip whatsapp-registro-por-voz` no se aplicó.
- Este documento no incluye un commit. El commit queda a autorización explícita.
