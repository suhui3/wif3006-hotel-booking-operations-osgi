package hotelbooking.guest.ifce;

import hotelbooking.model.Customer;

import java.util.Optional;

public interface ICustomerService {

    Optional<Customer> findByUserId(Long userId);

    Optional<Customer> findByUsername(String username);
}
