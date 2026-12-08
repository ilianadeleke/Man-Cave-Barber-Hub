package com.mancave.barberhub.customers.businesslayer;

import com.mancave.barberhub.customers.dataaccesslayer.Customer;
import com.mancave.barberhub.customers.dataaccesslayer.CustomerRepository;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccount;
import com.mancave.barberhub.customers.dataaccesslayer.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


@Component
@RequiredArgsConstructor
public class CustomerAccountWriter {

    private final CustomerRepository customerRepository;
    private final UserAccountRepository userAccountRepository;

    @Transactional
    public SavedCustomerAccount saveNewCustomer(Customer customer, String auth0UserId, String email) {
        Customer savedCustomer = customerRepository.saveAndFlush(customer);
        UserAccount account = userAccountRepository.saveAndFlush(
                UserAccount.createCustomerAccount(auth0UserId, email, savedCustomer.getCustomerId()));
        return new SavedCustomerAccount(savedCustomer, account);
    }

    public record SavedCustomerAccount(Customer customer, UserAccount account) {
    }
}
