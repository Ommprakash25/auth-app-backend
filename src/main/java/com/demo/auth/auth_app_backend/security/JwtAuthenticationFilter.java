package com.demo.auth.auth_app_backend.security;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.demo.auth.auth_app_backend.helpers.UserHelper;
import com.demo.auth.auth_app_backend.repositories.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                if (!jwtService.isAccessToken(token)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                Jws<Claims> parsed = jwtService.parse(token);
                Claims claims = parsed.getPayload();
                UUID userId = UserHelper.parseUUID(claims.getSubject());
                userRepository.findById(userId).ifPresent(user -> {
                    if (user.isEnabled()) {
                        List<SimpleGrantedAuthority> authorities = user.getRoles() == null ? List.of()
                                : user.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.getName()))
                                        .toList();
                        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                user.getEmail(), null, authorities);
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        if (SecurityContextHolder.getContext().getAuthentication() == null) {
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        }
                    }
                });
            } catch (ExpiredJwtException e) {
                e.printStackTrace();
                throw new RuntimeException("Token expired.");
            } catch (MalformedJwtException e) {
                e.printStackTrace();
                throw new RuntimeException("Token malformed.");
            } catch (JwtException e) {
                e.printStackTrace();
                throw new RuntimeException("Something isn't right with token.");
            } catch (Exception e) {
                e.printStackTrace();
                throw new RuntimeException("Something isn't right with token.");
            }
        }
        filterChain.doFilter(request, response);
    }
}
