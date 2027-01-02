package hotelbooking.demodata;

import hotelbooking.model.Hotel;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IOutOfOrderService;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import hotelbooking.rooms.ifce.IRoomUnitService;
import org.apache.aries.jpa.template.JpaTemplate;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Demo data for Module 2: the pricing rules and an out-of-order room of the small hotel. All dates are in the month after the
 * one in which the data was created. It runs only if this hotel has no pricing rules yet.
 */
public class RoomPricingDemoData {

    private JpaTemplate jpaTemplate;
    private IPricingSettingsService pricingSettingsService;
    private IRoomUnitService roomUnitService;
    private IOutOfOrderService outOfOrderService;

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void setPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void setOutOfOrderService(IOutOfOrderService outOfOrderService) {
        this.outOfOrderService = outOfOrderService;
    }

    /**
     * Not used here. The reference makes this component start after the accounts and hotels are created.
     */
    public void setAccountsAndHotels(AccountsAndHotelsDemoData accountsAndHotels) {
    }

    public void activate() {
        jpaTemplate.tx(em -> {
            List<Hotel> hotels = em.createQuery("SELECT h FROM Hotel h WHERE h.name = :name " +
                            "AND NOT EXISTS (SELECT p FROM PricingPolicy p WHERE p.hotel = h)", Hotel.class)
                    .setParameter("name", AccountsAndHotelsDemoData.SMALL_HOTEL).getResultList();
            for (Hotel hotel : hotels) {
                YearMonth nextMonth = YearMonth.now().plusMonths(1);
                Long managerId = hotel.getHotelManager().getId();
                pricingSettingsService.saveSettings(hotel.getId(), managerId, PricingSettingsDTO.builder()
                        .weekendSurchargePercent(new BigDecimal("20"))
                        .longStayDiscountPercent(new BigDecimal("10"))
                        .peakSeasons(List.of(new PeakSeasonDTO("Festival week", nextMonth.atDay(18), nextMonth.atDay(24), new BigDecimal("30"))))
                        .build());
                outOfOrderService.blockRoom(hotel.getId(), managerId, findFirstUnitId(hotel.getId(), RoomType.DOUBLE),
                        nextMonth.atDay(9), nextMonth.atDay(13), "Water leak");
                System.out.println("Demo data: created the pricing rules and an out-of-order room of " + hotel.getName());
            }
        });
    }

    private Long findFirstUnitId(Long hotelId, RoomType roomType) {
        return roomUnitService.findUnits(hotelId).stream()
                .filter(unit -> unit.getRoomType() == roomType)
                .map(RoomUnitDTO::getId)
                .findFirst()
                .orElseThrow();
    }

}
