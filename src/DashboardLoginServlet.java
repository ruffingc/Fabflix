import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jasypt.util.password.StrongPasswordEncryptor;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@WebServlet("/api/dashboard-login")
public class DashboardLoginServlet extends HttpServlet {

    // Create a dataSource which registered in web.xml
    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String gRecaptchaResponse = request.getParameter("g-recaptcha-response");
        System.out.println("gRecaptchaResponse=" + gRecaptchaResponse);

        JsonObject jsonResponse = new JsonObject();

        // Verify reCAPTCHA
        try {
            RecaptchaVerifyUtils.verify(gRecaptchaResponse);
        } catch (Exception e) {
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Invalid Recaptcha Response");
            response.getWriter().write(jsonResponse.toString());
            return;
        }

        try (Connection connection = dataSource.getConnection()) {
            // Get a connection from datasource

            // Prepare statement
            String loginQuery = "SELECT email, password FROM employees WHERE employees.email = ?";
            PreparedStatement loginStatement = connection.prepareStatement(loginQuery);
            loginStatement.setString(1, username);
            ResultSet resultSet = loginStatement.executeQuery();
            boolean incorrectUser = true;
            boolean correctPassword = false;
            // Check if email exists and has correct password
            while (resultSet.next()){
                incorrectUser = false;
                String encryptedPassword = resultSet.getString("password");
                correctPassword = new StrongPasswordEncryptor().checkPassword(password, encryptedPassword);
            }

            System.out.println("Query ran in DashboardLoginServlet");

            // Case that the username does not exist
            if (incorrectUser) {
                jsonResponse.addProperty("status", "fail");
                jsonResponse.addProperty("message", "Email " + username + " does not exist");
            }
            // Case that password is incorrect
            else if (!correctPassword) {
                jsonResponse.addProperty("status", "fail");
                jsonResponse.addProperty("message", "incorrect password");
            }
            // Successful login
            else {
                // set this employee into the session
                request.getSession().setAttribute("employee", new Employee(username));

                jsonResponse.addProperty("status", "success");
                jsonResponse.addProperty("message", "success");
            }
        } catch (SQLException e) {
            request.getServletContext().log("Error: ", e);

            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Error: " + e.getMessage());
        }
        catch (Exception e) {
            request.getServletContext().log("Exception in DashboardLoginServlet", e);
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Failed to connect to database");
        }

        response.getWriter().write(jsonResponse.toString());
    }
}
