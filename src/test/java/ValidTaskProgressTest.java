//ConstructionTask
// Tests whether valid task progress (50%) is successfully accepted.
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
public class ValidTaskProgressTest {
@Test
public void testValidTaskProgress() {
ConstructionTask task = new ConstructionTask(
1, 1, "Foundation", "Foundation work",
0, "Not Started",
LocalDate.now(),
LocalDate.now().plusDays(10)
);
boolean result = task.updateProgress(50);
assertTrue(result);
assertEquals(50, task.getProgressPercentage());
}
}