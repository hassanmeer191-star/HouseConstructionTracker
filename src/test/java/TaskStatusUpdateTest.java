//ConstructionTask
// Tests whether a task's status can be updated to "In Progress".
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
public class TaskStatusUpdateTest {
@Test
public void testTaskStatusUpdate() {
ConstructionTask task = new ConstructionTask(
1, 1, "Roof", "Roof construction",
20, "Not Started",
LocalDate.now(),
LocalDate.now().plusDays(10)
);
task.setStatus("In Progress");
assertEquals("In Progress", task.getStatus());
}
}
