import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Checks login details from the users table.
public class Retieve_user_info {

    // Login only works for active accounts.
    public User authenticate(String email, String password,
            String selectedRole) throws SQLException {

        String sql = "SELECT user_id, full_name, email, role, password_hash "
                + "FROM users "
                + "WHERE email = ? AND is_active = TRUE";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String savedHash = result.getString("password_hash");
                    String savedRole = result.getString("role");

                    boolean passwordMatches =
                            PasswordUtil.checkPassword(password, savedHash);
                    boolean roleMatches =
                            selectedRole.equalsIgnoreCase(savedRole);

                    if (passwordMatches && roleMatches) {
                        return new User(
                                result.getInt("user_id"),
                                result.getString("full_name"),
                                result.getString("email"),
                                savedRole);
                    }
                }
            }
        }
        return null;
    }

    // True if the email, password and role are correct
    // but admin has deactivated this account.
    // LoginForm uses this to show a clear message.
    public boolean isDeactivated(String email, String password,
            String selectedRole) throws SQLException {

        String sql = "SELECT role, password_hash, is_active "
                + "FROM users WHERE email = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    boolean passwordMatches = PasswordUtil.checkPassword(
                            password, result.getString("password_hash"));
                    boolean roleMatches = selectedRole.equalsIgnoreCase(
                            result.getString("role"));
                    boolean active = result.getBoolean("is_active");

                    if (passwordMatches && roleMatches && !active) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
