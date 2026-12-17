package com.thaua.ifrn.chamados.http.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidCalledOperation extends RuntimeException {
    public InvalidCalledOperation(String message) {
        super(message);
    }
}
