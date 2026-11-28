
package com.precisionautocare.authservice.controller;

import com.precisionautocare.authservice.dto.AuthResponse;
import com.precisionautocare.authservice.entity.User;
import com.precisionautocare.authservice.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public User register(@RequestBody User user) {
        return authService.register(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody User user) {
        return authService.login(
                user.getUsername(),
                user.getPassword()
        );
    }

    @GetMapping("/users/{username}")
    public User getUserDetails(
            @PathVariable String username,
            @RequestHeader("X-Authenticated-Username") String loggedInUsername,
            @RequestHeader("X-Authenticated-Role") String role
    ) {
        if (!"ADMIN".equalsIgnoreCase(role)
                && !username.equals(loggedInUsername)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to view this user"
            );
        }

        return authService.getUserByUsername(username);
    }
}
