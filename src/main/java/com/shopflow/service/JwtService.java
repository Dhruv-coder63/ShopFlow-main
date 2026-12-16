package com.shopflow.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secretKey;


    private SecretKey getSignIntKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }
    public String generateToken(String email,String role){
        return Jwts.builder()
                .subject(email)
                .claim("role",role)
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + 1000*60*60)
                ).signWith(getSignIntKey())
                .compact();
    }
    public String extractEmail(String token){
       return Jwts.parser()
               .verifyWith(getSignIntKey())
               .build()
               .parseSignedClaims(token)
               .getPayload()
               .getSubject();
    }
    public String extractRole(String token){
        return Jwts.parser()
                .verifyWith(getSignIntKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("role",String.class);
    }
}
