package com.ai.casemind.controller;

import com.ai.casemind.dto.AcceptInviteRequest;
import com.ai.casemind.dto.AuthResponse;
import com.ai.casemind.dto.LoginRequest;
import com.ai.casemind.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/accept-invite")
    public ResponseEntity<String> acceptInvite(@Valid @RequestBody AcceptInviteRequest request) {
        authService.acceptInvite(request);
        return ResponseEntity.ok("Invite accepted successfully. You can now login.");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}
