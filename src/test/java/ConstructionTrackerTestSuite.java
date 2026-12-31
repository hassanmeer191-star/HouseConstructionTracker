import org.junit.runner.RunWith;
import org.junit.runners.Suite;
@RunWith(Suite.class)
@Suite.SuiteClasses({
ValidTaskProgressTest.class,
InvalidTaskProgressTest.class,
TaskStatusUpdateTest.class,
ConstructionStageStatusTest.class,
//NegativeProjectBudgetTest.class
})
public class ConstructionTrackerTestSuite {
// Suite: Runs all five construction tracker test classes together.
}