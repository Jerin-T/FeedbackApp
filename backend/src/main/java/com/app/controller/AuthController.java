
package com.app.controller;

import com.app.dto.LoginRequest;

import com.app.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final AuthService service;

  public AuthController(AuthService service) {
    this.service = service;
  }

  @PostMapping("/login")
  public org.springframework.http.ResponseEntity<?> login(@RequestBody LoginRequest req) {
    try {
      String token = service.login(req.getUsername(), req.getPassword());
      return org.springframework.http.ResponseEntity.ok(Map.of("token", token));
    } catch (IllegalArgumentException e) {
      return org.springframework.http.ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
    }
  }

  @PostMapping("/register")
  public org.springframework.http.ResponseEntity<?> register(@RequestBody LoginRequest req) {
    try {
      service.register(req.getUsername(), req.getPassword());
      return org.springframework.http.ResponseEntity.ok(Map.of("message", "User registered successfully"));
    } catch (IllegalArgumentException e) {
      return org.springframework.http.ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
  }
}
