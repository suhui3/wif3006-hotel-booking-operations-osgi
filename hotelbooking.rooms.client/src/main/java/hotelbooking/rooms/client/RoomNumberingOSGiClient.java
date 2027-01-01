package hotelbooking.rooms.client;

import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IRoomNumbering;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.util.Set;

/**
 * Uses the IRoomNumbering service and offers it as shell commands. It does not know the implementation bundle.
 */
public class RoomNumberingOSGiClient {

    private ComponentContext context;
    private ServiceReference<IRoomNumbering> reference;
    private IRoomNumbering roomNumbering;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        roomNumbering = context.locateService("RoomNumbering", reference);
        System.out.println("Rooms client: activated, type rooms:numbers or rooms:check");
    }

    public synchronized void gotService(ServiceReference<IRoomNumbering> reference) {
        System.out.println("Rooms client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            roomNumbering = context.locateService("RoomNumbering", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IRoomNumbering> reference) {
        System.out.println("Rooms client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            roomNumbering = null;
        }
    }

    /**
     * Shell command, for example: rooms:numbers DOUBLE 3
     */
    public synchronized void numbers(String roomType, int count) {
        System.out.println(roomNumbering.nextNumbers(RoomType.valueOf(roomType.toUpperCase()), count, Set.of()));
    }

    /**
     * Shell command, for example: rooms:check 12a
     */
    public synchronized void check(String roomNumber) {
        System.out.println("Stored as " + roomNumbering.normalise(roomNumber));
    }

}
