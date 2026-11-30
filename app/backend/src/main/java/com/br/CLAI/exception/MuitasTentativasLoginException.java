package com.br.CLAI.exception;

public class MuitasTentativasLoginException extends RuntimeException {

    private final long retryAfterSeconds;

    public MuitasTentativasLoginException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
