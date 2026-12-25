package com.cie.rental.controller;

import com.cie.rental.common.Result;
import com.cie.rental.dto.LoginRequest;
import com.cie.rental.dto.RegisterRequest;
import com.cie.rental.entity.SysUser;
import com.cie.rental.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<SysUser> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @PostMapping("/register")
    public Result<SysUser> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(authService.register(req));
    }
}
