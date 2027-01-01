package hotelbooking.storagetest.hotels.impl;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.transaction.Status;
import javax.transaction.SystemException;
import javax.transaction.TransactionManager;
import java.util.function.Function;

/**
 * Way 1: binds the EntityManagerFactory and handles the transaction itself.
 */
public class EmfHotelStore extends HotelStore {

    private EntityManagerFactory entityManagerFactory;
    private TransactionManager transactionManager;

    public void bindEMF(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public void bindTransactionManager(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    @Override
    <T> T mandatory(Function<EntityManager, T> work) {
        if (!inTransaction()) {
            throw new IllegalStateException("There is no running transaction");
        }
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

    @Override
    <T> T required(Function<EntityManager, T> work) {
        if (inTransaction()) {
            return mandatory(work);
        }
        try {
            transactionManager.begin();
            try {
                T result = mandatory(work);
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

    private boolean inTransaction() {
        try {
            return transactionManager.getStatus() != Status.STATUS_NO_TRANSACTION;
        } catch (SystemException e) {
            throw new IllegalStateException(e);
        }
    }

}
