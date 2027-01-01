package hotelbooking.guest.ifce;

public interface IPasswordResetService {
    void requestReset(String email);

    boolean isValid(String token);

    boolean resetPassword(String token, String newPassword);
}
