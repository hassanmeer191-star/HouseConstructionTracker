import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

// Passwords are stored as BCrypt hashes, never as plain text.
public class PasswordUtilTest {

    @Test
    public void passwordHashingWorks() {
        String hash = PasswordUtil.hashPassword("Test@123");

        assertNotEquals("Test@123", hash);
        assertTrue(PasswordUtil.checkPassword("Test@123", hash));
        assertFalse(PasswordUtil.checkPassword("Wrong@123", hash));
    }
}
