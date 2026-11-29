package com.br.CLAI.exception;

public class ArmazenamentoException extends RuntimeException {

    public ArmazenamentoException(String message, Throwable cause) {
        super(message, cause);
    }

    public ArmazenamentoException(String message) {
        super(message);
    }
}
