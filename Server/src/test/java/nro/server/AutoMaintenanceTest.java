package nro.server;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class AutoMaintenanceTest {
    private boolean enabled;
    private boolean running;
    private boolean maintaining;
    private Thread worker;

    @Before public void setup() {
        enabled = AutoMaintenance.AutoMaintenance;
        running = AutoMaintenance.isRunning;
        maintaining = Maintenance.isRuning;
        AutoMaintenance.AutoMaintenance = false;
        AutoMaintenance.isRunning = false;
        Maintenance.isRuning = false;
    }

    @After public void cleanup() throws InterruptedException {
        if (worker != null) {
            worker.interrupt();
            worker.join(2000);
        }
        AutoMaintenance.AutoMaintenance = enabled;
        AutoMaintenance.isRunning = running;
        Maintenance.isRuning = maintaining;
    }

    @Test public void idleSchedulerWaitsAndStopsOnInterrupt() throws InterruptedException {
        worker = new Thread(new AutoMaintenance(), "maintenance-test");
        worker.setDaemon(true);
        worker.start();
        long deadline = System.nanoTime() + 2_000_000_000L;
        while (worker.getState() != Thread.State.TIMED_WAITING && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertEquals("Idle scheduler must sleep instead of spinning", Thread.State.TIMED_WAITING, worker.getState());
        worker.interrupt();
        worker.join(2000);
        assertFalse("Interrupt must stop the scheduler", worker.isAlive());
        assertTrue(worker.isInterrupted());
    }

    @Test public void schedulerExitsWhenMaintenanceHasStarted() throws InterruptedException {
        Maintenance.isRuning = true;
        worker = new Thread(new AutoMaintenance(), "maintenance-test");
        worker.setDaemon(true);
        worker.start();
        worker.join(2000);
        assertFalse(worker.isAlive());
    }
}
