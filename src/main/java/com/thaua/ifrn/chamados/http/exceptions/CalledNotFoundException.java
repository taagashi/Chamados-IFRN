package com.thaua.ifrn.chamados.http.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(code = HttpStatus.NOT_FOUND)
public class CalledNotFoundException extends RuntimeException {
    public CalledNotFoundException(String message) {
        super(message);
    }

    public CalledNotFoundException() {
        super("Chamado não foi encontrado");
    }
}
