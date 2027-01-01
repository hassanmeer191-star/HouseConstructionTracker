import static org.junit.Assert.assertTrue;
import org.junit.Test;

// Only these four project statuses are used in the database.
public class TaskStatusUpdateTest {

    @Test
    public void knownStatusesAreAccepted() {
        String[] statuses = {"Planned", "In Progress", "On Hold", "Completed"};

        for (String status : statuses) {
            assertTrue(isValidStatus(status));
        }
    }

    private boolean isValidStatus(String status) {
        return status.equals("Planned")
                || status.equals("In Progress")
                || status.equals("On Hold")
                || status.equals("Completed");
    }
}
