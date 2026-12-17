package com.thaua.ifrn.chamados.security;

import com.thaua.ifrn.chamados.business.services.TokenService;
import com.thaua.ifrn.chamados.http.exceptions.UserNotFoundException;
import com.thaua.ifrn.chamados.security.filters.AuthFilter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthFilterTests {
    @Test void rejectsTokenFromDeactivatedUser() throws Exception {
        SecurityContextHolder.clearContext();
        TokenService tokens = mock(TokenService.class);
        when(tokens.extractEmail("token")).thenReturn("user@example.com");
        when(tokens.findUserByToken("token")).thenThrow(new UserNotFoundException());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        new AuthFilter(tokens).doFilter(request, response, chain);
        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(chain);
    }
}
