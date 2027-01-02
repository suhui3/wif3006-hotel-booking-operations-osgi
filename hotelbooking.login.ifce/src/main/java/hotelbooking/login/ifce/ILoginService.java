package hotelbooking.login.ifce;

import hotelbooking.model.dto.UserDTO;
import hotelbooking.model.enums.RoleType;

import java.util.Optional;

/**
 * Who uses the console. Each console has its own login, so two consoles can have two different users. Code that does not
 * run in a console, such as a test driver, has one login per thread.
 */
public interface ILoginService {

    /**
     * @throws IllegalArgumentException if the email or password is wrong, or the account is deactivated. The message can be
     *         shown to the user.
     */
    UserDTO login(String username, String password);

    void logout();

    /**
     * The user as stored now. Empty if nobody is logged in, or the account was deactivated after the login.
     */
    Optional<UserDTO> findCurrentUser();

    /**
     * Call this first in every command that is only for some roles, and name each role that may use it. The service behind
     * the command must still check that the hotel or booking belongs to this user.
     *
     * @return the current user
     * @throws IllegalStateException if nobody is logged in, or the user has another role. The message can be shown to the user.
     */
    UserDTO requireRole(RoleType... roles);

}
