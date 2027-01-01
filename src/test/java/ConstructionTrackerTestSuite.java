import org.junit.runner.RunWith;
import org.junit.runners.Suite;

// Runs all construction tracker test classes together.
@RunWith(Suite.class)
@Suite.SuiteClasses({
    ValidTaskProgressTest.class,
    InvalidTaskProgressTest.class,
    TaskStatusUpdateTest.class,
    ConstructionStageStatusTest.class,
    NegativeProjectBudgetTest.class,
    PasswordUtilTest.class
})
public class ConstructionTrackerTestSuite {
}
