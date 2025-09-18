import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

@WebServlet(name = "PaymentServlet", urlPatterns = "/api/payment")
public class PaymentServlet extends HttpServlet {
    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        PrintWriter out = response.getWriter();
        JsonObject jsonResponse = new JsonObject();

        HttpSession session = request.getSession();
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");

        String firstName = request.getParameter("firstName");
        String lastName = request.getParameter("lastName");
        String ccId = request.getParameter("ccId");
        String expiration = request.getParameter("expiration");

        try (Connection connection = dataSource.getConnection()) {
            String verifyQuery = "SELECT * FROM creditcards WHERE id = ? AND firstName = ? AND lastName = ? AND expiration = ?";
            PreparedStatement verifyStmt = connection.prepareStatement(verifyQuery);
            verifyStmt.setString(1, ccId);
            verifyStmt.setString(2, firstName);
            verifyStmt.setString(3, lastName);
            verifyStmt.setString(4, expiration);

            ResultSet rs = verifyStmt.executeQuery();

            if (!rs.next()) {
                // Invalid card
                jsonResponse.addProperty("status", "fail");
                jsonResponse.addProperty("message", "Invalid credit card information. Please try again.");
                out.write(jsonResponse.toString());
                return;
            }

            // Valid card — insert sales
//            String customerId = (String) session.getAttribute("customerId");
            PreparedStatement customerIdStatement = connection.prepareStatement("SELECT id FROM customers WHERE ccId = ?");
            customerIdStatement.setString(1, ccId);
            ResultSet customeridResultSet = customerIdStatement.executeQuery();
            customeridResultSet.next();
            String customerId = customeridResultSet.getString("id");
            Date date = new Date();
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
            String formattedDate = formatter.format(date);
            customerIdStatement.close();


            String insertSale = "INSERT INTO sales (customerId, movieId, saleDate) VALUES (?, ?, ?)";
            PreparedStatement saleStmt = connection.prepareStatement(insertSale);

            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                String movieId = entry.getKey();
                int quantity = entry.getValue();
                for (int i = 0; i < quantity; i++) {
                    saleStmt.setString(1, customerId);
                    saleStmt.setString(2, movieId);
                    saleStmt.setString(3, formattedDate);
                    saleStmt.addBatch();
                }
            }
            saleStmt.executeBatch();

            session.removeAttribute("cart");

            jsonResponse.addProperty("status", "success");
            jsonResponse.addProperty("message", "Order placed successfully!");

            out.write(jsonResponse.toString());

            rs.close();
            verifyStmt.close();
            saleStmt.close();
        } catch (Exception e) {
            e.printStackTrace();
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Server error, please try again later.");
            out.write(jsonResponse.toString());
        }
    }


}
