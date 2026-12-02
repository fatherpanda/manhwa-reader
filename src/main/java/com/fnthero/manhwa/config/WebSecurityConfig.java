package com.fnthero.manhwa.config;

import com.fnthero.manhwa.jwt.JwtAuthenticationEntryPoint;
import com.fnthero.manhwa.jwt.JwtExceptionFilter;
import com.fnthero.manhwa.jwt.JwtRequestFilter;
import com.fnthero.manhwa.service.LoginService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.CorsUtils;

import java.util.Collections;

@Configuration
@RequiredArgsConstructor
@EnableWebSecurity
public class WebSecurityConfig {
    private final JwtRequestFilter jwtRequestFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtExceptionFilter jwtExceptionFilter;
    private final LoginService loginService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(AbstractHttpConfigurer::disable)
                // .csrf(csrf->csrf
                // .ignoringRequestMatchers("/h2-console/**")
                // )
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin()))
                .cors(corsCustomizer -> corsCustomizer.configurationSource(new CorsConfigurationSource() {
                    @Override
                    public CorsConfiguration getCorsConfiguration(HttpServletRequest request) {
                        CorsConfiguration config = new CorsConfiguration();
                        config.setAllowedOrigins(Collections.singletonList("http://localhost:9000"));
                        config.setAllowedMethods(Collections.singletonList("*"));
                        config.setAllowCredentials(true);
                        config.setAllowedHeaders(Collections.singletonList("*"));
                        config.setMaxAge(3600L);
                        return config;

                    }
                }))
                // JWT를 사용하기 때문에 세션을 사용하지 않음
                .sessionManagement(
                        sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorizeRequest -> authorizeRequest
                        // .requestMatchers(
                        // AntPathRequestMatcher.antMatcher("/api/**")
                        // ).authenticated()
                        .requestMatchers(
                                AntPathRequestMatcher.antMatcher("/"),
                                AntPathRequestMatcher.antMatcher("/index.html"),
                                AntPathRequestMatcher.antMatcher("/assets/**"),
                                AntPathRequestMatcher.antMatcher("/js/**"),
                                AntPathRequestMatcher.antMatcher("/css/**"),
                                AntPathRequestMatcher.antMatcher("/icons/**"),
                                AntPathRequestMatcher.antMatcher("/images/**"),
                                AntPathRequestMatcher.antMatcher("/favicon.ico"),
                                AntPathRequestMatcher.antMatcher("/favicon.png"),
                                AntPathRequestMatcher.antMatcher("/login"),
                                AntPathRequestMatcher.antMatcher("/join"),
                                AntPathRequestMatcher.antMatcher("/view/**"),
                                AntPathRequestMatcher.antMatcher("/detail/**"),
                                AntPathRequestMatcher.antMatcher("/group/**"),
                                AntPathRequestMatcher.antMatcher("/api/member/join"),
                                AntPathRequestMatcher.antMatcher("/api/member/login"),
                                AntPathRequestMatcher.antMatcher("/api/isFirst"),
                                AntPathRequestMatcher.antMatcher("/error")

                        )
                        .permitAll()
                        .requestMatchers(CorsUtils::isPreFlightRequest).permitAll()
                        .anyRequest().authenticated()

                // .requestMatchers(
                // AntPathRequestMatcher.antMatcher("/api/list")
                // ).hasRole("USER")
                // .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtExceptionFilter, JwtRequestFilter.class)
                .exceptionHandling(
                        exceptionConfig -> exceptionConfig.authenticationEntryPoint(jwtAuthenticationEntryPoint))

                // .authorizeHttpRequests(authz -> authz.anyRequest().permitAll()) // 인증되지 않아도
                // 모든 요청 허용
                // 해당 API에 대해서는 모든 요청을 허가

                // USER 권한이 있어야 요청할 수 있음
                // 이 밖에 모든 요청에 대해서 인증을 필요로 한다는 설정
                // .headers(
                // headersConfigurer->headersConfigurer.frameOptions(
                // HeadersConfigurer.FrameOptionsConfig::sameOrigin
                // )
                // )
                // JWT 인증을 위하여 직접 구현한 필터를 UsernamePasswordAuthenticationFilter 전에 실행
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt Encoder 사용
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider();
        authenticationProvider.setUserDetailsService(loginService);
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        return authenticationProvider;

    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
            throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

}
