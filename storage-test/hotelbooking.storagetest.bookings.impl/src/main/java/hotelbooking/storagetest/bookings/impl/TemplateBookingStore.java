package hotelbooking.storagetest.bookings.impl;

import org.apache.aries.jpa.template.JpaTemplate;
import org.apache.aries.jpa.template.TransactionType;

import javax.persistence.EntityManager;
import java.util.function.Function;

/**
 * Way 2: binds the JpaTemplate of Karaf, which handles the transaction.
 */
public class TemplateBookingStore extends BookingStore {

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    <T> T required(Function<EntityManager, T> work) {
        return jpaTemplate.txExpr(TransactionType.Required, work::apply);
    }

    @Override
    <T> T requiresNew(Function<EntityManager, T> work) {
        return jpaTemplate.txExpr(TransactionType.RequiresNew, work::apply);
    }

}
