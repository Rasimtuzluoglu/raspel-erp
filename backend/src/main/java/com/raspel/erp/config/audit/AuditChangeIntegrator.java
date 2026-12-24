package com.raspel.erp.config.audit;

import org.hibernate.boot.Metadata;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.integrator.spi.Integrator;
import org.hibernate.service.spi.SessionFactoryServiceRegistry;

public class AuditChangeIntegrator implements Integrator {
    private static final AuditChangeListener LISTENER = new AuditChangeListener();

    @Override
    public void integrate(Metadata metadata, SessionFactoryImplementor sessionFactory,
                          SessionFactoryServiceRegistry serviceRegistry) {
        EventListenerRegistry registry = serviceRegistry.getService(EventListenerRegistry.class);
        if (registry == null) return;
        try {
            registry.appendListeners(EventType.POST_INSERT, LISTENER);
            registry.appendListeners(EventType.POST_UPDATE, LISTENER);
            registry.appendListeners(EventType.POST_DELETE, LISTENER);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void disintegrate(SessionFactoryImplementor sessionFactory, SessionFactoryServiceRegistry serviceRegistry) {
    }
}
