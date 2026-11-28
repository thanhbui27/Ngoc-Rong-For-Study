import com.sun.tools.attach.VirtualMachine;

public final class AttachMaintenance {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Usage: AttachMaintenance PID AGENT_JAR");
        VirtualMachine vm = VirtualMachine.attach(args[0]);
        try { vm.loadAgent(args[1]); }
        finally { vm.detach(); }
    }
}
