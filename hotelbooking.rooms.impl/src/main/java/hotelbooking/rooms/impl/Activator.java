package hotelbooking.rooms.impl;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;

/**
 * Shows the life cycle of the bundle. The services are published by Declarative Services, not here.
 */
public class Activator implements BundleActivator {

    @Override
    public void start(BundleContext context) {
        System.out.println("Bundle started: " + context.getBundle().getSymbolicName());
    }

    @Override
    public void stop(BundleContext context) {
        System.out.println("Bundle stopped: " + context.getBundle().getSymbolicName());
    }

}
