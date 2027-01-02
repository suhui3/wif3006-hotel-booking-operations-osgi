package hotelbooking.rooms.impl;

import hotelbooking.model.Hotel;
import hotelbooking.model.PeakSeason;
import hotelbooking.model.PricingPolicy;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.exception.InvalidPricingException;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

/**
 * Provides the IPricingSettingsService service (UC-07), see META-INF/component.xml.
 */
public class PricingSettingsServiceImpl implements IPricingSettingsService {

    private final PricingSettingsValidator pricingSettingsValidator = new PricingSettingsValidator();

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    public PricingSettingsDTO findSettings(Long hotelId) {
        return jpaTemplate.txExpr(em -> {
            PricingSettingsDTO settings = new PricingSettingsDTO();
            findPolicy(em, hotelId).ifPresent(policy -> {
                settings.setWeekendSurchargePercent(policy.getWeekendSurchargePercent());
                settings.setLongStayMinNights(policy.getLongStayMinNights());
                settings.setLongStayDiscountPercent(policy.getLongStayDiscountPercent());
            });
            settings.setPeakSeasons(new ArrayList<>(em.createQuery("SELECT new hotelbooking.model.dto.PeakSeasonDTO(" +
                            "s.name, s.startDate, s.endDate, s.increasePercent) " +
                            "FROM PeakSeason s WHERE s.hotel.id = :hotelId ORDER BY s.startDate", PeakSeasonDTO.class)
                    .setParameter("hotelId", hotelId)
                    .getResultList()));
            return settings;
        });
    }

    @Override
    public void saveSettings(Long hotelId, Long managerId, PricingSettingsDTO settings) {
        jpaTemplate.tx(em -> {
            // The lock makes a second save wait. Without it, two saves at the same moment would get in each other's way, and one fails.
            HotelQueries.lockHotel(em, hotelId);
            Hotel hotel = HotelQueries.requireHotelOfManager(em, hotelId, managerId);

            Map<String, String> errors = pricingSettingsValidator.validate(settings);
            if (!errors.isEmpty()) {
                throw new InvalidPricingException(errors);
            }

            PricingPolicy policy = findPolicy(em, hotelId).orElseGet(() -> PricingPolicy.builder().hotel(hotel).build());
            policy.setWeekendSurchargePercent(settings.getWeekendSurchargePercent());
            policy.setLongStayDiscountPercent(settings.getLongStayDiscountPercent());
            em.persist(policy);

            em.createQuery("DELETE FROM PeakSeason s WHERE s.hotel.id = :hotelId").setParameter("hotelId", hotelId).executeUpdate();
            for (PeakSeasonDTO season : settings.getPeakSeasons()) {
                em.persist(PeakSeason.builder()
                        .hotel(hotel)
                        .name(season.getName().strip())
                        .startDate(season.getStartDate())
                        .endDate(season.getEndDate())
                        .increasePercent(season.getIncreasePercent())
                        .build());
            }
        });
    }

    private Optional<PricingPolicy> findPolicy(EntityManager em, Long hotelId) {
        return em.createQuery("SELECT p FROM PricingPolicy p WHERE p.hotel.id = :hotelId", PricingPolicy.class)
                .setParameter("hotelId", hotelId)
                .getResultList().stream().findFirst();
    }

}
