package com.agrocloud.config;

import com.agrocloud.core.application.AuthService;
import com.agrocloud.core.application.JwtService;
import com.agrocloud.core.security.ServicioSesionToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final AuthService authService;
    private final ServicioSesionToken servicioSesionToken;

    public JwtAuthenticationFilter(
            @Qualifier("jwtServiceCore") JwtService jwtService,
            @Qualifier("authServiceCore") AuthService authService,
            ServicioSesionToken servicioSesionToken) {
        this.jwtService = jwtService;
        this.authService = authService;
        this.servicioSesionToken = servicioSesionToken;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String requestURI = request.getRequestURI();

        if (requestURI.contains("/api/auth/login")
                || requestURI.contains("/api/auth/register")
                || requestURI.contains("/api/auth/request-password-reset")
                || requestURI.contains("/api/auth/reset-password")
                || requestURI.contains("/api/auth/logout")
                || requestURI.contains("/api/auth/refresh")
                || requestURI.contains("/api/auth/verificar-email")
                || requestURI.contains("/api/auth/reenviar-verificacion")
                || requestURI.contains("/api/health")
                || requestURI.contains("/api/version")
                || requestURI.contains("/api/eula/texto")
                || requestURI.contains("/api/eula/aceptar")
                || requestURI.contains("/actuator/health")
                || requestURI.contains("/actuator/info")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = extraerToken(request);
        if (jwt == null || jwt.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String userEmail = jwtService.extractUsername(jwt);

            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = authService.loadUserByUsername(userEmail);
                String jti = jwtService.extraerJti(jwt);
                boolean vigente = jwtService.isTokenValid(jwt, userDetails)
                        && authService.sesionSigueVigente(userEmail, jwtService.fechaEmision(jwt))
                        && (jti == null || !servicioSesionToken.accesoRevocado(jti));

                if (vigente) {
                    UserDetails detalles = authService.detallesParaCabecera(
                            userEmail, request.getHeader("X-Company-Id"), userDetails);

                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            detalles, null, detalles.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                } else {
                    logger.warn("Token JWT invalido para usuario: {}", userEmail);
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("Token JWT invalido o expirado");
                    return;
                }
            }
        } catch (IllegalStateException e) {
            logger.warn("Empresa de la cabecera rechazada: {}", e.getMessage());
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(e.getMessage());
            return;
        } catch (Exception e) {
            logger.error("Error procesando token JWT: {}", e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Token JWT invalido o expirado");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String extraerToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (ConfiguracionCookieJwt.NOMBRE_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
