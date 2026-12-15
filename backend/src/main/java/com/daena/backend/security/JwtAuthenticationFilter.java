package com.daena.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenProvider tokenProvider;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String method = request.getMethod();
        String uri = request.getRequestURI();
        log.info("[JWT FILTER] >>> {} {}", method, uri);

        try {
            String jwt = getJwtFromRequest(request);

            if (StringUtils.hasText(jwt)) {
                log.info("[JWT FILTER] Token found, validating...");
                boolean valid = tokenProvider.validateToken(jwt);
                log.info("[JWT FILTER] Token valid={}", valid);

                if (valid) {
                    String email = tokenProvider.getEmailFromToken(jwt);
                    log.info("[JWT FILTER] Authenticated as: {}", email);

                    List<SimpleGrantedAuthority> authorities = tokenProvider.getRolesFromToken(jwt)
                            .stream()
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                            .toList();

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(email, null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } else {
                    log.warn("[JWT FILTER] Token is INVALID for {} {}", method, uri);
                }
            } else {
                log.info("[JWT FILTER] No token — anonymous request for {} {}", method, uri);
            }
        } catch (Exception ex) {
            log.error("[JWT FILTER] Exception during auth for {} {}: {}", method, uri, ex.getMessage(), ex);
        }

        log.info("[JWT FILTER] Passing to next filter: {} {}", method, uri);
        filterChain.doFilter(request, response);
        log.info("[JWT FILTER] Response status={} for {} {}", response.getStatus(), method, uri);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
