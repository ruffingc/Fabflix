import org.jasypt.util.password.PasswordEncryptor;
import org.jasypt.util.password.StrongPasswordEncryptor;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EncryptEmployeePasswords {

    public static void main(String[] args) throws Exception {
        // ← adjust these to match your environment
        String loginUser   = "mytestuser";
        String loginPasswd = "My6$Password";
        String loginUrl    = "jdbc:mysql://localhost:3306/moviedb?useSSL=false";
    //
        // load the driver
        Class.forName("com.mysql.cj.jdbc.Driver");

        try (Connection conn = DriverManager.getConnection(loginUrl, loginUser, loginPasswd);
             Statement stmt  = conn.createStatement()) {

            // 1) expand the employees.password column
            String alterSql = "ALTER TABLE employees MODIFY COLUMN password VARCHAR(128)";
            int alterCount = stmt.executeUpdate(alterSql);
            System.out.println("Altering employees table schema completed, " + alterCount + " rows affected");

            // 2) fetch every employee's current password
            String selectSql = "SELECT email, password FROM employees";
            ResultSet rs = stmt.executeQuery(selectSql);

            PasswordEncryptor encryptor = new StrongPasswordEncryptor();
            List<String> updateSqls = new ArrayList<>();

            System.out.println("Encrypting employee passwords (this may take a moment)...");
            while (rs.next()) {
                String email    = rs.getString("email");
                String clearPwd = rs.getString("password");

                // produce a bcrypt+SHA256 hash
                String encPwd = encryptor.encryptPassword(clearPwd);

                // escape any single‐quotes in the hash
                encPwd = encPwd.replace("'", "''");

                updateSqls.add(
                        String.format(
                                "UPDATE employees SET password='%s' WHERE email='%s';",
                                encPwd, email.replace("'", "''")
                        )
                );
            }
            rs.close();

            // 3) execute all the UPDATEs
            System.out.println("Updating employees table with encrypted passwords...");
            int total = 0;
            for (String u : updateSqls) {
                total += stmt.executeUpdate(u);
            }
            System.out.println("Password update completed, " + total + " rows affected");
        }
    }
}
