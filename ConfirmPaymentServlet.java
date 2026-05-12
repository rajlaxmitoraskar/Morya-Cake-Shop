import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/ConfirmPaymentServlet")
public class ConfirmPaymentServlet extends HttpServlet {
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String txnId = request.getParameter("transactionId");
        String name = request.getParameter("customerName");
        String phone = request.getParameter("mobile");
        String address = request.getParameter("address");
        String locationUrl = request.getParameter("locationUrl");
        // payMethod = "COD" or "Online"
        String payMethod = request.getParameter("payMethod");
        if (payMethod == null)
            payMethod = "Online"; // fallback for card payment page

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userEmail") == null) {
            response.sendRedirect("login.html");
            return;
        }
        String email = (String) session.getAttribute("userEmail");

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            // 1. Calculate total from cart
            double totalAmount = 0.0;
            PreparedStatement psTotal = con.prepareStatement("SELECT SUM(price) FROM cart WHERE user_email=?");
            psTotal.setString(1, email);
            ResultSet rsTotal = psTotal.executeQuery();
            if (rsTotal.next()) {
                totalAmount = rsTotal.getDouble(1);
            }

            // 2. Set status based on payment method
            String status = "COD".equalsIgnoreCase(payMethod) ? "Pending" : "Paid";
            String paymentMode = "COD".equalsIgnoreCase(payMethod) ? "COD" : "Online";

            // 3. Insert order
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO orders (user_email, customer_name, phone, address, payment_mode, txn_id, total_amount, status, location_url) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, email);
            ps.setString(2, name);
            ps.setString(3, phone);
            ps.setString(4, address);
            ps.setString(5, paymentMode);
            ps.setString(6, txnId != null ? txnId : "");
            ps.setDouble(7, totalAmount);
            ps.setString(8, status);
            ps.setString(9, locationUrl != null ? locationUrl : "");
            ps.executeUpdate();

            ResultSet rsKeys = ps.getGeneratedKeys();
            int orderId = 0;
            if (rsKeys.next()) {
                orderId = rsKeys.getInt(1);
            }

            // 4. Move cart items to order_items (with weight)
            PreparedStatement psItems = con.prepareStatement(
                    "INSERT INTO order_items (order_id, product_name, price, cost_price, quantity, weight) " +
                            "SELECT ?, c.cake_name, c.price, IFNULL(p.cost_price, c.price*0.5), 1, c.weight " +
                            "FROM cart c LEFT JOIN products p ON c.cake_name = p.cake_name WHERE c.user_email=?");
            psItems.setInt(1, orderId);
            psItems.setString(2, email);
            psItems.executeUpdate();

            // 5. Clear cart
            PreparedStatement psDelete = con.prepareStatement("DELETE FROM cart WHERE user_email=?");
            psDelete.setString(1, email);
            psDelete.executeUpdate();

            con.close();

            response.sendRedirect("order_success.html?orderId=" + orderId);

        } catch (Exception e) {
            response.getWriter().println("Error: " + e.getMessage());
        }
    }
}
