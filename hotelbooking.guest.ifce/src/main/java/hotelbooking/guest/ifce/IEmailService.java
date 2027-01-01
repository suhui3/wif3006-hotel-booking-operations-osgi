package hotelbooking.guest.ifce;

public interface IEmailService {
    void sendPasswordReset(String recipient, String token);
}
