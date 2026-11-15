package com.finance.api.dto;

/**
 * Demande de connexion
 */
public record LoginRequest(String username, String password) {
}