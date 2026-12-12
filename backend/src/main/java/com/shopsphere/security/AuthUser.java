package com.shopsphere.security;

/** The authenticated principal placed in the SecurityContext by JwtAuthFilter. */
public record AuthUser(Long id, String email, String role) {}
