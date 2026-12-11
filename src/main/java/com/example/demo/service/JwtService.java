package com.example.demo.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    @Value("${app.jwt.secret}")
    String secret;

    @Value("${app.jwt.expire-seconds:86400}")
    long expireSeconds;

    private SecretKey key;
//给后端生成这个密钥
    @PostConstruct
    void init(){
        byte[] bytes = secret ==null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if(bytes.length<32){
            throw new IllegalStateException(
                    "app.jwt.secret 必须是至少32字节（256位）的随机字符串，请配置环境变量JWT_SECRET"
            );
        }
        this.key = Keys.hmacShaKeyFor(bytes);

    }
    public String createToken(long userId){
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expireSeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

    }
    //结论：不完全是“只是取出 id”。它最终确实是为了拿到用户 ID，
    // 但在取出之前还完成了 JWT 解析和签名校验。
    public long parseUserId(String token){
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.parseLong(claims.getSubject());

    }

}













