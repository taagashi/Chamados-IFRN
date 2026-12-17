package com.thaua.ifrn.chamados.security;

import com.thaua.ifrn.chamados.business.services.MyUserDetailsService;
import com.thaua.ifrn.chamados.business.services.TokenService;
import com.thaua.ifrn.chamados.security.configuration.SecurityConfiguration;
import com.thaua.ifrn.chamados.security.filters.AuthFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringJUnitConfig(RoleAuthorizationTests.Config.class)
@WebAppConfiguration
class RoleAuthorizationTests {
    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setup() { mvc = webAppContextSetup(context).apply(springSecurity()).build(); }

    @ParameterizedTest
    @CsvSource({
        "POST,/categories,ADMIN,200", "POST,/categories,REQUESTER,403", "PUT,/categories/1,TECHNICAL,403",
        "DELETE,/categories/1,ADMIN,200", "DELETE,/categories/1,REQUESTER,403",
        "POST,/sectors,ADMIN,200", "POST,/sectors,TECHNICAL,403", "DELETE,/sectors/1,REQUESTER,403",
        "POST,/auth/register/technical,ADMIN,200", "POST,/auth/register/technical,REQUESTER,403",
        "POST,/requesters/calleds,REQUESTER,200", "POST,/requesters/calleds,TECHNICAL,403", "POST,/requesters/calleds,ADMIN,403",
        "PATCH,/technicals/calleds/1,TECHNICAL,200", "PATCH,/technicals/calleds/1,REQUESTER,403", "PATCH,/technicals/calleds/1,ADMIN,403",
        "PATCH,/technicals/calleds/solve/1,TECHNICAL,200", "PATCH,/technicals/calleds/solve/1,REQUESTER,403",
        "PUT,/technicals/1,ADMIN,200", "PUT,/technicals/1,TECHNICAL,403",
        "PATCH,/technicals/1/deactivate,ADMIN,200", "PATCH,/technicals/1/deactivate,TECHNICAL,403",
        "GET,/calleds,ADMIN,200", "GET,/calleds,REQUESTER,200", "GET,/calleds,TECHNICAL,200",
        "POST,/calleds/1/interactions,REQUESTER,200", "POST,/calleds/1/interactions,TECHNICAL,200", "POST,/calleds/1/interactions,ADMIN,403",
        "GET,/categories,REQUESTER,200", "GET,/sectors,TECHNICAL,200", "GET,/users/me,REQUESTER,200",
        "POST,/unknown,ADMIN,403"
    })
    void restrictsEndpointsByRole(String method, String path, String role, int expected) throws Exception {
        mvc.perform(MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), path)
                .with(user("test").roles(role))).andExpect(status().is(expected));
    }

    @ParameterizedTest
    @CsvSource({"GET,/calleds,403", "POST,/categories,403", "POST,/auth/login,200", "POST,/auth/register,200"})
    void restrictsAnonymousRequests(String method, String path, int expected) throws Exception {
        mvc.perform(MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), path))
                .andExpect(status().is(expected));
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import(SecurityConfiguration.class)
    static class Config {
        @Bean MyUserDetailsService users() { return mock(MyUserDetailsService.class); }
        @Bean AuthFilter authFilter() { return new AuthFilter(mock(TokenService.class)); }
        @Bean Endpoint endpoint() { return new Endpoint(); }
    }

    // Isolates the real security chain from service/database behavior.
    @RestController
    static class Endpoint {
        @RequestMapping("/**") String ok() { return "ok"; }
    }
}
