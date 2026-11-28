import java.lang.instrument.Instrumentation;

/** Run the existing maintenance/save path in the running game before a DB merge. */
public final class MaintenanceAgent {
    public static void agentmain(String args, Instrumentation instrumentation) throws Exception {
        Class<?> maintenance = Class.forName("nro.server.Maintenance", true, ClassLoader.getSystemClassLoader());
        Object instance = maintenance.getMethod("gI").invoke(null);
        maintenance.getMethod("start", int.class).invoke(instance, 5);
    }
}
