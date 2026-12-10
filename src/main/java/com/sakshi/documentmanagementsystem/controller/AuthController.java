package com.sakshi.documentmanagementsystem.controller;
import com.sakshi.documentmanagementsystem.dto.AuthResponse;
import com.sakshi.documentmanagementsystem.dto.LoginRequest;
import com.sakshi.documentmanagementsystem.dto.RegisterRequest;
import com.sakshi.documentmanagementsystem.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    //function of response parameters of request inside service business logic calling and return in response calling

    @GetMapping("/test/protected")
    public String protectedEndpoint() {
        return "JWT authentication successful!";
    }
    @PostMapping("/register")
   public ResponseEntity<String> register(
            @Valid @RequestBody RegisterRequest request) {

        authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("User registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                authService.login(request)
        );
    }
}