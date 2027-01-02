import static org.junit.Assert.assertEquals;
import org.junit.Test;

// The User class should store the login details correctly.
// public class ConstructionStageStatusTest {

//     @Test
//     public void userDetailsAreStoredCorrectly() {
//         User user = new User(5, "Hassan", "hassan@test.com", "Supervisor");

//         assertEquals(5, user.getUserId());
//         assertEquals("Hassan", user.getFullName());
//         assertEquals("hassan@test.com", user.getEmail());
//         assertEquals("Supervisor", user.getRole());
//     }
public class ConstructionStageStatusTest {

    @Test
    public void userDetailsAreStoredCorrectly() {
        User user = new User(5, "Abdul Samad", "abdulsamad@test.com", "Supervisor");

        assertEquals(6, user.getUserId());
        assertEquals("Abdul Samad", user.getFullName());
        assertEquals("abdulsamad@test.com", user.getEmail());
        assertEquals("Supervisor", user.getRole());
    }

    
}
