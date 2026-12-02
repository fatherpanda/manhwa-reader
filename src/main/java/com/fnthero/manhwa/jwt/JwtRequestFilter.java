package com.fnthero.manhwa.jwt;

import jakarta.servlet.http.Cookie;

import com.fnthero.manhwa.models.Member;
import com.fnthero.manhwa.service.LoginService;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtRequestFilter extends OncePerRequestFilter {
    private final LoginService loginService;
    private final JwtTokenUtil jwtTokenUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Enumeration<String> head=request.getHeaderNames();
        // while (head.hasMoreElements()) {
        // String name=head.nextElement();
        // String value=request.getHeader(name);
        // System.out.println(name+":"+value);
        // }
        final String requestTokenHeader = request.getHeader("Authorization");
        String username = null;
        String jwtToken = null;

        if (requestTokenHeader != null && requestTokenHeader.startsWith("Bearer ")) {
            jwtToken = requestTokenHeader.substring(7);
        } else {
            // 브라우저에서 <img> 태그 등 헤더를 붙이기 어려운 요청을 위해 쿠키에서 토큰 확인
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("accessToken".equals(cookie.getName())) {
                        jwtToken = cookie.getValue();
                        // 쿠키에 "Bearer%20" 또는 "Bearer "가 포함되어 있을 경우 제거
                        if (jwtToken.startsWith("Bearer%20")) {
                            jwtToken = jwtToken.substring(9);
                        } else if (jwtToken.startsWith("Bearer ")) {
                            jwtToken = jwtToken.substring(7);
                        }
                        break;
                    }
                }
            }
        }

        if (jwtToken != null) {
            try {
                username = jwtTokenUtil.getUsernameFromToken(jwtToken);
            } catch (IllegalArgumentException e) {
                System.out.println("Unable to get JWT Token");
                username = null;
            } catch (ExpiredJwtException e) {
                System.out.println("JWT Token has expired");
                username = null;
            } catch (Exception e) {
                System.out.println("Invalid JWT Token (signature mismatch, malformed, etc.): " + e.getMessage());
                username = null;
            }
        }

        // Once we get the token validate it.
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Member member = loginService.loadUserByUsername(username);

                if (member != null && jwtTokenUtil.validateToken(jwtToken, member)) {
                    UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(
                            member, null, member.getAuthorities());
                    usernamePasswordAuthenticationToken
                            .setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
                }
            } catch (org.springframework.security.core.userdetails.UsernameNotFoundException e) {
                System.out.println("User not found for JWT token: " + username);
            }
        }
        chain.doFilter(request, response);
    }

}
