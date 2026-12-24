package com.authService.controller;

import com.common.configurations.config.BrowserSessions;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.bind.annotation.RequestParam;
import com.authService.processor.UserAuthPointsProcessor;
import org.springframework.beans.factory.annotation.Autowired;
import com.common.dto.structure.ResponseDTO;
import com.authService.dto.LoginRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("api/auth")
public class AuthController {

    @Autowired
    UserAuthPointsProcessor processor;

    @Autowired
    BrowserSessions sessions;

    @PostMapping("/logout")
    public Mono<Void> logout(ServerWebExchange exchange, @RequestParam(defaultValue = "false") boolean all) {
        return sessions.revoke(exchange, all);
    }

    @PostMapping("/token")
    public Mono<ResponseDTO> getToken(@RequestBody LoginRequest loginRequest, ServerWebExchange exchange) {
        return processor.getToken(loginRequest).flatMap(result -> {
            if (result.getStatus() != 200) return Mono.just(result);
            return sessions.issue(exchange, result.getJsonText().path("email").asText()).thenReturn(result);
        });
    }
}
