package hotelbooking.rooms.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.NightPriceDTO;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.StayQuoteDTO;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.exception.InvalidPricingException;
import hotelbooking.rooms.ifce.IHotelManagerService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IPricingService;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Uses the IPricingService service and offers it as shell commands (UC-07): the price of each night for a customer, and the
 * pricing rules of a hotel for its manager. It does not know the implementation bundle or the bundles of the rules.
 */
public class PricingOSGiClient {

    private ComponentContext context;
    private ServiceReference<IPricingService> reference;
    private IPricingService pricingService;
    private IPricingSettingsService pricingSettingsService;
    private IHotelService hotelService;
    private IHotelManagerService hotelManagerService;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        pricingService = context.locateService("PricingService", reference);
        System.out.println("Pricing client: activated, type rooms:quote, pricing, editPricing, addSeason or deleteSeason");
    }

    public synchronized void gotService(ServiceReference<IPricingService> reference) {
        System.out.println("Pricing client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            pricingService = context.locateService("PricingService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IPricingService> reference) {
        System.out.println("Pricing client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            pricingService = null;
        }
    }

    public void bindPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void bindHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void bindHotelManagerService(IHotelManagerService hotelManagerService) {
        this.hotelManagerService = hotelManagerService;
    }

    public void bindLoginService(ILoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * Shell command, for example: rooms:quote 7 2027-03-19 2027-03-22 DOUBLE:2 SUITE:1
     *
     * @param rooms the selected rooms, each as type:rooms
     */
    public synchronized void quote(Long hotelId, String checkin, String checkout, String... rooms) {
        loginService.requireRole(RoleType.CUSTOMER, RoleType.HOTEL_MANAGER);
        LocalDate checkinDate = CommandInput.checkinDate(checkin);
        LocalDate checkoutDate = CommandInput.date(checkout);
        List<RoomSelectionDTO> selections = readSelections(rooms);
        String hotelName = hotelService.findHotelDtoById(hotelId).getName();

        StayQuoteDTO quote = pricingService.quote(hotelId, checkinDate, checkoutDate, selections);
        if (quote.getLines().isEmpty()) {
            throw new IllegalArgumentException("Select at least one room");
        }
        System.out.println(hotelName + ", " + CommandOutput.day(checkinDate) + " to " + CommandOutput.day(checkoutDate));
        System.out.printf("%-16s %-12s %12s %22s %14s%n", "Night", "Rooms", "Base price", "Surcharge or discount", "Amount");
        for (NightPriceDTO line : quote.getLines()) {
            System.out.printf("%-16s %-12s %12s %22s %14s%n", CommandOutput.day(line.getNight()),
                    line.getQuantity() + " x " + line.getRoomType().getDisplayName(), CommandOutput.money(line.getBaseRate()),
                    adjustment(line.getAdjustment()), CommandOutput.money(line.getAmount()));
        }
        System.out.printf("%-65s %14s%n", "Total", CommandOutput.money(quote.getTotal()));
    }

    /**
     * Shell command, for example: rooms:pricing 7
     */
    public synchronized void pricing(Long hotelId) {
        print(hotelId, findSettings(hotelId, requireManagerId()));
    }

    /**
     * Shell command, for example: rooms:editPricing 7 weekend 20, or rooms:editPricing 7 longStay 10
     */
    public synchronized void editPricing(Long hotelId, String what, String percent) {
        Long managerId = requireManagerId();
        PricingSettingsDTO settings = findSettings(hotelId, managerId);
        switch (what.toLowerCase()) {
            case "weekend" -> settings.setWeekendSurchargePercent(CommandInput.percent(percent));
            case "longstay" -> settings.setLongStayDiscountPercent(CommandInput.percent(percent));
            default -> throw new IllegalArgumentException(
                    "You can change weekend or longStay. Use addSeason and deleteSeason for the peak seasons");
        }
        save(hotelId, managerId, settings);
    }

    /**
     * Shell command, for example: rooms:addSeason 7 "Easter" 2027-03-26 2027-03-29 30
     */
    public synchronized void addSeason(Long hotelId, String name, String firstNight, String lastNight, String increasePercent) {
        Long managerId = requireManagerId();
        PricingSettingsDTO settings = findSettings(hotelId, managerId);
        settings.getPeakSeasons().add(new PeakSeasonDTO(name, CommandInput.date(firstNight), CommandInput.date(lastNight),
                CommandInput.percent(increasePercent)));
        save(hotelId, managerId, settings);
    }

    /**
     * Shell command, for example: rooms:deleteSeason 7 2027-03-26
     *
     * @param firstNight the seasons of a hotel never overlap, so the first night is enough to find one
     */
    public synchronized void deleteSeason(Long hotelId, String firstNight) {
        Long managerId = requireManagerId();
        PricingSettingsDTO settings = findSettings(hotelId, managerId);
        LocalDate date = CommandInput.date(firstNight);
        if (!settings.getPeakSeasons().removeIf(season -> season.getStartDate().equals(date))) {
            throw new IllegalArgumentException("This hotel has no peak season that starts on " + date);
        }
        save(hotelId, managerId, settings);
    }

    private Long requireManagerId() {
        return hotelManagerService.findManagerIdByUserId(loginService.requireRole(RoleType.HOTEL_MANAGER).getId());
    }

    // The settings service does not check the owner when it reads, so look up the hotel of this manager first
    private PricingSettingsDTO findSettings(Long hotelId, Long managerId) {
        hotelService.findHotelByIdAndManagerId(hotelId, managerId);
        return pricingSettingsService.findSettings(hotelId);
    }

    private void save(Long hotelId, Long managerId, PricingSettingsDTO settings) {
        try {
            pricingSettingsService.saveSettings(hotelId, managerId, settings);
        } catch (InvalidPricingException e) {
            throw new IllegalArgumentException("Nothing was saved. " + String.join(". ", e.getFieldErrors().values()));
        }
        print(hotelId, pricingSettingsService.findSettings(hotelId));
    }

    private List<RoomSelectionDTO> readSelections(String... rooms) {
        List<RoomSelectionDTO> selections = new ArrayList<>();
        for (String room : rooms) {
            String[] parts = room.split(":");
            if (parts.length != 2) {
                throw new IllegalArgumentException("Enter each room type as type:rooms, for example DOUBLE:2");
            }
            selections.add(new RoomSelectionDTO(CommandInput.roomType(parts[0]), CommandInput.count(parts[1])));
        }
        return selections;
    }

    private void print(Long hotelId, PricingSettingsDTO settings) {
        System.out.println(hotelService.findHotelDtoById(hotelId).getName() + ", pricing rules");
        System.out.println("Weekend surcharge: " + percent(settings.getWeekendSurchargePercent()) + " on Friday and Saturday nights");
        System.out.println("Long-stay discount: " + percent(settings.getLongStayDiscountPercent()) + " on every night of a stay of "
                + settings.getLongStayMinNights() + " nights or more");
        if (settings.getPeakSeasons().isEmpty()) {
            System.out.println("Peak seasons: none");
            return;
        }
        System.out.printf("%-12s %-12s %9s  %s%n", "First night", "Last night", "Increase", "Peak season");
        for (PeakSeasonDTO season : settings.getPeakSeasons()) {
            System.out.printf("%-12s %-12s %9s  %s%n", season.getStartDate(), season.getEndDate(),
                    percent(season.getIncreasePercent()), season.getName());
        }
    }

    private String percent(BigDecimal percent) {
        return percent.stripTrailingZeros().toPlainString() + "%";
    }

    private String adjustment(BigDecimal adjustment) {
        return switch (adjustment.signum()) {
            case 0 -> "-";
            case 1 -> "+ " + CommandOutput.money(adjustment);
            default -> "- " + CommandOutput.money(adjustment.abs());
        };
    }

}
