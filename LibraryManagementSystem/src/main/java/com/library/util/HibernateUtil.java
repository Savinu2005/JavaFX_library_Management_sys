package com.library.util;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import java.util.Properties;
import java.util.function.Function;

/** Lazy SessionFactory lifecycle; one session and transaction per DAO operation. */
public final class HibernateUtil {
    private static SessionFactory factory;
    private HibernateUtil() {}

    public static synchronized SessionFactory getSessionFactory() {
        if (factory == null || factory.isClosed()) {
            try {
                Properties db = DB.settings();
                String url = db.getProperty("db.url");
                Configuration config = new Configuration().configure();
                config.setProperty("hibernate.connection.url", url);
                config.setProperty("hibernate.connection.username", db.getProperty("db.username"));
                config.setProperty("hibernate.connection.password", db.getProperty("db.password"));
                config.setProperty("hibernate.connection.driver_class",
                        url.startsWith("jdbc:h2:") ? "org.h2.Driver" : "com.mysql.cj.jdbc.Driver");
                factory = config.buildSessionFactory();
            } catch (Exception ex) {
                throw new IllegalStateException("Unable to initialize Hibernate. Check database settings.", ex);
            }
        }
        return factory;
    }

    public static <T> T inTransaction(Function<Session, T> operation) {
        try (Session session = getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                T result = operation.apply(session);
                tx.commit();
                return result;
            } catch (RuntimeException | Error ex) {
                if (tx.isActive()) {
                    try { tx.rollback(); } catch (RuntimeException rollbackError) {
                        ex.addSuppressed(rollbackError);
                    }
                }
                throw ex;
            }
        }
    }

    public static synchronized void shutdown() {
        if (factory != null) {
            factory.close();
            factory = null;
        }
    }
}
