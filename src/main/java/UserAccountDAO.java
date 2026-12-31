import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Creates user accounts. The plain password given here is
 * BCrypt-hashed automatically before it is stored, so callers
 * never handle hashes themselves.
 */
public class UserAccountDAO {

    public int createUser(String fullName, String email,
            String plainPassword, String role)
            throws SQLException {

        String sql = """
            INSERT INTO users
            (full_name, email, password_hash, role, is_active)
            VALUES (?, ?, ?, ?, TRUE)
            RETURNING user_id
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3,PasswordUtil.hashPassword(plainPassword));
            ps.setString(4, role);

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("user_id");
            }
        }
    }
}
