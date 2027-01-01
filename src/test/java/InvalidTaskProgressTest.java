import static org.junit.Assert.assertFalse;
import org.junit.Test;

// Progress below 0 or above 100 is not allowed.
public class InvalidTaskProgressTest {

    @Test
    public void invalidProgressValuesAreRejected() {
        assertFalse(isValidProgress(-1));
        assertFalse(isValidProgress(101));
    }

    private boolean isValidProgress(int progress) {
        return progress >= 0 && progress <= 100;
    }
}
