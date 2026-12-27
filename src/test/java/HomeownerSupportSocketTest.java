import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class HomeownerSupportSocketTest {

    private static final int DEFAULT_TIMEOUT = 3000;

    private HomeownerSupportServer server;
    private HomeownerSupportClient client;

    @Before
    public void setUp() throws IOException {
        server = new HomeownerSupportServer(
                0,
                homeownerId -> "Projects found: 1 (homeownerId=" + homeownerId + ")"
        );
        server.startInBackground();
        client = new HomeownerSupportClient("localhost", server.getLocalPort());
    }

    @After
    public void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_askFaq_exactPresetQuestion() throws IOException {
        String actual = client.askFaq("Can I see the latest site photos?");
        String expected = "Yes. Open the 'Site Photos' tab and click Refresh to view the latest uploaded photos.";
        assertEquals("exact preset FAQ response", expected, actual);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_askFaq_keywordMatchForBudget() throws IOException {
        String actual = client.askFaq("How much money have I spent so far?");
        String expected = "Remaining budget equals Total Budget minus Amount Spent for each project.";
        assertEquals("keyword FAQ response for budget", expected, actual);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_askFaq_unknownQuestionFallback() throws IOException {
        String actual = client.askFaq("What is the weather tomorrow?");
        String expected = "No instant FAQ match found. Please submit a custom question in the 'Ask Supervisor' tab.";
        assertEquals("fallback response for unknown FAQ", expected, actual);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_requestStatus_returnsLiveSummary() throws IOException {
        String actual = client.requestStatus(2);
        String expected = "Projects found: 1 (homeownerId=2)";
        assertEquals("live status response for homeowner", expected, actual);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_handleCommand_unknownCommandReturnsError() throws IOException {
        String actual = client.sendRequest("PING");
        assertTrue("unknown command should return ERROR prefix", actual.startsWith("ERROR:"));
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_server_handlesMultipleConcurrentClients() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<String> r1 = pool.submit(() -> client.requestStatus(1));
            Future<String> r2 = pool.submit(() -> client.requestStatus(2));
            Future<String> r3 = pool.submit(() -> client.requestStatus(3));

            String combined = r1.get(2, TimeUnit.SECONDS)
                    + "|" + r2.get(2, TimeUnit.SECONDS)
                    + "|" + r3.get(2, TimeUnit.SECONDS);
            String expected = "Projects found: 1 (homeownerId=1)"
                    + "|Projects found: 1 (homeownerId=2)"
                    + "|Projects found: 1 (homeownerId=3)";
            assertEquals("all concurrent client responses", expected, combined);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test(timeout = DEFAULT_TIMEOUT, expected = IllegalArgumentException.class)
    public void test_askFaq_blankQuestionThrows() throws IOException {
        client.askFaq("   ");
    }

    @Test(timeout = DEFAULT_TIMEOUT, expected = IllegalArgumentException.class)
    public void test_requestStatus_nonPositiveIdThrows() throws IOException {
        client.requestStatus(0);
    }

    @Test(timeout = DEFAULT_TIMEOUT, expected = IllegalArgumentException.class)
    public void test_clientConstructor_invalidPortThrows() {
        new HomeownerSupportClient("localhost", 0);
    }

    @Test(timeout = DEFAULT_TIMEOUT, expected = IOException.class)
    public void test_sendRequest_whenServerStoppedThrowsIOException() throws IOException {
        server.stop();
        client.askFaq("Can I see the latest site photos?");
    }
}
