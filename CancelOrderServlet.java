import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/CancelOrderServlet")
public class CancelOrderServlet extends HttpServlet {
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userEmail") == null) {
            response.sendRedirect("login.html");
            return;
        }

        String email = (String) session.getAttribute("userEmail");
        String orderIdStr = request.getParameter("orderId");

        if (orderIdStr != null) {
            try {
                int orderId = Integer.parseInt(orderIdStr);

                Class.forName("com.mysql.cj.jdbc.Driver");
                try (Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "")) {
                    // Check if the order belongs to this user and is still Pending
                    PreparedStatement ps = con
                            .prepareStatement("SELECT status FROM orders WHERE id=? AND user_email=?");
                    ps.setInt(1, orderId);
                    ps.setString(2, email);
                    ResultSet rs = ps.executeQuery();

                    if (rs.next()) {
                        String status = rs.getString("status");
                        if ("Pending".equalsIgnoreCase(status) || "Paid".equalsIgnoreCase(status)) {
                            PreparedStatement updatePs = con
                                    .prepareStatement("UPDATE orders SET status='Cancelled' WHERE id=?");
                            updatePs.setInt(1, orderId);
                            updatePs.executeUpdate();
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        response.sendRedirect("MyOrdersServlet");
    }
}
