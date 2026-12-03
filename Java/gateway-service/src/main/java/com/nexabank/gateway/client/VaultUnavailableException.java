package com.nexabank.gateway.client;

public class VaultUnavailableException extends RuntimeException {
    public VaultUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
