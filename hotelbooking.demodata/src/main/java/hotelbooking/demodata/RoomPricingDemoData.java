package hotelbooking.demodata;

import hotelbooking.model.Hotel;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import org.apache.aries.jpa.template.JpaTemplate;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Demo data for Module 2: the pricing rules of the small hotel. The peak season is in the month after the one in which the
 * data was created. It runs only if this hotel has no pricing rules yet.
 */
public class RoomPricingDemoData {

    private JpaTemplate jpaTemplate;
    private IPricingSettingsService pricingSettingsService;

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void setPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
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
                pricingSettingsService.saveSettings(hotel.getId(), hotel.getHotelManager().getId(), PricingSettingsDTO.builder()
                        .weekendSurchargePercent(new BigDecimal("20"))
                        .longStayDiscountPercent(new BigDecimal("10"))
                        .peakSeasons(List.of(new PeakSeasonDTO("Festival week", nextMonth.atDay(18), nextMonth.atDay(24), new BigDecimal("30"))))
                        .build());
                System.out.println("Demo data: created the pricing rules of " + hotel.getName());
            }
        });
    }

}
