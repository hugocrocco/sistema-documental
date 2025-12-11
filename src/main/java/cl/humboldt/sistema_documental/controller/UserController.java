package cl.humboldt.sistema_documental.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    @GetMapping("/api/usuario-actual")
    public String usuarioActual(Authentication auth) {
        return auth != null ? auth.getName() : "desconocido";
    }
}