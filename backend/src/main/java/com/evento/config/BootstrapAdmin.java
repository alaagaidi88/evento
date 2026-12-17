package com.evento.config;

import com.evento.dto.Api.Registration;
import com.evento.model.Types.Role;
import com.evento.repository.UserRepository;
import com.evento.service.Accounts;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class BootstrapAdmin implements ApplicationRunner {
    private final UserRepository users;
    private final Accounts accounts;
    private final Validator validator;
    private final String email;
    private final String password;

    public BootstrapAdmin(UserRepository users, Accounts accounts, Validator validator,
        @Value("${EVENTO_ADMIN_EMAIL:}") String email, @Value("${EVENTO_ADMIN_PASSWORD:}") String password) {
        this.users=users;
        this.accounts=accounts;
        this.validator=validator;
        this.email=email;
        this.password=password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN) || (email.isBlank() && password.isBlank())) return;
        var input=new Registration("EVENTO Administrator",email,password);
        if (!validator.validate(input).isEmpty())
            throw new IllegalStateException("Invalid EVENTO_ADMIN_EMAIL or EVENTO_ADMIN_PASSWORD");
        accounts.create(input,Role.ADMIN);
    }
}
