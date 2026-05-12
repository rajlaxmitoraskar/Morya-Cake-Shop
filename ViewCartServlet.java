import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/ViewCartServlet")
public class ViewCartServlet extends HttpServlet {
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

                try {
                        Class.forName("com.mysql.cj.jdbc.Driver");
                        Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root",
                                        "");

                        PreparedStatement ps = con.prepareStatement("SELECT * FROM cart WHERE user_email=?");
                        ps.setString(1, email);
                        ResultSet rs = ps.executeQuery();

                        out.println("<!DOCTYPE html><html><head><title>My Cart - Morya Cake Shop</title>");
                        out.println("<script src='https://cdn.jsdelivr.net/npm/sweetalert2@11'></script>");
                        out.println(
                                        "<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;600;700&display=swap' rel='stylesheet'>");
                        out.println(
                                        "<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css'>");

                        out.println("<link rel='stylesheet' href='style.css'>");
                        out.println("<style>");
                        out.println("body { font-family: 'Poppins', sans-serif; background: radial-gradient(at 0% 0%, hsla(270,100%,97%,1) 0, transparent 50%), radial-gradient(at 50% 0%, hsla(250,100%,96%,1) 0, transparent 50%), radial-gradient(at 100% 0%, hsla(280,100%,96%,1) 0, transparent 50%); background-color: #f8f6ff; background-attachment: fixed; min-height: 100vh; margin: 0; padding-top: 100px; color: #444; }");
                        out.println(".cart-container { max-width: 1100px; width: 95%; margin: 0 auto 50px; }");

                        // Glassmorphism Header
                        out.println(".page-header { background: white; padding: 30px; border-radius: 25px; box-shadow: 0 15px 35px rgba(0,0,0,0.05); margin-bottom: 30px; display: flex; justify-content: space-between; align-items: center; border-left: 8px solid #a020f0; }");
                        out.println(".page-header h2 { margin: 0; color: #a020f0; font-size: 1.8rem; font-weight: 700; }");

                        // Section Cards
                        out.println(".content-card { background: white; padding: 35px; border-radius: 30px; box-shadow: 0 20px 50px rgba(0,0,0,0.04); margin-bottom: 30px; border: 1px solid rgba(160, 32, 240, 0.05); }");
                        out.println(".section-title { font-size: 1.3rem; color: #a020f0; font-weight: 600; margin-bottom: 25px; display: flex; align-items: center; gap: 12px; }");
                        out.println(".section-title i { background: #f3e8ff; padding: 10px; border-radius: 12px; font-size: 1.1rem; }");

                        // Tables
                        out.println(".modern-table { width: 100%; border-collapse: separate; border-spacing: 0 10px; }");
                        out.println(".modern-table th { padding: 15px; text-align: left; color: #888; font-weight: 500; font-size: 0.9rem; text-transform: uppercase; letter-spacing: 1px; }");
                        out.println(".modern-table td { padding: 20px 15px; background: #fafafa; transition: 0.3s; }");
                        out.println(".modern-table tr td:first-child { border-radius: 15px 0 0 15px; }");
                        out.println(".modern-table tr td:last-child { border-radius: 0 15px 15px 0; }");
                        out.println(".modern-table tr:hover td { background: #f3e8ff; }");

                        // Checkout Box
                        out.println(".checkout-bar { background: #2d232e; color: white; padding: 25px 40px; border-radius: 25px; display: flex; justify-content: space-between; align-items: center; margin-top: 20px; box-shadow: 0 10px 30px rgba(45, 35, 46, 0.2); }");
                        out.println(".total-amount { font-size: 1.5rem; font-weight: 700; color: #ff69b4; }");
                        out.println(".btn-checkout { background: linear-gradient(135deg, #a020f0, #ff69b4); color: white; padding: 12px 35px; border-radius: 50px; text-decoration: none; font-weight: 600; transition: 0.3s; box-shadow: 0 5px 15px rgba(160, 32, 240, 0.3); border: none; cursor: pointer; }");
                        out.println(".btn-checkout:hover { transform: translateY(-3px); box-shadow: 0 8px 20px rgba(160, 32, 240, 0.4); }");

                        // Tracking Form
                        out.println(".track-box { display: flex; gap: 15px; margin-top: 10px; }");
                        out.println(".track-box input { flex: 1; padding: 15px 25px; border-radius: 50px; border: 2px solid #eee; outline: none; transition: 0.3s; font-family: inherit; }");
                        out.println(".track-box input:focus { border-color: #a020f0; }");
                        out.println(".btn-track { background: #a020f0; color: white; border: none; padding: 0 30px; border-radius: 50px; font-weight: 600; cursor: pointer; transition: 0.3s; }");

                        // Badges
                        out.println(".status-badge { padding: 6px 15px; border-radius: 50px; font-size: 0.85rem; font-weight: 600; }");
                        out.println(".badge-paid { background: #dcfce7; color: #166534; }");
                        out.println(".badge-pending { background: #fef9c3; color: #854d0e; }");
                        out.println(".remove-link { color: #ef4444; text-decoration: none; font-weight: 600; font-size: 0.9rem; }");
                        out.println("</style></head><body>");

                        // --- NAVBAR ---
                        out.println("<header>");
                        out.println("<div class='navbar'>");
                        out.println("<div class='logo'><span>M O R Y A</span> Cake Shop</div>");
                        out.println("<nav><ul>");
                        out.println("<li><a href='index.html'>Home</a></li>");
                        out.println("<li><a href='menu.html'>Menu</a></li>");
                        out.println("<li><a href='about.html'>About</a></li>");
                        out.println("<li><a href='contact.html'><i class='fas fa-envelope'></i></a></li>");
                        out.println("<li><a href='ViewCartServlet' class='active'><i class='fas fa-shopping-cart'></i></a></li>");
                        out.println("<li class='desktop-only'><span id='nav-user-area'><a href='LogoutServlet' style='color:#e74c3c;font-weight:600;text-decoration:none;display:flex;align-items:center;padding:5px 15px;border:2px solid #e74c3c;border-radius:20px;transition:0.3s;font-size:0.9em;height:32px;box-sizing:border-box;' onmouseover=\"this.style.backgroundColor='#e74c3c';this.style.color='white'\" onmouseout=\"this.style.backgroundColor='transparent';this.style.color='#e74c3c'\">Logout</a></span></li>");
                        out.println("</ul></nav></div></header>");

                        out.println("<div class='cart-container'>");

                        // --- HEADER ---
                        out.println("<div class='page-header'>");
                        out.println("<h2>Your Shopping Cart</h2>");
                        out.println("<a href='menu.html' style='text-decoration:none; color:#a020f0; font-weight:600;'><i class='fas fa-plus-circle'></i> Add More Items</a>");
                        out.println("</div>");

                        // --- CART SECTION ---
                        out.println("<div class='content-card'>");
                        out.println("<div class='section-title'><i class='fas fa-shopping-bag'></i> Current Selection</div>");
                        out.println("<table class='modern-table'><thead><tr><th>Item Details</th><th>Weight</th><th>Price</th><th>Action</th></tr></thead><tbody>");

                        double total = 0;
                        boolean hasItems = false;
                        while (rs.next()) {
                                hasItems = true;
                                String name = rs.getString("cake_name");
                                int cartId = rs.getInt("cart_id");
                                if (name == null || name.equalsIgnoreCase("null"))
                                        name = "Delicious Morya Cake";
                                double price = rs.getDouble("price");
                                String weight = rs.getString("weight");
                                total += price;
                                out.println("<tr><td><b style='color:#333; font-size:1.05rem;'>" + name + "</b></td>");
                                out.println("<td style='color:#666; font-weight:500;'>"
                                                + (weight != null ? weight : "0.5kg") + "</td>");
                                out.println("<td style='font-weight:600; color:#a020f0;'>₹ " + price + "</td>");
                                out.println("<td><a href='#' class='remove-link' onclick='confirmRemove(" + cartId
                                                + ")'><i class='fas fa-times'></i> Remove</a></td></tr>");
                        }

                        if (!hasItems) {
                                out.println("<tr><td colspan='3' style='text-align:center; padding: 40px; color:#999;'>Your cart is currently empty.</td></tr>");
                        }
                        out.println("</tbody></table>");

                        if (hasItems) {
                                out.println("<div class='checkout-bar'>");
                                out.println("<div><span style='color:#ccc; font-size:0.9rem;'>Payable Amount:</span><br><span class='total-amount'>₹ "
                                                + total + "</span></div>");
                                out.println("<a href='checkout.html?total=" + total
                                                + "' class='btn-checkout'>Secure Checkout <i class='fas fa-lock' style='margin-left:10px; font-size:0.9rem;'></i></a>");
                                out.println("</div>");
                        }
                        out.println("</div>");

                        // --- TRACK & HISTORY ---
                        out.println("<div style='display:grid; grid-template-columns: 1fr 1.5fr; gap:30px;'>");

                        // Quick Track
                        out.println("<div class='content-card' style='margin-bottom:0;'>");
                        out.println("<div class='section-title'><i class='fas fa-map-marker-alt'></i> Track Order</div>");
                        out.println("<p style='font-size:0.9rem; color:#666; margin-bottom:15px;'>Enter your Order ID to check real-time status.</p>");
                        out.println("<form action='order_tracker.html' method='GET' class='track-box'>");
                        out.println("<input type='text' name='orderId' placeholder='e.g. 101' required>");
                        out.println("<button type='submit' class='btn-track'><i class='fas fa-search'></i></button>");
                        out.println("</form></div>");

                        // History
                        out.println("<div class='content-card' style='margin-bottom:0;'>");
                        out.println("<div class='section-title'><i class='fas fa-history'></i> Recent Orders</div>");

                        PreparedStatement psOrders = con.prepareStatement(
                                        "SELECT * FROM orders WHERE user_email=? ORDER BY id DESC LIMIT 5");
                        psOrders.setString(1, email);
                        ResultSet rsOrders = psOrders.executeQuery();

                        out.println("<table class='modern-table' style='margin-top:0;'>");
                        boolean hasOrders = false;
                        while (rsOrders.next()) {
                                hasOrders = true;
                                String status = rsOrders.getString("status");
                                String badgeClass = status.equalsIgnoreCase("Paid") ? "badge-paid" : "badge-pending";
                                int oid = rsOrders.getInt("id");
                                out.println("<tr><td style='padding:12px 15px;'><b>#" + oid + "</b></td>");
                                out.println("<td style='padding:12px 15px; font-weight:600;'>₹ "
                                                + rsOrders.getDouble("total_amount") + "</td>");
                                out.println("<td style='padding:12px 15px;'><span class='status-badge " + badgeClass
                                                + "'>" + status + "</span></td>");
                                out.println("<td style='padding:12px 15px; text-align:right;'><a href='order_tracker.html?orderId="
                                                + oid
                                                + "' style='color:#a020f0; text-decoration:none;'><i class='fas fa-chevron-right'></i></a></td></tr>");
                        }
                        if (!hasOrders) {
                                out.println("<tr><td colspan='4' style='text-align:center; padding: 20px; color:#999;'>No recent orders found.</td></tr>");
                        }
                        out.println("</table></div></div>");

                        out.println("<script>");
                        out.println("function confirmRemove(cartId) {");
                        out.println("  Swal.fire({");
                        out.println("    title: 'Are you sure?',");
                        out.println("    text: 'Do you want to remove this item from your cart?',");
                        out.println("    icon: 'warning',");
                        out.println("    showCancelButton: true,");
                        out.println("    confirmButtonColor: '#a020f0',");
                        out.println("    cancelButtonColor: '#ff69b4',");
                        out.println("    confirmButtonText: 'Yes, remove it!',");
                        out.println("    width: '320px',");
                        out.println("    padding: '1.25rem'");
                        out.println("  }).then((result) => {");
                        out.println("    if (result.isConfirmed) {");
                        out.println("      window.location.href = 'DeleteCartItemServlet?cartId=' + cartId;");
                        out.println("    }");
                        out.println("  });");
                        out.println("}");
                        out.println("</script></body></html>");
                        con.close();
                } catch (Exception e) {
                        out.println("<div style='color:red; text-align:center; padding:20px;'>Error: " + e.getMessage()
                                        + "</div>");
                }
        }
}