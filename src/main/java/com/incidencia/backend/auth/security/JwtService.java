package com.incidencia.backend.auth.security;

import com.incidencia.backend.usuario.entity.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

  @Value("${jwt.secret}")
  private String secret;

  @Value("${jwt.expiration}")
  private long expiration;

  private SecretKey getSigningKey() {
    byte[] keyBytes = Decoders.BASE64.decode(secret);
    return Keys.hmacShaKeyFor(keyBytes);
  }

  public String generarToken(Usuario usuario) {

    Instant ahora = Instant.now();
    Instant expiracion = ahora.plusMillis(expiration);

    return Jwts.builder()

        .subject(usuario.getUsername())

        .claim("id", usuario.getId())

        .claim("nombre", usuario.getNombre())

        .claim("rol", usuario.getRol().getNombre())

        .issuedAt(Date.from(ahora))

        .expiration(Date.from(expiracion))

        .signWith(getSigningKey())

        .compact();
  }

  public String obtenerUsername(String token) {

    return obtenerClaims(token).getSubject();
  }

  public Claims obtenerClaims(String token) {

    return Jwts.parser()
        .verifyWith(getSigningKey())
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  public boolean esTokenValido(String token) {

    try {
      Claims claims = obtenerClaims(token);

      return claims.getExpiration().after(new Date());

    } catch (Exception ex) {
      return false;
    }
  }
}