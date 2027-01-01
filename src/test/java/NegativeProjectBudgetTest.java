import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

// Project budget must be greater than zero.
public class NegativeProjectBudgetTest {

    @Test
    public void negativeBudgetIsRejected() {
        assertFalse(isValidBudget(-5000));
        assertFalse(isValidBudget(0));
        assertTrue(isValidBudget(7500000));
    }

    private boolean isValidBudget(double budget) {
        return budget > 0;
    }
}
