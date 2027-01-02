package hotelbooking.rooms.impl;

import hotelbooking.model.exception.NotFoundException;
import hotelbooking.rooms.ifce.IHotelManagerService;
import org.apache.aries.jpa.template.JpaTemplate;

import java.util.List;

/**
 * Provides the IHotelManagerService service, see META-INF/component.xml.
 */
public class HotelManagerServiceImpl implements IHotelManagerService {

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    public Long findManagerIdByUserId(Long userId) {
        List<Long> managerIds = jpaTemplate.txExpr(em -> em.createQuery(
                        "SELECT m.id FROM HotelManager m WHERE m.user.id = :userId", Long.class)
                .setParameter("userId", userId)
                .getResultList());
        if (managerIds.isEmpty()) {
            throw new NotFoundException("Hotel manager not found");
        }
        return managerIds.get(0);
    }

}
