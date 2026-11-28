
package com.precisionautocare.servicerecord.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "auth-service")
public interface AuthClient {

    @GetMapping("/api/auth/users/{username}")
    AuthUserResponse getUserByUsername(
            @PathVariable String username,
            @RequestHeader("X-Authenticated-Username") String loggedInUsername,
            @RequestHeader("X-Authenticated-Role") String role
    );
}
