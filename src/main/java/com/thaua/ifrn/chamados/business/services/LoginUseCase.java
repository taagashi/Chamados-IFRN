package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.http.dto.request.auth.LoginRequest;
import com.thaua.ifrn.chamados.http.dto.response.auth.AuthLoginResponse;
import com.thaua.ifrn.chamados.persistence.entities.UserEntity;
import com.thaua.ifrn.chamados.persistence.mappers.AuthMapper;
import com.thaua.ifrn.chamados.persistence.repositories.SectorRepository;
import com.thaua.ifrn.chamados.persistence.repositories.TechnicalRepository;
import com.thaua.ifrn.chamados.persistence.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginUseCase {
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final AuthMapper authMapper;

    public AuthLoginResponse execute(LoginRequest request) {
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(request.email(), request.password());
        UserEntity authenticatedUser = (UserEntity) authenticationManager.authenticate(authenticationToken).getPrincipal();

        authenticatedUser.getToken().setAccessToken(tokenService.generateToken(authenticatedUser));

        UserEntity savedUser = this.userRepository.save(authenticatedUser);

        return this.authMapper.map(savedUser.getToken());
    }
}
