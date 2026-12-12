# Auditoría de seguridad — AgroCloud

**Fecha:** 2026-11-27
**Alcance:** backend Spring Boot, frontend React, Docker, CI y configuración. Sin reescritura de historial Git.

No hay secretos en claro en este documento.

## 1. Resumen ejecutivo

El aislamiento entre empresas fallaba en endpoints heredados que listaban o modificaban datos de todas las empresas, y la sesión no se podía revocar. Esas vías quedaron cerradas en el backend. La configuración activa ya tomaba las credenciales desde variables de entorno; el perfil `prod` ahora rechaza el arranque si faltan o si la base es H2.

Quedan acciones manuales: rotar la contraseña SMTP histórica, rotar secretos que hayan estado en Git y cargar una API key de NVD para el análisis completo de dependencias Java.

## 2. Vulnerabilidades

| ID | Severidad | Hallazgo | Estado |
|----|-----------|----------|--------|
| SEC-01 | CRITICAL | `/api/public/**` autenticado hacía `findAll` y CRUD sin empresa (campos, lotes, insumos, ingresos, egresos y balance del usuario 1). El frontend no los usa. | Corregido |
| SEC-02 | HIGH | `GET /api/v1/ingresos/tipo/{tipo}`, `GET /api/v1/ingresos/lote/{id}` y `GET /api/v1/egresos/por-lote/{id}` no filtraban por usuario ni empresa. | Corregido |
| SEC-03 | HIGH | El logout solo borraba la cookie. El access token seguía válido hasta 24 h. No había refresh con rotación. | Corregido |
| SEC-04 | HIGH | Perfiles Railway: consola H2, `ddl-auto=create-drop` en el perfil H2 y CORS `*` (en MySQL, junto con credenciales). | Corregido |
| SEC-05 | MEDIUM | CORS duplicado en `spring.web.cors.*` además de `SecurityConfig`. | Corregido |
| SEC-06 | MEDIUM | Health con `show-details=always` fuera de producción. | Corregido |
| SEC-07 | MEDIUM | El login devuelve el JWT en el JSON y el frontend podía reenviarlo desde `localStorage`. | Mitigado en el cliente. El cuerpo del login sigue incluyendo `token` a propósito, para no romper clientes existentes. |
| SEC-08 | MEDIUM | No había pruebas de aislamiento con los filtros de seguridad activos. | Corregido |
| SEC-09 | MEDIUM | La publicación de imágenes Docker no esperaba las pruebas Maven. | Corregido |
| SEC-10 | HIGH | Axios 1.13.2 y React Router 7.8.x con avisos altos en `npm audit`. | Corregido (axios 1.21.1, react-router-dom 7.18.7) |
| SEC-11 | INFORMATIONAL | El commit `1080629` introdujo la integración SMTP con Zoho. Hay que tratar esa contraseña como comprometida. | Pendiente de operación. No se reescribió el historial. |
| SEC-12 | LOW | El límite de tasa de login, registro, recupero y refresh vive en memoria. Con varias instancias no es global. | Pendiente. No se agregó Redis. |
| SEC-13 | INFORMATIONAL | OWASP Dependency-Check no pudo actualizar la NVD (HTTP 403 sin API key). | Pendiente de operación. |
| SEC-14 | LOW | Dependencias de desarrollo (Vite, PostCSS y otras) y transitivas de producción moderadas (DOMPurify, fflate, yaml). | Corregido con `npm audit fix` (0 avisos) |

## 3. Archivos afectados

- `agrogestion-backend/src/main/java/com/agrocloud/config/SecurityConfig.java`
- `agrogestion-backend/src/main/java/com/agrocloud/config/JwtAuthenticationFilter.java`
- `agrogestion-backend/src/main/java/com/agrocloud/config/ValidadorArranqueProduccion.java`
- `agrogestion-backend/src/main/java/com/agrocloud/config/MailConfig.java`
- `agrogestion-backend/src/main/java/com/agrocloud/controller/AuthController.java`
- `agrogestion-backend/src/main/java/com/agrocloud/controller/IngresoController.java`
- `agrogestion-backend/src/main/java/com/agrocloud/controller/EgresoController.java`
- `agrogestion-backend/src/main/java/com/agrocloud/trazabilidad/api/TrazabilidadComercialController.java`
- `agrogestion-backend/src/main/java/com/agrocloud/core/application/JwtService.java`
- `agrogestion-backend/src/main/java/com/agrocloud/core/application/AuthService.java`
- `agrogestion-backend/src/main/java/com/agrocloud/core/security/ServicioSesionToken.java`
- `agrogestion-backend/src/main/resources/db/migration/V1_197__Token_refresco_y_acceso_revocado.sql`
- Perfiles `application.properties`, `application-railway*.properties`, `application-agrocloud.properties`, `application-simple.properties`, `application-test.properties`
- `agrogestion-frontend/src/services/api.ts`
- `agrogestion-frontend/package.json` y `package-lock.json`
- `.github/workflows/maven-tests.yml`, `publicar-imagenes-docker.yml`, `security.yml`
- `.env.example`

Los controladores `Public*` siguen en el código y responden 403.

## 4. Correcciones implementadas

- `/api/public/**` queda en `denyAll`.
- Los listados de ingresos por tipo y por lote, y el de egresos por lote, exigen el usuario autenticado y la empresa del contexto. Un lote de otra empresa responde 404.
- El PDF de trazabilidad de otra empresa responde 404.
- El access token lleva `jti`. Logout lo revoca. El cambio y el recupero de contraseña invalidan la sesión y los refresh de ese usuario.
- Refresh opaco en la cookie `HttpOnly` `agro_refresco` (ruta `/api/auth`). `POST /api/auth/refresh` rota el valor. Reutilizar uno ya rotado revoca la familia y responde 401. El JSON de login no cambió y la cookie de acceso sigue igual. El frontend no tiene que llamar a refresh.
- El frontend deja de guardar y de reenviar un JWT tomado de `localStorage`. La sesión del navegador sigue en la cookie `HttpOnly`.
- Perfil `prod`: falla al arrancar, sin imprimir valores, si faltan `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` o `JWT_SECRET` (mínimo 32 bytes), o si la URL es H2.
- CORS solo en `SecurityConfig`. Sin `*` en los perfiles de despliegue. Health sin detalles en la base; en prod sigue `when-authorized`. `metrics` sigue exigiendo superadmin.
- Se quitó `smtp.zoho.com` fijo. El host SMTP es `MAIL_HOST`.
- `show-sql` queda apagado salvo el perfil `dev`.
- Flyway en `prod` sigue desactivado por defecto. Los despliegues cloud migran a mano. Compose puede forzar `SPRING_FLYWAY_ENABLED=true`.
- La imagen Docker sigue siendo multi-stage, sin secretos y sin la suite de integración adentro. Esa suite necesita MySQL y corre en CI antes de publicar.
- Nombres de base conservados: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`.

## 5. Riesgos pendientes

- El campo `token` del login sigue en el JSON. Un script en el origen puede leerlo en esa respuesta. La cookie `HttpOnly` no lo evita.
- El límite de tasa no se comparte entre instancias.
- Dependency-Check no corrió el análisis de CVE porque la NVD respondió 403.
- Avisos moderados de DOMPurify, fflate y yaml, y avisos altos de herramientas de build (Vite, PostCSS), sin actualización masiva.
- Historial Git: el commit `1080629` tocó la configuración SMTP. La limpieza de commits requiere una operación aparte y aprobación explícita.

## 6. Variables de entorno

Canónicas, ya usadas por Docker y CI:

| Variable | Uso |
|----------|-----|
| `DATABASE_URL` | JDBC. En prod no puede ser H2. |
| `DATABASE_USERNAME` | Usuario de la base. |
| `DATABASE_PASSWORD` | Contraseña de la base. |
| `JWT_SECRET` | HS256, mínimo 32 bytes. Obligatorio en prod. |
| `JWT_EXPIRATION` | Vigencia del access token en ms. Default 86400000. |
| `JWT_REFRESH_EXPIRATION` | Vigencia del refresh en ms. Default 604800000. |
| `MAIL_HOST` | SMTP. Vacío: la app arranca sin correo. |
| `MAIL_PORT` | Default 587. |
| `MAIL_USERNAME` | Usuario SMTP. |
| `MAIL_PASSWORD` | Contraseña SMTP nueva, solo en el entorno. |
| `MAIL_FROM` | Remitente. |
| `CORS_ALLOWED_ORIGINS` | Orígenes separados por coma. En prod, si falta, se usan los tres dominios ya definidos en `SecurityConfig`. |
| `CHAT_IA_ENCRYPTION_KEY` | Cifrado de claves Gemini. Obligatorio si se usa el chat. |
| `SPRING_PROFILES_ACTIVE` | `prod` en producción. |
| `SPRING_FLYWAY_ENABLED` | `true` solo cuando corresponda migrar al arrancar. |

Los nombres `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` no reemplazan a `DATABASE_*`. Cambiarlos rompería los entornos actuales.

`.env` y `.env.local` están en `.gitignore`. El ejemplo con valores vacíos o ficticios es `.env.example`.

## 7. Procedimiento de producción

1. Definir `SPRING_PROFILES_ACTIVE=prod`.
2. Cargar `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` y `JWT_SECRET` en el entorno. No en la imagen.
3. Cargar `CORS_ALLOWED_ORIGINS` con los orígenes HTTPS reales, separados por coma.
4. Rotar `MAIL_PASSWORD` en el proveedor y cargarla solo como variable. No reutilizar la contraseña histórica de Zoho.
5. Aplicar la migración `V1_197__Token_refresco_y_acceso_revocado.sql` antes de desplegar este backend. En un VPS nuevo, `SPRING_FLYWAY_ENABLED=true`. En un restore que migra a mano, aplicar ese script y dejar Flyway desactivado si ese es el procedimiento actual.
6. Confirmar que la URL no es H2 y que `ddl-auto` no altera el esquema (`validate` en prod, `none` en la base).
7. No activar el perfil `dev`, `railway` ni `railway-h2` en producción.

## 8. Pruebas y resultados

`AislamientoEmpresaSeguridadTest` contra MySQL de test, con filtros de seguridad activos: 13 pruebas, todas verdes.

Cubren lectura, modificación y baja cruzada de ingresos; 403 en `/api/admin/dashboard` y `/api/admin-global/dashboard`; token vencido e inválido; refresh reutilizado; anónimo; PDF de otra empresa; `X-Company-Id` ajeno; listado por tipo sin filas ajenas y lote ajeno en 404; revocación del access token en logout; y 403 en `/api/public/egresos`.

Compilación del backend (`compile` y `test-compile`) correcta. `npm run build` del frontend correcto después de actualizar axios y React Router.

OWASP Dependency-Check se ejecutó y se detuvo al actualizar la NVD (HTTP 403, falta API key). No hay informe de CVE Java en esta corrida.

`npm audit` después de `npm audit fix`: 0 vulnerabilidades. El frontend compiló con Vite 7.3.8.

La imagen Docker del backend se construyó con el Dockerfile multi-stage. El build terminó correctamente.

## 9. Acciones manuales pendientes

1. Revocar y regenerar la contraseña SMTP en el proveedor. Cargarla solo como `MAIL_PASSWORD`.
2. Rotar `JWT_SECRET` si alguna vez estuvo en Git. Los access tokens vigentes dejarán de validar.
3. Rotar claves de Gemini, OpenWeather y Google Maps si estuvieron en el repositorio o en un bundle.
4. Definir el secreto `NVD_API_KEY` en GitHub y volver a correr el workflow `security.yml`.
5. No reescribir el historial ni hacer force push sin una aprobación explícita y un plan de rotación ya ejecutado.
6. Aplicar `V1_197` en cada base que vaya a recibir este backend.
7. Aplicar `V1_199__Vencimiento_verificacion_y_establecimiento.sql` antes de desplegar el alta gratuita. Sin esa columna el registro no persiste el vencimiento del enlace.

## 10. Alta gratuita — 12 de diciembre de 2026

Alcance: registro público desde el ingreso, correo de confirmación y establecimiento propio al confirmar. Se revisó de nuevo el trabajo de sesión ya cerrado en las secciones anteriores (cookies `HttpOnly`, revocación, aislamiento por empresa y SMTP por variables). No se reescribió el historial Git.

| ID | Severidad | Hallazgo | Estado |
|----|-----------|----------|--------|
| SEC-15 | HIGH | La clave de `agrocloud.info@gmail.com` se pegó en un chat. No está en el repositorio ni en `.env.example`. Hay que rotarla y usar una contraseña de aplicación de Gmail. | Pendiente de operación |
| SEC-16 | LOW | El alta sigue limitada en memoria (3 por hora por IP). Con varias instancias el tope no es global. | Igual que SEC-12 |
| SEC-17 | LOW | El remitente es una cuenta Gmail. Los avisos pueden caer en spam. Un buzón de `agrocloud.com.ar` mejora SPF y DKIM. | Aceptado por ahora |
| SEC-18 | MEDIUM | Cada cuenta confirmada queda administradora de su propia empresa, con los módulos de plataforma habilitados. No se une a una empresa ajena. | Comportamiento previsto |

Controles del alta:

- La respuesta de registro no dice si el correo ya existía.
- El enlace de verificación vence a las 24 horas. Un segundo uso no crea otro establecimiento.
- Si el correo de contacto ya está usado, la empresa nueva se crea igual, sin ese correo.
- `MAIL_PASSWORD` no se versiona. El ejemplo deja la clave vacía.
- El primer ingreso sigue exigiendo el EULA.

Verificación: `RegistroPublicoTest` (5 pruebas) en verde. En el navegador, el ingreso muestra «Crear cuenta», `/registro` muestra el formulario y `/verify-email` sin token informa que el enlace no es válido. No se envió un correo real: la clave SMTP no está cargada en el entorno y no se usó la clave expuesta en el chat.
