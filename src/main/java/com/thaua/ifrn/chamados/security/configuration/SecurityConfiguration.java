package com.thaua.ifrn.chamados.security.configuration;

import com.thaua.ifrn.chamados.business.services.MyUserDetailsService;
import com.thaua.ifrn.chamados.domain.enums.Role;
import com.thaua.ifrn.chamados.security.filters.AuthFilter;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfiguration {
    private final MyUserDetailsService myUserDetailsService;
    private final AuthFilter authFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) {
        return httpSecurity.csrf(CsrfConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .addFilterBefore(this.authFilter, UsernamePasswordAuthenticationFilter.class)
        .authorizeHttpRequests( authorize -> authorize
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/swagger/**", "/swagger-ui/**", "/v3/**").permitAll()
                .requestMatchers("/auth/register/technical").hasRole(Role.ADMIN.name())
                .requestMatchers(HttpMethod.POST, "/auth/register", "/auth/login").permitAll()
                .requestMatchers("/server/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/sectors/**").authenticated()
                .requestMatchers("/sectors/**").hasRole(Role.ADMIN.name())
                .requestMatchers(HttpMethod.GET, "/categories/**").authenticated()
                .requestMatchers("/categories/**").hasRole(Role.ADMIN.name())
                .requestMatchers("/requesters/**").hasRole(Role.REQUESTER.name())
                .requestMatchers(HttpMethod.PATCH, "/technicals/calleds/**").hasRole(Role.TECHNICAL.name())
                .requestMatchers("/technicals/**").hasRole(Role.TECHNICAL.name())
                .requestMatchers(HttpMethod.POST, "/calleds/*/interactions").hasAnyRole(Role.REQUESTER.name(), Role.TECHNICAL.name())
                .requestMatchers(HttpMethod.GET, "/calleds/**").hasAnyRole(Role.ADMIN.name(), Role.REQUESTER.name(), Role.TECHNICAL.name())
                .requestMatchers(HttpMethod.GET, "/users/me").authenticated()
                .anyRequest().denyAll()
        )
        .build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider daoAuthenticationProvider = new DaoAuthenticationProvider(this.myUserDetailsService);
        daoAuthenticationProvider.setPasswordEncoder(this.passwordEncoder());
        return daoAuthenticationProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) {
        return  configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
