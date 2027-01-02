package hotelbooking.rooms.impl;

import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.StayQuoteDTO;
import hotelbooking.model.dto.UpgradeSuggestionDTO;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IPricingService;
import hotelbooking.rooms.ifce.IUpgradeService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Provides the IUpgradeService service (UC-09), see META-INF/component.xml.
 */
public class UpgradeServiceImpl implements IUpgradeService {

    private JpaTemplate jpaTemplate;
    private IAvailabilityService availabilityService;
    private IPricingService pricingService;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public void bindPricingService(IPricingService pricingService) {
        this.pricingService = pricingService;
    }

    @Override
    public Optional<UpgradeSuggestionDTO> suggest(Long hotelId, RoomType requestedType, int quantity,
                                                  LocalDate checkinDate, LocalDate checkoutDate) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Select at least one room");
        }
        // One transaction, so that all checks and prices use the same data
        return jpaTemplate.txExpr(em -> {
            List<RoomType> offeredTypes = findOfferedTypes(em, hotelId);
            if (!offeredTypes.contains(requestedType)) {
                throw new IllegalArgumentException("This hotel has no " + requestedType.getDisplayName() + " rooms");
            }
            if (hasEnoughRooms(hotelId, requestedType, 1, checkinDate, checkoutDate)) {
                throw new IllegalArgumentException(requestedType.getDisplayName() + " rooms are not sold out for these dates");
            }

            return requestedType.nextHigherTypes().stream()
                    .filter(type -> offeredTypes.contains(type) && hasEnoughRooms(hotelId, type, quantity, checkinDate, checkoutDate))
                    .findFirst()
                    .map(upgradeType -> buildSuggestion(hotelId, requestedType, upgradeType, quantity, checkinDate, checkoutDate));
        });
    }

    private UpgradeSuggestionDTO buildSuggestion(Long hotelId, RoomType requestedType, RoomType upgradeType, int quantity,
                                                 LocalDate checkinDate, LocalDate checkoutDate) {
        StayQuoteDTO requested = pricingService.quote(hotelId, checkinDate, checkoutDate,
                List.of(new RoomSelectionDTO(requestedType, quantity)));
        StayQuoteDTO upgrade = pricingService.quote(hotelId, checkinDate, checkoutDate,
                List.of(new RoomSelectionDTO(upgradeType, quantity)));

        return UpgradeSuggestionDTO.builder()
                .requestedType(requestedType)
                .upgradeType(upgradeType)
                .quantity(quantity)
                .requestedPrice(requested.getTotal())
                .upgradePrice(upgrade.getTotal())
                .priceDifference(upgrade.getTotal().subtract(requested.getTotal()))
                .upgradeNightPrices(upgrade.getLines())
                .build();
    }

    // A type without rooms or without a price is not offered
    private List<RoomType> findOfferedTypes(EntityManager em, Long hotelId) {
        return em.createQuery("SELECT r.roomType FROM Room r WHERE r.hotel.id = :hotelId AND r.roomCount > 0 AND r.pricePerNight > 0",
                        RoomType.class)
                .setParameter("hotelId", hotelId)
                .getResultList();
    }

    private boolean hasEnoughRooms(Long hotelId, RoomType roomType, int quantity, LocalDate checkinDate, LocalDate checkoutDate) {
        return availabilityService.availableForStay(hotelId, roomType, checkinDate, checkoutDate) >= quantity;
    }

}
