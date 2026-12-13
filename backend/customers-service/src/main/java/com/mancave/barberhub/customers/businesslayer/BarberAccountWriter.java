package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BarberAccountWriter {
    private final UserAccountRepository repository;

    @Transactional
    public UserAccount save(String auth0UserId, String email, UUID barberId) {
        return repository.saveAndFlush(UserAccount.createBarberAccount(auth0UserId, email, barberId));
    }
}
