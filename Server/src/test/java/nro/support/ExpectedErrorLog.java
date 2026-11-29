package nro.support;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import static org.junit.Assert.*;

/** Captures only declared fault-injection errors; unexpected errors are printed and fail the test. */
public final class ExpectedErrorLog implements AutoCloseable {
    private final Logger logger = Logger.getLogger(nro.utils.Log.class);
    private final boolean additive = logger.getAdditivity();
    private final List<String> expected;
    private final List<String> observed = new ArrayList<>();
    private final List<String> unexpected = new ArrayList<>();
    private final AppenderSkeleton appender = new AppenderSkeleton() {
        @Override protected void append(LoggingEvent event) {
            String text = event.getRenderedMessage() + Arrays.toString(event.getThrowableStrRep());
            if (event.getLevel().isGreaterOrEqual(Level.ERROR)) {
                boolean matches = expected.stream().anyMatch(token -> text.toLowerCase(java.util.Locale.ROOT)
                        .contains(token.toLowerCase(java.util.Locale.ROOT)));
                if (matches) { observed.add(text); return; }
                unexpected.add(event.getRenderedMessage());
            }
            // Preserve real diagnostics instead of disabling the production logger.
            logger.getParent().callAppenders(event);
        }
        @Override public void close() { }
        @Override public boolean requiresLayout() { return false; }
    };
    public ExpectedErrorLog(String... tokens) {
        expected = Arrays.asList(tokens);
        logger.addAppender(appender);
        logger.setAdditivity(false);
    }
    @Override public void close() {
        logger.removeAppender(appender);
        logger.setAdditivity(additive);
        assertTrue("Unexpected errors: " + unexpected, unexpected.isEmpty());
        for (String token : expected) assertTrue("Expected error was not logged: " + token,
                observed.stream().anyMatch(text -> text.toLowerCase(java.util.Locale.ROOT)
                        .contains(token.toLowerCase(java.util.Locale.ROOT))));
    }
}
