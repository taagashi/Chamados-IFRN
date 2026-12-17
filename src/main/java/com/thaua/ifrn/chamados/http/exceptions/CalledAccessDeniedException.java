package com.thaua.ifrn.chamados.http.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(code = HttpStatus.FORBIDDEN, reason = "Você não tem permissão para consultar este chamado")
public class CalledAccessDeniedException extends RuntimeException {
    public CalledAccessDeniedException() {
        super("Você não tem permissão para consultar este chamado");
    }
}
