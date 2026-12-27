// Class: ConstructionStage
// Tests whether a construction stage's status can be updated to "Completed".
import org.junit.Test;
import static org.junit.Assert.*;
public class ConstructionStageStatusTest {
@Test
public void testConstructionStageStatus() {
ConstructionStage stage = new ConstructionStage(
1, 1, "Foundation",
"Foundation construction", 1
);
stage.setStatus("Completed");
assertEquals("Completed", stage.getStatus());
}
}
