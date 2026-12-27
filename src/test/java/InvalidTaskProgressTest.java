//ConstructionTask
// Tests whether invalid task progress (120%) is rejected without changing existing progress.
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
public class InvalidTaskProgressTest {
@Test
public void testInvalidTaskProgress() {
ConstructionTask task = new ConstructionTask(
1, 1, "Foundation", "Foundation work",
40, "In Progress",
LocalDate.now(),
LocalDate.now().plusDays(10)
);
boolean result = task.updateProgress(120);
assertFalse(result);
assertEquals(40, task.getProgressPercentage());
}
}
