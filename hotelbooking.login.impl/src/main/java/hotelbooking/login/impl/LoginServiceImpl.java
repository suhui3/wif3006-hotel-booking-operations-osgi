package hotelbooking.login.impl;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.login.ifce.IPasswordHasher;
import hotelbooking.model.User;
import hotelbooking.model.dto.UserDTO;
import hotelbooking.model.enums.RoleType;
import org.apache.aries.jpa.template.JpaTemplate;
import org.apache.felix.service.command.Job;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

/**
 * Provides the ILoginService service, see META-INF/component.xml.
 */
public class LoginServiceImpl implements ILoginService {

    // The user ID per console, or per thread outside a console. The keys are weak, so a closed console is forgotten.
    private final Map<Object, Long> userIds = Collections.synchronizedMap(new WeakHashMap<>());

    private JpaTemplate jpaTemplate;
    private IPasswordHasher passwordHasher;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindPasswordHasher(IPasswordHasher passwordHasher) {
        this.passwordHasher = passwordHasher;
    }

    @Override
    public UserDTO login(String username, String password) {
        User user = jpaTemplate.txExpr(em -> em.createQuery("SELECT u FROM User u WHERE u.username = :username", User.class)
                .setParameter("username", username)
                .getResultStream().findFirst().orElse(null));
        if (user == null || !passwordHasher.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        // Only someone who knows the password may learn that the account is deactivated
        if (!user.isActive()) {
            throw new IllegalArgumentException("This account is deactivated");
        }
        userIds.put(currentConsole(), user.getId());
        return mapUserToUserDto(user);
    }

    @Override
    public void logout() {
        userIds.remove(currentConsole());
    }

    @Override
    public Optional<UserDTO> findCurrentUser() {
        Long userId = userIds.get(currentConsole());
        if (userId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(jpaTemplate.txExpr(em -> em.find(User.class, userId)))
                .filter(User::isActive)
                .map(this::mapUserToUserDto);
    }

    @Override
    public UserDTO requireRole(RoleType... roles) {
        UserDTO user = findCurrentUser()
                .orElseThrow(() -> new IllegalStateException("Log in first: hotel:login <email> <password>"));
        if (!List.of(roles).contains(user.getRole().getRoleType())) {
            throw new IllegalStateException("This needs the role " + Arrays.stream(roles).map(RoleType::name)
                    .collect(Collectors.joining(" or ")) + ", but " + user.getUsername()
                    + " has the role " + user.getRole().getRoleType());
        }
        return user;
    }

    private static Object currentConsole() {
        Job job = Job.Utils.current();
        return job == null ? Thread.currentThread() : job.session();
    }

    private UserDTO mapUserToUserDto(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .name(user.getName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .active(user.isActive())
                .build();
    }

}
