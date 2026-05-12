import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/OrderTrackerServlet")
public class OrderTrackerServlet extends HttpServlet {

    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Access-Control-Allow-Origin", "*");
        PrintWriter out = response.getWriter();

        String action = request.getParameter("action");

        // =============================================
        // ACTION 1: Track a specific Order by ID
        // =============================================
        if ("track".equals(action)) {
            String orderIdStr = request.getParameter("orderId");
            if (orderIdStr == null || orderIdStr.trim().isEmpty()) {
                out.println("{\"error\": \"Order ID is required.\"}");
                return;
            }

            int orderId;
            try {
                orderId = Integer.parseInt(orderIdStr.trim());
            } catch (NumberFormatException e) {
                out.println("{\"error\": \"Invalid Order ID format.\"}");
                return;
            }

            try (Connection conn = getConnection()) {
                // Fetch order details
                PreparedStatement ps = conn.prepareStatement("SELECT * FROM orders WHERE id = ?");
                ps.setInt(1, orderId);
                ResultSet rs = ps.executeQuery();

                if (!rs.next()) {
                    out.println("{\"error\": \"Order #" + orderId + " not found. Please check the Order ID.\"}");
                    return;
                }

                StringBuilder json = new StringBuilder("{");
                json.append("\"id\":").append(rs.getInt("id")).append(",");
                json.append("\"customer_name\":\"").append(escapeJson(rs.getString("customer_name"))).append("\",");
                json.append("\"phone\":\"").append(escapeJson(rs.getString("phone"))).append("\",");
                json.append("\"address\":\"").append(escapeJson(rs.getString("address"))).append("\",");
                json.append("\"payment_mode\":\"").append(escapeJson(rs.getString("payment_mode"))).append("\",");
                json.append("\"txn_id\":\"").append(escapeJson(rs.getString("txn_id"))).append("\",");
                json.append("\"status\":\"").append(escapeJson(rs.getString("status"))).append("\",");
                json.append("\"total_amount\":").append(rs.getDouble("total_amount")).append(",");

                Timestamp orderDate = rs.getTimestamp("order_date");
                String dateStr = (orderDate != null) ? orderDate.toString().substring(0, 16) : "N/A";
                json.append("\"order_date\":\"").append(dateStr).append("\",");

                // Fetch order items - products table join karoon img_url pan ghene
                PreparedStatement psItems = conn.prepareStatement(
                        "SELECT oi.product_name, oi.price, oi.quantity, oi.weight, " +
                                "IFNULL(p.img_url, '') AS img_url, IFNULL(p.category, '') AS category " +
                                "FROM order_items oi " +
                                "LEFT JOIN products p ON oi.product_name = p.cake_name " +
                                "WHERE oi.order_id = ?");
                psItems.setInt(1, orderId);
                ResultSet rsItems = psItems.executeQuery();

                json.append("\"items\":[");
                boolean firstItem = true;
                while (rsItems.next()) {
                    if (!firstItem)
                        json.append(",");
                    json.append("{");
                    json.append("\"product_name\":\"").append(escapeJson(rsItems.getString("product_name")))
                            .append("\",");
                    json.append("\"price\":").append(rsItems.getDouble("price")).append(",");
                    json.append("\"quantity\":").append(rsItems.getInt("quantity")).append(",");
                    json.append("\"weight\":\"").append(escapeJson(rsItems.getString("weight"))).append("\",");
                    json.append("\"img_url\":\"").append(escapeJson(rsItems.getString("img_url"))).append("\",");
                    json.append("\"category\":\"").append(escapeJson(rsItems.getString("category"))).append("\"");
                    json.append("}");
                    firstItem = false;
                }
                json.append("]}");

                out.println(json.toString());

            } catch (Exception e) {
                out.println("{\"error\": \"Database error: " + escapeJson(e.getMessage()) + "\"}");
            }
            return;
        }

        // =============================================
        // ACTION 2: Get MY Orders (session-based)
        // =============================================
        if ("myOrders".equals(action)) {
            HttpSession session = request.getSession(false);
            if (session == null || session.getAttribute("userEmail") == null) {
                out.println("{\"error\": \"Not logged in.\"}");
                return;
            }

            String email = (String) session.getAttribute("userEmail");

            try (Connection conn = getConnection()) {
                PreparedStatement ps = conn.prepareStatement(
                        "SELECT id, status, total_amount, order_date FROM orders WHERE user_email = ? ORDER BY id DESC LIMIT 10");
                ps.setString(1, email);
                ResultSet rs = ps.executeQuery();

                StringBuilder json = new StringBuilder("{\"orders\":[");
                boolean first = true;
                while (rs.next()) {
                    if (!first)
                        json.append(",");
                    Timestamp orderDate = rs.getTimestamp("order_date");
                    String dateStr = (orderDate != null) ? orderDate.toString().substring(0, 10) : "N/A";
                    json.append("{");
                    json.append("\"id\":").append(rs.getInt("id")).append(",");
                    json.append("\"status\":\"").append(escapeJson(rs.getString("status"))).append("\",");
                    json.append("\"total_amount\":").append(rs.getDouble("total_amount")).append(",");
                    json.append("\"order_date\":\"").append(dateStr).append("\"");
                    json.append("}");
                    first = false;
                }
                json.append("]}");
                out.println(json.toString());

            } catch (Exception e) {
                out.println("{\"error\": \"Database error: " + escapeJson(e.getMessage()) + "\"}");
            }
            return;
        }

        out.println("{\"error\": \"Unknown action.\"}");
    }

    // Helper: escape special characters for JSON strings
    private String escapeJson(String input) {
        if (input == null)
            return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
