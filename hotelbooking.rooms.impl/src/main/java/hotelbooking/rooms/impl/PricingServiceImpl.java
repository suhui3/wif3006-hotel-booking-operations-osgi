package hotelbooking.rooms.impl;

import hotelbooking.model.Booking;
import hotelbooking.model.BookingNightPrice;
import hotelbooking.model.dto.NightPriceDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.StayQuoteDTO;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IPricingRule;
import hotelbooking.rooms.ifce.IPricingService;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import org.apache.aries.jpa.template.JpaTemplate;
import org.apache.aries.jpa.template.TransactionType;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Provides the IPricingService service (UC-07), see META-INF/component.xml. The pricing rules are services of other bundles.
 * They can be started and stopped at any time, and a price is calculated with the rules that are running at that moment.
 */
public class PricingServiceImpl implements IPricingService {

    // Safe to read while another thread starts or stops a rule
    private final List<IPricingRule> pricingRules = new CopyOnWriteArrayList<>();

    private JpaTemplate jpaTemplate;
    private IPricingSettingsService pricingSettingsService;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void gotRule(IPricingRule rule) {
        System.out.println("Pricing service: got the rule " + rule.getClass().getSimpleName());
        pricingRules.add(rule);
    }

    public void lostRule(IPricingRule rule) {
        System.out.println("Pricing service: lost the rule " + rule.getClass().getSimpleName());
        pricingRules.remove(rule);
    }

    @Override
    public StayQuoteDTO quote(Long hotelId, LocalDate checkinDate, LocalDate checkoutDate, List<RoomSelectionDTO> roomSelections) {
        if (!checkoutDate.isAfter(checkinDate)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }

        // Add up the selections first, in case the same room type was sent twice
        Map<RoomType, Integer> quantities = new TreeMap<>();
        for (RoomSelectionDTO selection : roomSelections) {
            if (selection.getRoomType() == null) {
                throw new IllegalArgumentException("Room type is missing");
            }
            if (selection.getCount() < 0) {
                throw new IllegalArgumentException("The number of rooms cannot be negative");
            }
            if (selection.getCount() > 0) {
                quantities.merge(selection.getRoomType(), selection.getCount(), Math::addExact);
            }
        }

        return jpaTemplate.txExpr(em -> {
            PricingSettingsDTO settings = pricingSettingsService.findSettings(hotelId);
            // One calculator for the whole stay, so that every night gets the same rules
            PricingCalculator pricingCalculator = new PricingCalculator(pricingRules);
            List<NightPriceDTO> lines = new ArrayList<>();
            quantities.forEach((roomType, quantity) -> lines.addAll(pricingCalculator.priceNights(
                    roomType, quantity, findBasePrice(em, hotelId, roomType), checkinDate, checkoutDate, settings)));

            BigDecimal total = lines.stream().map(NightPriceDTO::getAmount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            return new StayQuoteDTO(hotelId, checkinDate, checkoutDate, lines, total);
        });
    }

    // Mandatory: without a transaction of the caller, the prices would stay when the booking is not saved
    @Override
    public void saveNightPrices(Long bookingId, StayQuoteDTO quote) {
        jpaTemplate.tx(TransactionType.Mandatory, em -> {
            Booking booking = em.getReference(Booking.class, bookingId);
            for (NightPriceDTO line : quote.getLines()) {
                em.persist(BookingNightPrice.builder()
                        .booking(booking)
                        .night(line.getNight())
                        .roomType(line.getRoomType())
                        .quantity(line.getQuantity())
                        .baseRate(line.getBaseRate())
                        .adjustment(line.getAdjustment())
                        .amount(line.getAmount())
                        .build());
            }
        });
    }

    @Override
    public List<NightPriceDTO> findNightPrices(Long bookingId) {
        // Saved in the order of the quote, so the IDs give the same order
        return jpaTemplate.txExpr(em -> em.createQuery("SELECT new hotelbooking.model.dto.NightPriceDTO(" +
                        "p.night, p.roomType, p.quantity, p.baseRate, p.adjustment, p.amount) " +
                        "FROM BookingNightPrice p WHERE p.booking.id = :bookingId ORDER BY p.id", NightPriceDTO.class)
                .setParameter("bookingId", bookingId)
                .getResultList());
    }

    private BigDecimal findBasePrice(EntityManager em, Long hotelId, RoomType roomType) {
        return em.createQuery("SELECT r.pricePerNight FROM Room r WHERE r.hotel.id = :hotelId AND r.roomType = :roomType", Double.class)
                .setParameter("hotelId", hotelId)
                .setParameter("roomType", roomType)
                .getResultList().stream().findFirst()
                .filter(price -> price > 0)
                .map(BigDecimal::valueOf)
                .orElseThrow(() -> new IllegalArgumentException("This hotel has no price for " + roomType.getDisplayName() + " rooms"));
    }

}
