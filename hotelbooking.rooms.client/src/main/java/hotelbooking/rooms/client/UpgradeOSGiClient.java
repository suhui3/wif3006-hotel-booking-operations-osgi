package hotelbooking.rooms.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.UpgradeSuggestionDTO;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IUpgradeService;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Uses the IUpgradeService service and offers it as a shell command (UC-09): a higher room type for a customer when the
 * requested one is sold out. It does not know the implementation bundle.
 */
public class UpgradeOSGiClient {

    private ComponentContext context;
    private ServiceReference<IUpgradeService> reference;
    private IUpgradeService upgradeService;
    private IHotelService hotelService;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        upgradeService = context.locateService("UpgradeService", reference);
        System.out.println("Upgrade client: activated, type rooms:upgrade");
    }

    public synchronized void gotService(ServiceReference<IUpgradeService> reference) {
        System.out.println("Upgrade client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            upgradeService = context.locateService("UpgradeService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IUpgradeService> reference) {
        System.out.println("Upgrade client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            upgradeService = null;
        }
    }

    public void bindHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void bindLoginService(ILoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * Shell command, for example: rooms:upgrade 7 2027-03-15 2027-03-17 DELUXE:1
     *
     * @param room the sold out room type and the number of rooms the customer needs, as type:rooms
     */
    public synchronized void upgrade(Long hotelId, String checkin, String checkout, String room) {
        loginService.requireRole(RoleType.CUSTOMER, RoleType.HOTEL_MANAGER);
        LocalDate checkinDate = CommandInput.checkinDate(checkin);
        LocalDate checkoutDate = CommandInput.date(checkout);
        RoomSelectionDTO requested = CommandInput.selection(room);
        String hotelName = hotelService.findHotelDtoById(hotelId).getName();

        Optional<UpgradeSuggestionDTO> suggestion = upgradeService.suggest(hotelId, requested.getRoomType(), requested.getCount(),
                checkinDate, checkoutDate);
        System.out.println(hotelName + ", " + CommandOutput.day(checkinDate) + " to " + CommandOutput.day(checkoutDate));
        if (suggestion.isPresent()) {
            print(suggestion.get());
        } else {
            System.out.println("No upgrade available for these dates. You asked for " + rooms(requested.getCount(), requested.getRoomType())
                    + ". You can choose another room type, fewer rooms or other dates");
        }
    }

    private void print(UpgradeSuggestionDTO suggestion) {
        int quantity = suggestion.getQuantity();
        String upgrade = rooms(quantity, suggestion.getUpgradeType());
        System.out.println(suggestion.getRequestedType().getDisplayName() + " rooms are sold out. Would you like to upgrade to "
                + suggestion.getUpgradeType().getDisplayName() + "?");
        System.out.printf("%-26s %-12s %-18s %s%n", "", "Rooms", "Guests per room", "Price for the whole stay");
        print("You asked for (sold out)", rooms(quantity, suggestion.getRequestedType()), suggestion.getRequestedType(),
                suggestion.getRequestedPrice());
        print("Upgrade", upgrade, suggestion.getUpgradeType(), suggestion.getUpgradePrice());
        System.out.printf("%-58s %24s%n", "Price difference", CommandOutput.signedMoney(suggestion.getPriceDifference()));
        System.out.println("Price of the upgrade per night");
        CommandOutput.printNightPrices(suggestion.getUpgradeNightPrices(), suggestion.getUpgradePrice());
        System.out.println("Nothing is reserved yet. To accept, book " + upgrade + " for these dates");
    }

    private void print(String label, String rooms, RoomType roomType, BigDecimal price) {
        System.out.printf("%-26s %-12s %-18d %24s%n", label, rooms, roomType.getCapacity(), CommandOutput.money(price));
    }

    private String rooms(int quantity, RoomType roomType) {
        return quantity + " x " + roomType.getDisplayName();
    }

}
