package com.recaring.config.auth;

import com.recaring.security.filter.AdminApiKeyFilter;
import com.recaring.security.filter.AuthExceptionTranslationFilter;
import com.recaring.security.filter.DeviceTokenAuthFilter;
import com.recaring.security.filter.JwtAuthenticationFilter;
import com.recaring.security.handler.JwtAccessDeniedHandler;
import com.recaring.security.handler.JwtAuthenticationEntryPoint;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.stream.Stream;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.withDefaults;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    @Value("${client.url}")
    private String clientUrl;

    @Value("${client.site-url:}")
    private String siteUrl;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;
    private final AuthExceptionTranslationFilter authExceptionTranslationFilter;
    private final DeviceTokenAuthFilter deviceTokenAuthFilter;
    private final AdminApiKeyFilter adminApiKeyFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        PathPatternRequestMatcher.Builder mvc = withDefaults();
        return http
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .oauth2Login(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                mvc.matcher("/api/v1/auth/sign-up"),
                                mvc.matcher("/api/v1/auth/sign-in/local"),
                                mvc.matcher("/api/v1/auth/sign-in/kakao"),
                                mvc.matcher("/api/v1/auth/sign-in/naver"),
                                mvc.matcher("/api/v1/auth/refresh"),
                                mvc.matcher("/api/v1/auth/sign-out"),
                                mvc.matcher("/api/v1/auth/phone/send-code"),
                                mvc.matcher("/api/v1/auth/phone/verify"),
                                mvc.matcher("/api/v1/auth/password"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/site/inquiries"),
                                mvc.matcher(HttpMethod.GET,  "/api/v1/site/inquiries"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/site/inquiries/{inquiryKey}/view"),
                                mvc.matcher("/swagger-ui/**"),
                                mvc.matcher("/swagger-ui.html"),
                                mvc.matcher("/v3/api-docs/**"),
                                mvc.matcher("/v3/api-docs")
                        ).permitAll()
                        .requestMatchers(
                                mvc.matcher("/actuator/**"),
                                mvc.matcher("/error")
                        ).permitAll()

                        .requestMatchers(mvc.matcher("/api/v1/admin/**")).hasRole("ADMIN")

                        .requestMatchers(
                                mvc.matcher(HttpMethod.POST, "/api/v1/location/gps"),
                                mvc.matcher(HttpMethod.GET,  "/api/v1/location/settings/collection-interval/me"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/device/token")
                        ).hasRole("WARD")

                        .requestMatchers(
                                mvc.matcher(HttpMethod.POST, "/api/v1/care/requests/ward"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/care/requests/guardian"),
                                mvc.matcher(HttpMethod.GET, "/api/v1/care/requests/sent"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/care/requests/{requestKey}/resend"),
                                mvc.matcher(HttpMethod.DELETE, "/api/v1/care/requests/{requestKey}"),
                                mvc.matcher(HttpMethod.POST, "/api/v1/members/phones"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/care/wards/{wardKey}/nickname"),
                                mvc.matcher(HttpMethod.DELETE, "/api/v1/care/wards/{wardKey}"),
                                mvc.matcher(HttpMethod.GET,  "/api/v1/location/settings/{wardKey}/collection-interval"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/location/settings/{wardKey}/collection-interval"),
                                mvc.matcher(HttpMethod.GET,  "/api/v1/location/anomaly-events/{wardKey}/route"),
                                mvc.matcher(HttpMethod.POST,   "/api/v1/care/wards/{wardKey}/safe-zones"),
                                mvc.matcher(HttpMethod.GET,    "/api/v1/care/wards/{wardKey}/safe-zones"),
                                mvc.matcher(HttpMethod.GET,    "/api/v1/care/wards/{wardKey}/safe-zones/{safeZoneKey}"),
                                mvc.matcher(HttpMethod.PATCH,  "/api/v1/care/wards/{wardKey}/safe-zones/{safeZoneKey}"),
                                mvc.matcher(HttpMethod.DELETE, "/api/v1/care/wards/{wardKey}/safe-zones/{safeZoneKey}")
                        ).hasRole("GUARDIAN")

                        .requestMatchers(
                                mvc.matcher(HttpMethod.PUT,   "/api/v1/notifications/device-tokens"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/care/wards"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/care/requests/received"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/care/requests/{requestKey}/accept"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/care/requests/{requestKey}/reject"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/care/wards/{wardKey}/caregivers"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/location/history/{wardKey}"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/notifications/settings/{wardKey}"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/notifications/settings/{wardKey}/safe-zone"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/notifications/settings/{wardKey}/danger-zone"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/notifications/settings/{wardKey}/anomaly"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/notifications/settings/{wardKey}/emergency-call"),
                                mvc.matcher(HttpMethod.PATCH, "/api/v1/notifications/settings/{wardKey}/battery"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/places/search"),
                                mvc.matcher(HttpMethod.POST,  "/api/v1/inquiries"),
                                mvc.matcher(HttpMethod.GET,   "/api/v1/inquiries/me")
                        ).hasAnyRole("GUARDIAN", "WARD")

                        .anyRequest().authenticated())
                .sessionManagement(configurer ->
                        configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(configurer ->
                        configurer
                                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                                .accessDeniedHandler(jwtAccessDeniedHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(deviceTokenAuthFilter, JwtAuthenticationFilter.class)
                .addFilterBefore(authExceptionTranslationFilter, DeviceTokenAuthFilter.class)
                .addFilterAfter(adminApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Stream.of(clientUrl).filter(url -> !url.isBlank()).toList());
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        CorsConfiguration siteConfig = new CorsConfiguration();
        siteConfig.setAllowedOrigins(Stream.of(clientUrl, siteUrl).filter(url -> !url.isBlank()).toList());
        siteConfig.addAllowedHeader("*");
        siteConfig.addAllowedMethod("*");
        siteConfig.setAllowCredentials(false);
        siteConfig.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/site/**", siteConfig);
        source.registerCorsConfiguration("/api/v1/admin/site-inquiries/**", siteConfig);
        source.registerCorsConfiguration("/api/v1/admin/inquiries/**", siteConfig);
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
