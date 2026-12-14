package com.stock.controller;

import com.stock.service.AuthService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AuthService authService;

    public AccountController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(@RequestAttribute("userId") Long userId) {
        return authService.logout(userId);
    }

    @PostMapping("/password")
    public Map<String, Object> password(@RequestAttribute("userId") Long userId,
                                        @RequestBody Map<String, String> body) {
        return authService.changePassword(userId,
                body.get("oldPassword"), body.get("newPassword"));
    }
}