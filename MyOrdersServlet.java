import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/MyOrdersServlet")
public class MyOrdersServlet extends HttpServlet {
        protected void doGet(HttpServletRequest request, HttpServletResponse response)
                        throws ServletException, IOException {

                response.setContentType("text/html;charset=UTF-8");
                PrintWriter out = response.getWriter();

                HttpSession session = request.getSession(false);
                if (session == null || session.getAttribute("userEmail") == null) {
                        response.sendRedirect("login.html");
                        return;
                }

                String email = (String) session.getAttribute("userEmail");
                String username = (String) session.getAttribute("username");

                out.println("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>");
                out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
                out.println("<title>My Orders - Morya Cake Shop</title>");
                out.println(
                                "<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;600;700&display=swap' rel='stylesheet'>");
                out.println(
                                "<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css'>");
                out.println("<script src='https://cdn.jsdelivr.net/npm/sweetalert2@11'></script>");
                out.println("<style>");
                out.println("* { box-sizing: border-box; margin: 0; padding: 0; }");
                out.println(
                                "body { font-family: 'Poppins', sans-serif; background: linear-gradient(135deg, #fdfcfb 0%, #e2d1f9 100%); min-height: 100vh; padding: 100px 20px 50px; }");
                out.println(
                                "header { background: #fff; box-shadow: 0 2px 10px rgba(0,0,0,0.1); position: fixed; width: 100%; top: 0; left: 0; z-index: 1000; padding: 15px 0; }");
                out.println(
                                ".navbar { max-width: 1200px; margin: 0 auto; display: flex; justify-content: space-between; align-items: center; padding: 0 20px; }");
                out.println(
                                ".logo { font-size: 1.5em; font-weight: 700; color: #333; text-decoration: none; } .logo span { color: #a020f0; }");
                out.println(".container { max-width: 900px; margin: 0 auto; }");
                out.println(
                                ".card { background: white; border-radius: 20px; padding: 30px; box-shadow: 0 10px 30px rgba(0,0,0,0.05); border-top: 6px solid #a020f0; }");
                out.println("h2 { color: #2c3e50; margin-bottom: 25px; display: flex; align-items: center; gap: 15px; }");
                out.println(
                                ".order-item { border: 1px solid #eee; border-radius: 12px; padding: 20px; margin-bottom: 20px; transition: 0.3s; position: relative; }");
                out.println(".order-item:hover { border-color: #a020f0; transform: translateX(5px); }");
                out.println(
                                ".order-header { display: flex; justify-content: space-between; margin-bottom: 15px; padding-bottom: 10px; border-bottom: 1px dashed #eee; }");
                out.println(".order-id { font-weight: 700; color: #a020f0; }");
                out.println(".order-date { font-size: 0.85em; color: #888; }");
                out.println(
                                ".order-status { padding: 4px 12px; border-radius: 20px; font-size: 0.75em; font-weight: 700; text-transform: uppercase; }");
                out.println(".status-paid { background: #e1fadc; color: #27ae60; }");
                out.println(".status-pending { background: #fff5e6; color: #f39c12; }");
                out.println(".status-delivered { background: #dcf2ff; color: #3498db; }");
                out.println(".status-cancelled { background: #fee2e2; color: #dc2626; }");
                out.println(".order-details { display: flex; justify-content: space-between; align-items: center; }");
                out.println(".amount { font-size: 1.25em; font-weight: 700; color: #333; }");
                out.println(
                                ".order-actions { display: flex; gap: 15px; margin-top: 15px; border-top: 1px solid #f8f8f8; padding-top: 10px; }");
                out.println(
                                ".btn-track { color: #a020f0; text-decoration: none; font-weight: 600; font-size: 0.9em; display: flex; align-items: center; gap: 5px; }");
                out.println(
                                ".btn-cancel { color: #dc2626; text-decoration: none; font-weight: 600; font-size: 0.9em; display: flex; align-items: center; gap: 5px; transition: 0.2s; }");
                out.println(".btn-cancel:hover { color: #991b1b; }");
                out.println(".empty-msg { text-align: center; padding: 50px 0; color: #7f8c8d; }");
                out.println(
                                ".back-link { display: inline-block; margin-top: 20px; color: #a020f0; font-weight: 600; text-decoration: none; }");
                out.println("</style></head><body>");

                // Simple Header
                out.println("<header><div class='navbar'>");
                out.println("<a href='index.html' class='logo'><span>M O R Y A</span> Cake Shop</a>");
                out.println(
                                "<nav><a href='menu.html' style='text-decoration:none; color:#333; font-weight:600;'>Return to Shop</a></nav>");
                out.println("</div></header>");

                out.println("<div class='container'>");
                out.println("<div class='card'>");
                out.println("<h2><i class='fas fa-shopping-bag' style='color:#ff69b4;'></i> My Recent Orders</h2>");

                try {
                        Class.forName("com.mysql.cj.jdbc.Driver");
                        Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root",
                                        "");

                        PreparedStatement ps = con
                                        .prepareStatement("SELECT * FROM orders WHERE user_email=? ORDER BY id DESC");
                        ps.setString(1, email);
                        ResultSet rs = ps.executeQuery();

                        boolean found = false;
                        while (rs.next()) {
                                found = true;
                                int id = rs.getInt("id");
                                double amount = rs.getDouble("total_amount");
                                String status = rs.getString("status");
                                Timestamp date = rs.getTimestamp("order_date");
                                String dateStr = (date != null)
                                                ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(date)
                                                : "Recent";

                                String statusClass = "status-pending";
                                if (status.equalsIgnoreCase("Paid"))
                                        statusClass = "status-paid";
                                else if (status.equalsIgnoreCase("Delivered"))
                                        statusClass = "status-delivered";
                                else if (status.equalsIgnoreCase("Cancelled"))
                                        statusClass = "status-cancelled";

                                out.println("<div class='order-item'>");
                                out.println("<div class='order-header'>");
                                out.println("<span class='order-id'>Order #" + id + "</span>");
                                out.println("<span class='order-status " + statusClass + "'>" + status + "</span>");
                                out.println("</div>");
                                out.println("<div class='order-details'>");
                                out.println("<div><p class='order-date'><i class='far fa-calendar-alt'></i> " + dateStr
                                                + "</p>");
                                out.println("<p style='font-size:0.85em; color:#666; margin-top:5px;'>Mode: "
                                                + rs.getString("payment_mode") + "</p></div>");
                                out.println("<div class='amount'>₹" + String.format("%.0f", amount) + "</div>");
                                out.println("</div>");
                                out.println("<div class='order-actions'>");
                                out.println("<a href='order_tracker.html?orderId=" + id
                                                + "' class='btn-track'>Track Order <i class='fas fa-arrow-right'></i></a>");
                                if ("Pending".equalsIgnoreCase(status) || "Paid".equalsIgnoreCase(status)) {
                                        out.println("<a href='#' class='btn-cancel' onclick=\"confirmCancel(" + id
                                                        + ")\"><i class='fas fa-times'></i> Cancel Order</a>");
                                }
                                out.println("</div>");
                                out.println("</div>");
                        }

                        if (!found) {
                                out.println(
                                                "<div class='empty-msg'><i class='fas fa-box-open' style='font-size:3em; margin-bottom:15px; opacity:0.3;'></i><p>Ajun kahi order keli nahiye. <br>Aajach tumcha aavdlata cake order kara!</p></div>");
                        }

                        con.close();
                } catch (Exception e) {
                        out.println("<p style='color:red;'>Something went wrong: " + e.getMessage() + "</p>");
                }

                out.println("<a href='index.html' class='back-link'><i class='fas fa-chevron-left'></i> Back To Home</a>");
                out.println("</div></div>");
                out.println("<script>");
                out.println("function confirmCancel(id) {");
                out.println("  Swal.fire({");
                out.println("    title: 'Are you sure?',");
                out.println("    text: 'Do you want to cancel this order?',");
                out.println("    icon: 'warning',");
                out.println("    showCancelButton: true,");
                out.println("    confirmButtonColor: '#a020f0',");
                out.println("    cancelButtonColor: '#ff69b4',");
                out.println("    confirmButtonText: 'Yes, cancel it!',");
                out.println("    width: '320px',");
                out.println("    padding: '1.25rem'");
                out.println("  }).then((result) => {");
                out.println("    if (result.isConfirmed) {");
                out.println("      window.location.href = 'CancelOrderServlet?orderId=' + id;");
                out.println("    }");
                out.println("  });");
                out.println("}");
                out.println("</script></body></html>");
        }
}
