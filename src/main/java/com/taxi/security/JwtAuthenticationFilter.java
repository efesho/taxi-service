package com.taxi.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        String token = extractToken(request);

        log.info(">>> REQUEST: {} {}", request.getMethod(), uri);
        log.info(">>> TOKEN present: {}", token != null);

        if (StringUtils.hasText(token)) {
            boolean valid = tokenProvider.validateToken(token);
            log.info(">>> TOKEN valid: {}", valid);

            if (valid) {
                try {
                    String email = tokenProvider.getEmailFromToken(token);
                    log.info(">>> EMAIL from token: {}", email);

                    UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                    log.info(">>> AUTHORITIES: {}", userDetails.getAuthorities());
                    log.info(">>> ENABLED: {}", userDetails.isEnabled());

                    UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);

                    log.info(">>> AUTH SET in context: {}",
                        SecurityContextHolder.getContext().getAuthentication());
                } catch (Exception ex) {
                    log.error(">>> EXCEPTION in filter: {}", ex.getMessage(), ex);
                }
            }
        } else {
            log.info(">>> NO TOKEN — context auth: {}",
                SecurityContextHolder.getContext().getAuthentication());
        }

        filterChain.doFilter(request, response);
        log.info(">>> RESPONSE status: {}", response.getStatus());
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
