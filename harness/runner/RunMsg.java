import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
public class RunMsg {
    public static void main(String[] args) throws Exception {
        JUnitCore junit = new JUnitCore();
        Class<?>[] classes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) classes[i] = Class.forName(args[i]);
        Result r = junit.run(classes);
        System.out.println("RUN=" + r.getRunCount() + " FAIL=" + r.getFailureCount() + " IGNORE=" + r.getIgnoreCount());
        for (Failure f : r.getFailures()) System.out.println("FAILURE: " + f.getTestHeader() + " :: " + f.getMessage());
    }
}
