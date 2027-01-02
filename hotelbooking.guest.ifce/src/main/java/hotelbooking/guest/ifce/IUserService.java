package hotelbooking.guest.ifce;

import hotelbooking.model.User;
import hotelbooking.model.dto.ResetPasswordDTO;
import hotelbooking.model.dto.UserDTO;
import hotelbooking.model.dto.UserRegistrationDTO;

import java.util.List;

public interface IUserService {

    User saveUser(UserRegistrationDTO registrationDTO);

    // For registration
    User findUserByUsername(String username);

    UserDTO findUserDTOByUsername(String username);

    UserDTO findUserById(Long id);

    List<UserDTO> findAllUsers();

    void updateUser(UserDTO userDTO);

    void updateLoggedInUser(UserDTO userDTO);

    void setAccountActive(Long id, boolean active);

    User resetPassword(ResetPasswordDTO resetPasswordDTO);

}
