package hotelbooking.login.test;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.login.ifce.IPasswordHasher;
import hotelbooking.model.Role;
import hotelbooking.model.User;
import hotelbooking.model.dto.UserDTO;
import hotelbooking.model.enums.RoleType;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Test driver for the ILoginService and IPasswordHasher services. It knows only the interfaces.
 * It creates its own accounts, and undoes them at the end.
 */
public class TestLogin {

    private ILoginService loginService;
    private IPasswordHasher passwordHasher;
    private JpaTemplate jpaTemplate;

    public void setLoginService(ILoginService loginService) {
        this.loginService = loginService;
    }

    public void setPasswordHasher(IPasswordHasher passwordHasher) {
        this.passwordHasher = passwordHasher;
    }

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void activate() {
        if (loginService != null && passwordHasher != null) {
            System.out.println("SUCCESS - Got ILoginService and IPasswordHasher services");
        } else {
            System.out.println("FAIL - could not get ILoginService or IPasswordHasher service");
            return;
        }

        try {
            jpaTemplate.tx(em -> {
                runTestCases(em);
                throw new UndoTestData();
            });
        } catch (UndoTestData e) {
            System.out.println("Login test: finished, the test data is undone");
        }
    }

    private void runTestCases(EntityManager em) {
        String hash = passwordHasher.hash("secret1");
        User manager = newUser(em, hash);
        User deactivated = newUser(em, hash);
        deactivated.setActive(false);

        testCase(1, "matches, right password", "true", () -> passwordHasher.matches("secret1", hash));
        testCase(2, "matches, one letter in capitals", "false", () -> passwordHasher.matches("Secret1", hash));
        testCase(3, "hash, same password again gives the same hash", "false", () -> passwordHasher.hash("secret1").equals(hash));

        testCase(4, "requireRole, nobody logged in", "Log in first: hotel:login <email> <password>",
                () -> loginService.requireRole(RoleType.HOTEL_MANAGER));
        testCase(5, "login, unknown email", "Invalid email or password", () -> loginService.login("nobody", "secret1"));
        testCase(6, "login, wrong password", "Invalid email or password",
                () -> loginService.login(manager.getUsername(), "secret2"));
        testCase(7, "login, deactivated account and wrong password", "Invalid email or password",
                () -> loginService.login(deactivated.getUsername(), "secret2"));
        testCase(8, "login, deactivated account and right password", "This account is deactivated",
                () -> loginService.login(deactivated.getUsername(), "secret1"));
        testCase(9, "findCurrentUser, after the failed logins", "nobody", this::currentUsername);

        testCase(10, "login, right password", manager.getUsername(),
                () -> loginService.login(manager.getUsername(), "secret1").getUsername());
        testCase(11, "requireRole, the role of the user", manager.getUsername(),
                () -> loginService.requireRole(RoleType.HOTEL_MANAGER).getUsername());
        testCase(12, "requireRole, another role", "This needs the role ADMIN, but " + manager.getUsername()
                + " has the role HOTEL_MANAGER", () -> loginService.requireRole(RoleType.ADMIN));
        testCase(13, "requireRole, one of two roles", manager.getUsername(),
                () -> loginService.requireRole(RoleType.ADMIN, RoleType.HOTEL_MANAGER).getUsername());
        testCase(14, "requireRole, two other roles", "This needs the role ADMIN or CUSTOMER, but " + manager.getUsername()
                + " has the role HOTEL_MANAGER", () -> loginService.requireRole(RoleType.ADMIN, RoleType.CUSTOMER));
        testCase(15, "findCurrentUser, account deactivated after the login", "nobody", () -> {
            manager.setActive(false);
            String username = currentUsername();
            manager.setActive(true);
            return username;
        });
        testCase(16, "findCurrentUser, after logout", "nobody", () -> {
            loginService.logout();
            return currentUsername();
        });
    }

    private String currentUsername() {
        return loginService.findCurrentUser().map(UserDTO::getUsername).orElse("nobody");
    }

    private User newUser(EntityManager em, String passwordHash) {
        Role role = em.createQuery("SELECT r FROM Role r WHERE r.roleType = :roleType", Role.class)
                .setParameter("roleType", RoleType.HOTEL_MANAGER)
                .getResultStream().findFirst().orElseGet(() -> new Role(RoleType.HOTEL_MANAGER));
        em.persist(role);
        User user = User.builder().username("test-" + UUID.randomUUID()).password(passwordHash)
                .name("Test").lastName("Manager").role(role).build();
        em.persist(user);
        return user;
    }

    private void testCase(int number, String call, String expected, Supplier<Object> operation) {
        String actual;
        try {
            actual = String.valueOf(operation.get());
        } catch (IllegalArgumentException | IllegalStateException e) {
            actual = e.getMessage();
        }
        System.out.println("Test case " + number + ": " + call + ": expected " + expected + ", returned " + actual
                + ": " + (actual.equals(expected) ? "PASS" : "FAIL"));
    }

    private static class UndoTestData extends RuntimeException {
    }

}
