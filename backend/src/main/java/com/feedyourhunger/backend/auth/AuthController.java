package com.feedyourhunger.backend.auth;

import com.feedyourhunger.backend.account.UserAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService authService,
                          RegistrationService registrationService,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.registrationService = registrationService;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request,
                                 HttpServletRequest httpRequest,
                                 HttpServletResponse httpResponse) {
        Authentication authentication = authService.login(request.correo(), request.contrasena());
        startSession(authentication, httpRequest, httpResponse);
        return authService.describe(authentication, httpRequest.getSession().getMaxInactiveInterval());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegisterRequest request,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse httpResponse) {
        UserAccount account = registrationService.register(request);
        Authentication authentication = authService.authenticateByEmail(account.getEmail());
        startSession(authentication, httpRequest, httpResponse);
        return authService.describe(authentication, httpRequest.getSession().getMaxInactiveInterval());
    }

    @GetMapping("/me")
    public SessionResponse me(Authentication authentication, HttpServletRequest httpRequest) {
        return authService.describe(authentication, httpRequest.getSession().getMaxInactiveInterval());
    }

    @PostMapping("/renew")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renew() {
    }

    private void startSession(Authentication authentication,
                              HttpServletRequest httpRequest,
                              HttpServletResponse httpResponse) {
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
    }
}
