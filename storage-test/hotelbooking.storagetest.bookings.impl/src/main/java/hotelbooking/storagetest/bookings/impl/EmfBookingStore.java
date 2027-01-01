package hotelbooking.storagetest.bookings.impl;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.transaction.Status;
import javax.transaction.SystemException;
import javax.transaction.Transaction;
import javax.transaction.TransactionManager;
import java.util.function.Function;

/**
 * Way 1: binds the EntityManagerFactory and handles the transaction itself.
 */
public class EmfBookingStore extends BookingStore {

    private EntityManagerFactory entityManagerFactory;
    private TransactionManager transactionManager;

    public void bindEMF(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public void bindTransactionManager(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    @Override
    <T> T required(Function<EntityManager, T> work) {
        try {
            if (inTransaction()) {
                return withEntityManager(work);
            }
            transactionManager.begin();
            try {
                T result = withEntityManager(work);
                transactionManager.commit();
                return result;
            } finally {
                if (inTransaction()) {
                    transactionManager.rollback();
                }
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    <T> T requiresNew(Function<EntityManager, T> work) {
        try {
            Transaction paused = transactionManager.suspend();
            try {
                return required(work);
            } finally {
                if (paused != null) {
                    transactionManager.resume(paused);
                }
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> T withEntityManager(Function<EntityManager, T> work) {
        // Created inside the transaction, so it joins it
        EntityManager em = entityManagerFactory.createEntityManager();
        try {
            T result = work.apply(em);
            em.flush();
            return result;
        } finally {
            em.close();
        }
    }

    private boolean inTransaction() throws SystemException {
        return transactionManager.getStatus() != Status.STATUS_NO_TRANSACTION;
    }

}
