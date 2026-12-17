package com.thaua.ifrn.chamados.http.exceptions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTests {

    @ParameterizedTest
    @MethodSource("handledExceptions")
    void returnsExpectedStatusAndMessage(RuntimeException exception, int expectedStatus, String expectedMessage)
            throws Exception {
        standaloneSetup(new FailingController(exception))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/failure"))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.error").value(HttpStatus.valueOf(expectedStatus).getReasonPhrase()))
                .andExpect(jsonPath("$.path").value("/failure"))
                .andExpect(jsonPath("$.message").value(expectedMessage));
    }

    @Test
    void returnsValidationMessagesByField() throws Exception {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Informe um email válido"));
        bindingResult.addError(new FieldError("request", "name", "Informe o nome"));
        MethodParameter parameter = new MethodParameter(FailingController.class.getMethod("fail"), -1);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(parameter, bindingResult);

        standaloneSetup(new ValidationController(exception))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/validation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/validation"))
                .andExpect(jsonPath("$.message.email").value("Informe um email válido"))
                .andExpect(jsonPath("$.message.name").value("Informe o nome"));
    }

    static Stream<Arguments> handledExceptions() {
        return Stream.of(
                Arguments.of(new CalledNotFoundException(), 404, "Chamado não foi encontrado"),
                Arguments.of(new CategoryNotFoundException(), 404, "Categoria não foi encontrada"),
                Arguments.of(new SectorNotFoundException(), 404, "Setor não foi encontrado"),
                Arguments.of(new TechnicalNotFoundException(), 404, "Técnico não foi encontrado"),
                Arguments.of(new UserNotFoundException(), 404, "Usuário não foi encontrado"),
                Arguments.of(new CalledNotFoundException("Chamado indisponível"), 404, "Chamado indisponível"),
                Arguments.of(new InvalidCalledOperation("Não é possível cancelar um chamado que não está aberto"),
                        400, "Não é possível cancelar um chamado que não está aberto"),
                Arguments.of(new CalledAccessDeniedException(), 403, "Você não tem permissão para consultar este chamado"),
                Arguments.of(new AccessDeniedException("Você só pode consultar seus próprios chamados"),
                        403, "Você só pode consultar seus próprios chamados"),
                Arguments.of(new BadCredentialsException("Internal authentication details"),
                        401, "Email ou senha inválidos"),
                Arguments.of(new DataIntegrityViolationException("Internal SQL details"), 409,
                        "Não foi possível salvar ou excluir o registro: existem dados duplicados, inválidos ou vínculos com outros registros"),
                Arguments.of(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a solução do chamado"),
                        400, "Informe a solução do chamado"),
                Arguments.of(new ResponseStatusException(HttpStatus.CONFLICT,
                                "Não é possível excluir um registro com vínculos existentes"),
                        409, "Não é possível excluir um registro com vínculos existentes")
        );
    }

    @RestController
    static class ValidationController {
        private final MethodArgumentNotValidException exception;

        ValidationController(MethodArgumentNotValidException exception) {
            this.exception = exception;
        }

        @GetMapping("/validation")
        public void validate() throws MethodArgumentNotValidException {
            throw exception;
        }
    }

    @RestController
    static class FailingController {
        private final RuntimeException exception;

        FailingController(RuntimeException exception) {
            this.exception = exception;
        }

        @GetMapping("/failure")
        public void fail() {
            throw exception;
        }
    }
}
