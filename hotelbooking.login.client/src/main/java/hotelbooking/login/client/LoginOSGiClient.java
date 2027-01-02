package hotelbooking.login.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.UserDTO;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

/**
 * Uses the ILoginService service and offers it as shell commands. It does not know the implementation bundle.
 */
public class LoginOSGiClient {

    private ComponentContext context;
    private ServiceReference<ILoginService> reference;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        loginService = context.locateService("LoginService", reference);
        System.out.println("Login client: activated, type hotel:login, hotel:whoami or hotel:logout");
    }

    public synchronized void gotService(ServiceReference<ILoginService> reference) {
        System.out.println("Login client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            loginService = context.locateService("LoginService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<ILoginService> reference) {
        System.out.println("Login client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            loginService = null;
        }
    }

    /**
     * Shell command, for example: hotel:login manager1@hotel.com 1
     */
    public synchronized void login(String username, String password) {
        System.out.println("Logged in as " + describe(loginService.login(username, password)));
    }

    /**
     * Shell command: hotel:whoami
     */
    public synchronized void whoami() {
        System.out.println(loginService.findCurrentUser().map(this::describe).orElse("Nobody is logged in"));
    }

    /**
     * Shell command: hotel:logout
     */
    public synchronized void logout() {
        loginService.logout();
        System.out.println("Logged out");
    }

    private String describe(UserDTO user) {
        return user.getName() + " " + user.getLastName() + " (" + user.getUsername() + ", " + user.getRole().getRoleType() + ")";
    }

}
