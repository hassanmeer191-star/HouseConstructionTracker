import static org.junit.Assert.assertTrue;
import org.junit.Test;

// Project progress must stay between 0 and 100 percent.
public class ValidTaskProgressTest {

    @Test
    public void validProgressValuesAreAccepted() {
        assertTrue(isValidProgress(0));
        assertTrue(isValidProgress(50));
        assertTrue(isValidProgress(100));
    }

    private boolean isValidProgress(int progress) {
        return progress >= 0 && progress <= 100;
    }
}
