package com.hcl.j11.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Reads {@code Authorization: Bearer <jwt>}, validates it and populates the SecurityContext.
 * Invalid / missing tokens leave the request anonymous; protected endpoints then return 401
 * via {@link RestAuthenticationEntryPoint}.
 * <p>
 * Deliberately NOT a Spring bean, so Boot does not also register it as a servlet filter.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String JWT_ERROR_ATTRIBUTE = "j11.jwtError";
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, AppUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER)
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            String token = header.substring(BEARER.length()).trim();
            jwtService.parse(token).ifPresentOrElse(
                    claims -> authenticate(claims, request),
                    () -> request.setAttribute(JWT_ERROR_ATTRIBUTE, "Invalid or expired token"));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Claims claims, HttpServletRequest request) {
        try {
            // Reload the user so deactivated accounts and role changes take effect immediately.
            AppUserPrincipal principal = userDetailsService.loadUserByUsername(claims.getSubject());
            if (!principal.isEnabled()) {
                request.setAttribute(JWT_ERROR_ATTRIBUTE, "This account has been deactivated");
                return;
            }
            var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (UsernameNotFoundException ex) {
            request.setAttribute(JWT_ERROR_ATTRIBUTE, "Account no longer exists");
        }
    }
}
