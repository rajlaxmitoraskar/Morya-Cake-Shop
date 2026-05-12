import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.util.*;

@WebServlet("/AdminDashboard")
public class AdminDashboardServlet extends HttpServlet {

        private Connection getConnection() throws Exception {
                Class.forName("com.mysql.cj.jdbc.Driver");
                return DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");
        }

        private void ensureColumnsExist(Connection conn) {
                try {
                        DatabaseMetaData md = conn.getMetaData();
                        // Products Table
                        ResultSet rsCat = md.getColumns(null, null, "products", "category");
                        if (!rsCat.next()) {
                                conn.createStatement().execute(
                                                "ALTER TABLE products ADD COLUMN category VARCHAR(50) DEFAULT 'Classic Favorites'");
                        }
                        ResultSet rsHidden = md.getColumns(null, null, "products", "is_hidden");
                        if (!rsHidden.next()) {
                                conn.createStatement()
                                                .execute("ALTER TABLE products ADD COLUMN is_hidden INT DEFAULT 0");
                        }
                        // Orders Table: location_url
                        ResultSet rsLoc = md.getColumns(null, null, "orders", "location_url");
                        if (!rsLoc.next()) {
                                conn.createStatement().execute("ALTER TABLE orders ADD COLUMN location_url TEXT");
                        }
                        // Order Items Table: weight
                        ResultSet rsWeight = md.getColumns(null, null, "order_items", "weight");
                        if (!rsWeight.next()) {
                                conn.createStatement().execute(
                                                "ALTER TABLE order_items ADD COLUMN weight VARCHAR(20) DEFAULT '0.5kg'");
                        }
                } catch (Exception e) {
                        e.printStackTrace();
                }
        }

        protected void doGet(HttpServletRequest request, HttpServletResponse response)
                        throws ServletException, IOException {

                HttpSession session = request.getSession(false);
                if (session == null || !"true".equals(session.getAttribute("isAdmin"))) {
                        response.sendRedirect("admin_login.html");
                        return;
                }

                response.setContentType("text/html;charset=UTF-8");
                PrintWriter out = response.getWriter();

                String action = request.getParameter("action");
                String idParam = request.getParameter("id");
                String startDate = request.getParameter("startDate");
                String endDate = request.getParameter("endDate");
                String statusFilter = request.getParameter("statusFilter");

                try (Connection conn = getConnection()) {
                        ensureColumnsExist(conn);

                        String selectedTab = "dashboard";
                        if ("orders".equals(action) || (startDate != null && !startDate.isEmpty()))
                                selectedTab = "orders";
                        else if ("cakes".equals(action) || "editCake".equals(action))
                                selectedTab = "cakes";
                        else if ("users".equals(action))
                                selectedTab = "users";
                        else if ("messages".equals(action))
                                selectedTab = "messages";
                        else if ("master".equals(action))
                                selectedTab = "master";

                        // ACTIONS
                        if ("deleteCake".equals(action) && idParam != null) {
                                PreparedStatement ps = conn.prepareStatement("DELETE FROM products WHERE id=?");
                                ps.setInt(1, Integer.parseInt(idParam));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard#cakes");
                                return;
                        }
                        if ("deleteUser".equals(action) && idParam != null) {
                                PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE id=?");
                                ps.setInt(1, Integer.parseInt(idParam));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard#users");
                                return;
                        }
                        if ("deleteMsg".equals(action) && idParam != null) {
                                PreparedStatement ps = conn.prepareStatement("DELETE FROM contact_messages WHERE id=?");
                                ps.setInt(1, Integer.parseInt(idParam));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard#messages");
                                return;
                        }
                        if ("syncMenu".equals(action)) {
                                syncDefaultMenu(conn);
                                response.sendRedirect("AdminDashboard#cakes");
                                return;
                        }
                        if ("toggleVisibility".equals(action) && idParam != null) {
                                PreparedStatement ps = conn.prepareStatement(
                                                "UPDATE products SET is_hidden = 1 - is_hidden WHERE id=?");
                                ps.setInt(1, Integer.parseInt(idParam));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard#cakes");
                                return;
                        }

                        // FETCH EDIT DATA
                        int editId = -1;
                        String editName = "", editCategory = "", editPrice = "", editCost = "", editImg = "";
                        if ("editCake".equals(action) && idParam != null) {
                                editId = Integer.parseInt(idParam);
                                PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE id=?");
                                ps.setInt(1, editId);
                                ResultSet rs = ps.executeQuery();
                                if (rs.next()) {
                                        editName = rs.getString("cake_name");
                                        editCategory = rs.getString("category");
                                        editPrice = String.valueOf(rs.getDouble("price"));
                                        editCost = String.valueOf(rs.getDouble("cost_price"));
                                        editImg = rs.getString("img_url");
                                }
                        }

                        // STATS CALCULATION
                        double totalRevenue = 0, totalCost = 0, totalProfit = 0;
                        int orderCount = 0, userCount = 0, msgCount = 0;

                        ResultSet rsStats = conn.createStatement().executeQuery(
                                        "SELECT SUM(total_amount) FROM orders WHERE LOWER(status) IN ('paid', 'delivered')");
                        if (rsStats.next())
                                totalRevenue = rsStats.getDouble(1);

                        rsStats = conn.createStatement().executeQuery(
                                        "SELECT SUM(cost_price * quantity) FROM order_items oi JOIN orders o ON oi.order_id = o.id WHERE LOWER(o.status) IN ('paid', 'delivered')");
                        if (rsStats.next())
                                totalCost = rsStats.getDouble(1);
                        totalProfit = totalRevenue - totalCost;

                        rsStats = conn.createStatement().executeQuery("SELECT COUNT(*) FROM orders");
                        if (rsStats.next())
                                orderCount = rsStats.getInt(1);
                        rsStats = conn.createStatement().executeQuery("SELECT COUNT(*) FROM users");
                        if (rsStats.next())
                                userCount = rsStats.getInt(1);
                        rsStats = conn.createStatement().executeQuery("SELECT COUNT(*) FROM contact_messages");
                        if (rsStats.next())
                                msgCount = rsStats.getInt(1);

                        int productCount = 0;
                        rsStats = conn.createStatement().executeQuery("SELECT COUNT(*) FROM products");
                        if (rsStats.next())
                                productCount = rsStats.getInt(1);

                        int cancelledCount = 0;
                        rsStats = conn.createStatement().executeQuery("SELECT COUNT(*) FROM orders WHERE LOWER(status) = 'cancelled'");
                        if (rsStats.next())
                                cancelledCount = rsStats.getInt(1);

                        // NEW STATS: Best Seller & Monthly Income
                        String bestSeller = "N/A";
                        int bestSellerQty = 0;
                        ResultSet rsBest = conn.createStatement().executeQuery(
                                        "SELECT product_name, SUM(quantity) as total_qty FROM order_items GROUP BY product_name ORDER BY total_qty DESC LIMIT 1");
                        if (rsBest.next()) {
                                bestSeller = rsBest.getString(1);
                                bestSellerQty = rsBest.getInt(2);
                        }

                        double monthlyIncome = 0;
                        ResultSet rsMonth = conn.createStatement().executeQuery(
                                        "SELECT SUM(total_amount) FROM orders WHERE MONTH(order_date) = MONTH(CURRENT_DATE()) AND YEAR(order_date) = YEAR(CURRENT_DATE()) AND LOWER(status) IN ('paid', 'delivered')");
                        if (rsMonth.next())
                                monthlyIncome = rsMonth.getDouble(1);

                        // CHART DATA: Last 7 Days Revenue (Guarantee all 7 days exist)
                        StringBuilder dailyRev = new StringBuilder();
                        StringBuilder dailyDays = new StringBuilder();
                        java.util.Map<String, Double> chartMap = new java.util.LinkedHashMap<>();
                        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("dd MMM");
                        java.time.LocalDate today = java.time.LocalDate.now();

                        // Initialize last 7 days with 0
                        for (int i = 6; i >= 0; i--) {
                                chartMap.put(today.minusDays(i).format(dtf), 0.0);
                        }

                        ResultSet rsChart = conn.createStatement().executeQuery(
                                        "SELECT DATE_FORMAT(order_date, '%d %b') as day, SUM(total_amount) as total FROM orders WHERE order_date >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) AND LOWER(status) IN ('paid', 'delivered') GROUP BY DATE(order_date) ORDER BY DATE(order_date) ASC");
                        while (rsChart.next()) {
                                chartMap.put(rsChart.getString("day"), rsChart.getDouble("total"));
                        }

                        chartMap.forEach((day, total) -> {
                                if (dailyRev.length() > 0) {
                                        dailyRev.append(",");
                                        dailyDays.append(",");
                                }
                                dailyRev.append(total);
                                dailyDays.append("'").append(day).append("'");
                        });

                        // NOTIFICATIONS: Pending Orders Count
                        int pendingCount = 0;
                        ResultSet rsNotif = conn.createStatement()
                                        .executeQuery("SELECT COUNT(*) FROM orders WHERE LOWER(status) = 'pending'");
                        if (rsNotif.next())
                                pendingCount = rsNotif.getInt(1);

                        // HTML START
                        out.println("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'>");
                        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
                        out.println("<title>Morya Admin Panel</title>");
                        out.println(
                                        "<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;600;700&display=swap' rel='stylesheet'>");
                        out.println(
                                        "<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css'>");
                        out.println("<script src='https://cdn.jsdelivr.net/npm/chart.js'></script>");
                        out.println("<script src='https://cdn.jsdelivr.net/npm/sweetalert2@11'></script>");
                        out.println("<style>");
                        out.println("*{box-sizing:border-box;margin:0;padding:0;}");
                        out.println("body{font-family:'Poppins',sans-serif;background:#f4f6f9;min-height:100vh;margin:0;padding:0;overflow-x:hidden;}");
                        out.println(".sidebar{width:260px;background:linear-gradient(180deg,#2c3e50,#a020f0);color:white;padding:30px 0;position:fixed;top:0;left:0;height:100vh;display:flex;flex-direction:column;z-index:1000;}");
                        out.println(".sidebar h2{text-align:center;font-size:1.4em;margin-bottom:50px;letter-spacing:2px;font-weight:700;padding:0 20px;}");
                        out.println(".sidebar a{padding:15px 30px;display:flex;align-items:center;gap:15px;color:rgba(255,255,255,0.7);text-decoration:none;transition:0.3s;font-weight:500;font-size:0.95em;border-left:4px solid transparent;}");
                        out.println(".sidebar a i{width:20px;text-align:center;font-size:1.1em;}");
                        out.println(".sidebar a:hover, .sidebar a.active{background:rgba(255,255,255,0.1);color:white;border-left:4px solid #ff69b4;}");
                        out.println(".sidebar .logout{margin-top:auto;padding-bottom:20px;}");

                        out.println(".content{margin-left:260px;padding:30px 40px;min-height:100vh;display:flex;flex-direction:column;gap:25px;}");
                        out.println(".header{display:flex;justify-content:space-between;align-items:center;padding-top:10px;}");
                        out.println(".header h1{font-weight:700;color:#2c3e50;font-size:2em;position:relative;}");
                        out.println(".header h1::after{content:'';position:absolute;bottom:-8px;left:0;width:50px;height:4px;background:linear-gradient(to right, #a020f0, #ff69b4);border-radius:2px;}");
                        out.println(".notif-badge{background:#e74c3c;color:white;padding:3px 8px;border-radius:10px;font-size:0.7em;position:absolute;top:10px;right:25px;font-weight:700;}");
                        out.println(".chart-container{background:white;padding:30px;border-radius:20px;box-shadow:0 10px 30px rgba(0,0,0,0.05);margin-top:20px;height:400px;position:relative;}");
                        out.println(
                                        ".stats-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:25px;margin-bottom:40px;}");
                        out.println(
                                        ".stat-card{background:white;padding:25px;border-radius:15px;box-shadow:0 10px 20px rgba(0,0,0,0.05);border-bottom:5px solid #a020f0;}");
                        out.println(".stat-card.revenue{border-color:#27ae60;}");
                        out.println(".stat-card.profit{border-color:#ff69b4;}");
                        out.println(".stat-card h3{font-size:0.9em;color:#888;margin-bottom:10px;text-transform:uppercase;}");
                        out.println(".stat-card .val{font-size:1.8em;font-weight:700;color:#333;}");
                        out.println(".tab-content{display:none;} .tab-content.active{display:block;}");
                        out.println(
                                        ".section{background:white;padding:30px;border-radius:15px;box-shadow:0 10px 20px rgba(0,0,0,0.05);margin-bottom:30px;}");
                        out.println("table{width:100%;border-collapse:collapse;margin-top:20px;}");
                        out.println(
                                        "th{background:#f8f9fa;padding:15px;text-align:left;color:#555;font-weight:600;font-size:0.9em;border-bottom:2px solid #eee;}");
                        out.println("td{padding:15px;border-bottom:1px solid #eee;color:#444;font-size:0.95em;}");
                        out.println(".badge{padding:5px 12px;border-radius:20px;font-size:0.75em;font-weight:600;}");
                        out.println(".badge-paid{background:#e1fadc;color:#27ae60;}");
                        out.println(".badge-pending{background:#fff5e6;color:#f39c12;}");
                        out.println(".badge-delivered{background:#dcf2ff;color:#3498db;}");
                        out.println(".badge-cancelled{background:#fee2e2;color:#dc2626;}");
                        out.println(".badge-category{background:#f0f0ff;color:#a020f0;}");
                        out.println(
                                        ".btn{padding:8px 16px;border-radius:8px;text-decoration:none;font-weight:600;font-size:0.85em;transition:0.3s;display:inline-flex;align-items:center;gap:6px;border:none;cursor:pointer;}");
                        out.println(
                                        ".btn-edit{background:#eff2f7;color:#a020f0;} .btn-edit:hover{background:#a020f0;color:white;}");
                        out.println(".btn-del{background:#fff0f0;color:#e74c3c;} .btn-del:hover{background:#e74c3c;color:white;}");
                        out.println(".btn-view{background:#e8f8f5;color:#1abc9c;} .btn-view:hover{background:#1abc9c;color:white;}");
                        out.println(".btn-hide{background:#fef5e7;color:#f39c12;} .btn-hide:hover{background:#f39c12;color:white;}");
                        out.println(".btn-primary{background:#a020f0;color:white;} .btn-primary:hover{background:#8e44ad;}");
                        out.println(".btn-pink{background:#ff69b4;color:white;} .btn-pink:hover{background:#e05297;}");
                        out.println(
                                        ".inline-form{display:grid;grid-template-columns:1fr 1fr 1fr 1fr 1fr auto;gap:10px;align-items:end;margin-bottom:20px;background:#f8f9fa;padding:20px;border-radius:12px;}");
                        out.println("label{display:block;margin-bottom:5px;font-weight:600;font-size:0.85em;}");
                        out.println("input, select{width:100%;padding:10px;border:1px solid #ddd;border-radius:8px;}");
                        out.println("</style></head><body>");

                        // SIDEBAR
                        out.println("<div class='sidebar'>");
                        out.println("<h2>MORYA CAKES</h2>");
                        out.println(
                                        "<a href='#' class='nav-link "
                                                        + (selectedTab.equals("dashboard") ? "active" : "")
                                                        + "' data-target='dashboard'><i class='fas fa-chart-line'></i> Dashboard</a>");
                        out.println(
                                        "<a href='AdminDashboard?action=cakes' class='nav-link "
                                                        + (selectedTab.equals("cakes") ? "active" : "")
                                                        + "' data-target='cakes'><i class='fas fa-birthday-cake'></i> Cake Menu</a>");
                        out.println(
                                        "<a href='AdminDashboard?action=orders' class='nav-link "
                                                        + (selectedTab.equals("orders") ? "active" : "")
                                                        + "' data-target='orders' style='position:relative;'><i class='fas fa-shopping-bag'></i> Orders "
                                                        +
                                                        (pendingCount > 0
                                                                        ? "<span class='notif-badge'>" + pendingCount
                                                                                        + "</span>"
                                                                        : "")
                                                        + "</a>");
                        out.println(
                                        "<a href='AdminDashboard?action=users' class='nav-link "
                                                        + (selectedTab.equals("users") ? "active" : "")
                                                        + "' data-target='users'><i class='fas fa-users'></i> Registered Users</a>");
                        out.println(
                                        "<a href='AdminDashboard?action=messages' class='nav-link "
                                                        + (selectedTab.equals("messages") ? "active" : "")
                                                        + "' data-target='messages'><i class='fas fa-comments'></i> Messages</a>");
                        out.println(
                                        "<a href='AdminDashboard?action=master' class='nav-link "
                                                        + (selectedTab.equals("master") ? "active" : "")
                                                        + "' data-target='master' style='background:rgba(255,255,255,0.1);'><i class='fas fa-database'></i> Master Inventory</a>");
                        out.println(
                                        "<div class='logout'><a href='LogoutServlet'><i class='fas fa-sign-out-alt'></i> Logout</a></div>");
                        out.println("</div>");

                        out.println("<div class='content'>");

                        // TAB: DASHBOARD
                        out.println("<div id='dashboard' class='tab-content "
                                        + (selectedTab.equals("dashboard") ? "active" : "") + "'>");
                        out.println("<div class='header'><h1>Dashboard Overview</h1></div>");
                        out.println("<div class='stats-grid'>"); // Restored stats-grid
                        out.println("<div class='stat-card' style='border-color:#3498db;'><h3>Monthly Income</h3><div class='val'>₹"
                                        + String.format("%.0f", monthlyIncome) + "</div></div>");
                        out.println("<div class='stat-card' style='border-color:#f39c12;'><h3>Top Cake</h3><div class='val'>"
                                        + bestSeller + "</div><div style='font-size:0.8em;color:#888;'>" + bestSellerQty
                                        + " orders</div></div>");
                        out.println("<div class='stat-card revenue'><h3>Revenue</h3><div class='val'>₹"
                                        + String.format("%.0f", totalRevenue) + "</div></div>");
                        out.println("<div class='stat-card profit'><h3>Profit</h3><div class='val'>₹"
                                        + String.format("%.0f", totalProfit) + "</div></div>");
                        out.println("<div class='stat-card'><h3>Users</h3><div class='val'>" + userCount
                                        + "</div></div>");
                        out.println("<div class='stat-card'><h3>All Products</h3><div class='val'>" + productCount
                                        + "</div></div>");
                        out.println("<div class='stat-card' style='border-color:#e74c3c;'><h3>Cancelled</h3><div class='val'>" + cancelledCount
                                        + "</div></div>");
                        out.println("</div>"); // close stats-grid

                        // ADDING THE CHART
                        out.println("<div class='chart-container'>");
                        out.println("<h3 style='margin-bottom:20px;color:#2c3e50;'><i class='fas fa-chart-line'></i> Weekly Sales Trends</h3>");
                        out.println("<canvas id='salesChart' style='height:300px;'></canvas>");
                        out.println("</div>");

                        out.println("</div>"); // close tab-content

                        // TAB: CAKES
                        out.println("<div id='cakes' class='tab-content "
                                        + (selectedTab.equals("cakes") ? "active" : "") + "'>");
                        out.println("<div class='header'><h1>Inventory & Menu Management</h1>");
                        out.println(
                                        "<div style='display:flex; gap:10px;'><a href='#' class='btn btn-pink' onclick=\"confirmRestore()\"><i class='fas fa-sync'></i> Restore All 15 Cakes</a>"
                                                        +
                                                        "<a href='#master' class='btn btn-edit' onclick=\"document.querySelector('[data-target=\\'master\\']').click()\"><i class='fas fa-list'></i> Show Master List</a></div></div>");

                        // Add/Edit Form
                        out.println("<div class='section' id='form-section'>");
                        out.println("<h3>" + (editId > 0 ? "<i class='fas fa-edit'></i> Editing Cake: " + editName : "<i class='fas fa-plus'></i> Add New Cake") + "</h3>");
                        out.println("<form action='AdminDashboard' method='POST' class='inline-form " + (editId > 0 ? "edit-mode" : "") + "'>");
                        if (editId > 0)
                                out.println("<input type='hidden' name='update_id' value='" + editId + "'>");
                        out.println("<div><label>Name</label><input type='text' name='cake_name' value='" + editName
                                        + "' required></div>");
                        
                        // Get current categories from DB
                        List<String> currentCats = new ArrayList<>();
                        try {
                             ResultSet rsC = conn.createStatement().executeQuery("SELECT DISTINCT TRIM(category) FROM products WHERE category IS NOT NULL AND category != ''");
                             while(rsC.next()) currentCats.add(rsC.getString(1).trim());
                        } catch(Exception e){}
                        if(currentCats.isEmpty()){
                            currentCats.add("Signature Creations");
                            currentCats.add("Classic Favorites");
                            currentCats.add("Theme Cakes");
                        }

                        out.println("<div><label>Category</label>");
                        out.println("<input list='category-list' name='category' value='" + editCategory + "' placeholder='Pick or Type New...' required>");
                        out.println("<datalist id='category-list'>");
                        for (String c : currentCats) {
                            out.println("<option value='" + c + "'>");
                        }
                        out.println("</datalist></div>");
                        out.println("<div><label>Sale Price</label><input type='number' name='price' value='"
                                        + editPrice
                                        + "' step='0.01' required></div>");
                        out.println("<div><label>Cost Price</label><input type='number' name='cost_price' value='"
                                        + editCost
                                        + "' step='0.01' required></div>");
                        out.println(
                                        "<div><label>Image URL</label><input type='text' name='img_url' value='"
                                                        + editImg + "'></div>");
                        out.println("<div style='display:flex; gap:5px;'><button type='submit' class='btn " + (editId > 0 ? "btn-pink" : "btn-primary") + "'>"
                                        + (editId > 0 ? "Update" : "Add Cake")
                                        + "</button>");
                        if (editId > 0)
                             out.println("<a href='AdminDashboard?action=cakes' class='btn' style='background:#eee; color:#666;'>Cancel</a>");
                        out.println("</div></form></div>");

                        // List by Category
                        for (String cat : currentCats) {
                                out.println("<div class='section'><h3>" + cat
                                                + "</h3><table><tr><th>Preview</th><th>Name</th><th>Cost</th><th>Price</th><th>Visibility</th><th>Action</th></tr>");
                                PreparedStatement ps = conn
                                                .prepareStatement(
                                                                "SELECT * FROM products WHERE TRIM(category)=? ORDER BY id DESC");
                                ps.setString(1, cat);
                                ResultSet rs = ps.executeQuery();
                                while (rs.next()) {
                                        boolean isHidden = rs.getInt("is_hidden") == 1;
                                        out.println("<tr><td><img src='" + rs.getString("img_url")
                                                        + "' width='40' height='40' style='object-fit:cover;border-radius:4px;'></td><td>"
                                                        + rs.getString("cake_name") + "</td><td>₹"
                                                        + rs.getDouble("cost_price") + "</td><td>₹"
                                                        + rs.getDouble("price") + "</td>");
                                        out.println("<td><span class='badge " + (isHidden ? "btn-del" : "badge-paid")
                                                        + "'>" + (isHidden ? "Hidden" : "Visible")
                                                        + "</span></td><td>");
                                        out.println("<a href='AdminDashboard?action=toggleVisibility&id="
                                                        + rs.getInt("id")
                                                        + "' class='btn " + (isHidden ? "btn-view" : "btn-hide")
                                                        + "' title='" + (isHidden ? "Show" : "Hide")
                                                        + "'><i class='fas "
                                                        + (isHidden ? "fa-eye" : "fa-eye-slash") + "'></i></a> ");
                                        out.println("<a href='AdminDashboard?action=editCake&id=" + rs.getInt("id")
                                                        + "' class='btn btn-edit'><i class='fas fa-edit'></i></a> ");
                                        out.println("<a href='#' class='btn btn-del' onclick=\"confirmDelete('deleteCake', "
                                                        + rs.getInt("id")
                                                        + ")\"><i class='fas fa-trash'></i></a></td></tr>");
                                }
                                out.println("</table></div>");
                        }
                        // Fallback for others
                        out.println(
                                        "<div class='section'><h3>Other / Uncategorized</h3><table><tr><th>Name</th><th>Category</th><th>Action</th></tr>");
                        ResultSet rsO = conn.createStatement().executeQuery(
                                        "SELECT * FROM products WHERE category IS NULL OR TRIM(category) NOT IN ('Signature Creations', 'Classic Favorites', 'Theme Cakes')");
                        while (rsO.next()) {
                                boolean isHidden = rsO.getInt("is_hidden") == 1;
                                out.println("<tr><td>" + rsO.getString("cake_name") + "</td><td>"
                                                + rsO.getString("category")
                                                + "</td><td><span class='badge " + (isHidden ? "btn-del" : "badge-paid")
                                                + "'>" + (isHidden ? "Hidden" : "Visible") + "</span></td>"
                                                + "<td><a href='AdminDashboard?action=toggleVisibility&id="
                                                + rsO.getInt("id")
                                                + "' class='btn " + (isHidden ? "btn-view" : "btn-hide")
                                                + "'><i class='fas " + (isHidden ? "fa-eye" : "fa-eye-slash")
                                                + "'></i></a> "
                                                + "<a href='AdminDashboard?action=editCake&id=" + rsO.getInt("id")
                                                + "' class='btn btn-edit'><i class='fas fa-edit'></i></a></td></tr>");
                        }
                        out.println("</table></div></div>");

                        // TAB: ORDERS
                        out.println("<div id='orders' class='tab-content "
                                        + (selectedTab.equals("orders") ? "active" : "") + "'>");
                        out.println("<div class='header'><h1>Orders Management</h1></div>");

                        // Search Form
                        out.println("<div class='section'>");
                        out.println("<form action='AdminDashboard' method='GET' style='display:flex; gap:15px; align-items:flex-end; margin-bottom:10px;'>");
                        out.println("<input type='hidden' name='action' value='orders'>");
                        out.println("<div style='flex:1;'><label style='font-size:0.8em; color:#666;'>From Date</label><input type='date' name='startDate' value='"
                                        + (startDate != null ? startDate : "")
                                        + "' style='padding:8px; border:1px solid #ddd; border-radius:6px; width:100%'></div>");
                        out.println("<div style='flex:1;'><label style='font-size:0.8em; color:#666;'>To Date</label><input type='date' name='endDate' value='"
                                        + (endDate != null ? endDate : "")
                                        + "' style='padding:8px; border:1px solid #ddd; border-radius:6px; width:100%'></div>");
                        out.println("<div style='flex:1;'><label style='font-size:0.8em; color:#666;'>Status</label><select name='statusFilter' style='padding:8px; border:1px solid #ddd; border-radius:6px; width:100%'>");
                        out.println("<option value=''>All Statuses</option>");
                        String[] allSt = {"Pending", "Paid", "Delivered", "Cancelled"};
                        for(String s : allSt) {
                            out.println("<option value='"+s+"' " + (s.equalsIgnoreCase(statusFilter) ? "selected" : "") + ">"+s+"</option>");
                        }
                        out.println("</select></div>");
                        out.println("<button type='submit' class='btn btn-primary' style='height:40px;'><i class='fas fa-search'></i> Filter Orders</button>");
                        out.println("<a href='AdminDashboard?action=orders' class='btn btn-edit' style='height:40px; display:flex; align-items:center;'><i class='fas fa-times'></i> Reset</a>");
                        out.println("</form>");
                        out.println("</div>");

                        out.println("<div class='section'><table><tr><th>ID</th><th>Order Date</th><th>Customer</th><th>Items (Weight)</th><th>Amount</th><th>Status</th><th>Update</th></tr>");

                        String orderQuery = "SELECT * FROM orders";
                        boolean hasStartDate = startDate != null && !startDate.isEmpty();
                        boolean hasEndDate = endDate != null && !endDate.isEmpty();
                        boolean hasStatus = statusFilter != null && !statusFilter.isEmpty();

                        List<String> conditions = new ArrayList<>();
                        if (hasStartDate) conditions.add("DATE(order_date) >= '" + startDate + "'");
                        if (hasEndDate) conditions.add("DATE(order_date) <= '" + endDate + "'");
                        if (hasStatus) conditions.add("status = '" + statusFilter + "'");

                        if (!conditions.isEmpty()) {
                                orderQuery += " WHERE " + String.join(" AND ", conditions);
                        }
                        orderQuery += " ORDER BY id DESC";

                        ResultSet rsOrder = conn.createStatement().executeQuery(orderQuery);
                        while (rsOrder.next()) {
                                int oid = rsOrder.getInt("id");
                                String st = rsOrder.getString("status");
                                String oDate = rsOrder.getString("order_date");

                                // Fetch items for this order to show weight
                                StringBuilder itemsSummary = new StringBuilder();
                                PreparedStatement psItems = conn.prepareStatement(
                                                "SELECT product_name, quantity, weight FROM order_items WHERE order_id = ?");
                                psItems.setInt(1, oid);
                                ResultSet rsI = psItems.executeQuery();
                                while (rsI.next()) {
                                        itemsSummary.append("<div style='font-size:0.85em; margin-bottom:4px;'>")
                                                        .append("<i class='fas fa-cake' style='color:#ff69b4; font-size:0.8em;'></i> ")
                                                        .append("<b>").append(rsI.getString("product_name"))
                                                        .append("</b> ")
                                                        .append("<span style='color:#888;'>(")
                                                        .append(rsI.getString("weight")).append(")</span> ")
                                                        .append("<span class='badge badge-category'>x")
                                                        .append(rsI.getInt("quantity")).append("</span>")
                                                        .append("</div>");
                                }

                                String locUrl = rsOrder.getString("location_url");
                                String locHtml = (locUrl != null && !locUrl.isEmpty())
                                                ? "<br><a href='" + locUrl
                                                                + "' target='_blank' style='color:#a020f0; text-decoration:none; font-size:0.85em; font-weight:600;'><i class='fas fa-map-marker-alt'></i> View Location</a>"
                                                : "";

                                String billHtml = "<br><a href='GenerateBillServlet?orderId=" + oid
                                                + "' target='_blank' style='color:#27ae60; text-decoration:none; font-size:0.85em; font-weight:600; margin-left:10px;'><i class='fas fa-file-invoice'></i> Generate Bill</a>";

                                out.println("<tr><td>#" + oid + "</td><td><small>" + oDate + "</small></td><td><b>"
                                                + rsOrder.getString("customer_name")
                                                + "</b><br><small style='color:#888;'>" + rsOrder.getString("phone")
                                                + "</small>" + locHtml + billHtml + "</td>");
                                out.println("<td>" + (itemsSummary.length() > 0 ? itemsSummary.toString()
                                                : "No items listed") + "</td>");
                                String badgeClass = "badge-paid";
                                if (st.equalsIgnoreCase("Pending")) badgeClass = "badge-pending";
                                else if (st.equalsIgnoreCase("Delivered")) badgeClass = "badge-delivered";
                                else if (st.equalsIgnoreCase("Cancelled")) badgeClass = "badge-cancelled";

                                out.println("<td>₹" + rsOrder.getDouble("total_amount") + "</td>");
                                out.println("<td><span class='badge " + badgeClass + "'>" + st + "</span></td>");
                                out.println(
                                                "<td><form action='AdminDashboard' method='POST' style='display:flex;gap:5px;'><input type='hidden' name='order_id' value='"
                                                                + oid
                                                                + "'><select name='new_status' style='padding:5px; font-size:0.85em;'>");
                                String[] sts = { "Pending", "Paid", "Delivered", "Cancelled" };
                                for (String s : sts)
                                        out.println("<option value='" + s + "' "
                                                        + (s.equalsIgnoreCase(st) ? "selected" : "") + ">" + s
                                                        + "</option>");
                                out.println(
                                                "</select><button type='submit' class='btn btn-primary' style='padding:5px 10px;'><i class='fas fa-check'></i></button></form></td></tr>");
                        }
                        out.println("</table></div></div>");

                        // TAB: USERS
                        out.println("<div id='users' class='tab-content'>");
                        out.println("<div class='header'><h1>Users</h1></div>");
                        out.println("<div class='section'><table><tr><th>Name</th><th>Email</th><th>Action</th></tr>");
                        ResultSet rsU = conn.createStatement().executeQuery("SELECT * FROM users ORDER BY id DESC");
                        while (rsU.next()) {
                                out.println("<tr><td>" + rsU.getString("username") + "</td><td>"
                                                + rsU.getString("email")
                                                + "</td><td><a href='AdminDashboard?action=deleteUser&id="
                                                + rsU.getInt("id")
                                                + "' class='btn btn-del' onclick=\"confirmDelete('deleteUser', "
                                                + rsU.getInt("id")
                                                + ")\"><i class='fas fa-trash'></i></a></td></tr>");
                        }
                        out.println("</table></div></div>");

                        // TAB: MESSAGES
                        out.println("<div id='messages' class='tab-content'>");
                        out.println("<div class='header'><h1>Messages</h1></div>");
                        out.println(
                                        "<div class='section'><table><tr><th>Name</th><th>Subject</th><th>Message</th><th>Action</th></tr>");
                        ResultSet rsM = conn.createStatement()
                                        .executeQuery("SELECT * FROM contact_messages ORDER BY id DESC");
                        while (rsM.next()) {
                                out.println("<tr><td>" + rsM.getString("name") + "</td><td>" + rsM.getString("subject")
                                                + "</td><td>"
                                                + rsM.getString("message")
                                                + "</td><td><a href='AdminDashboard?action=deleteMsg&id="
                                                + rsM.getInt("id")
                                                + "' class='btn btn-del' onclick=\"confirmDelete('deleteMsg', "
                                                + rsM.getInt("id")
                                                + ")\"><i class='fas fa-trash'></i></a></td></tr>");
                        }
                        out.println("</table></div></div>");

                        // TAB: MASTER INVENTORY (SHOW ALL)
                        out.println("<div id='master' class='tab-content'>");
                        out.println("<div class='header'><h1>Master Inventory List (All Products)</h1></div>");
                        out.println("<div class='section'><p style='margin-bottom:15px; color:#666;'>Database madhye aslele sagle cakes khali dilet. Itha tumhi price badlu shakta.</p>");
                        out.println("<table><tr><th>ID</th><th>Preview</th><th>Name</th><th>Category</th><th>Sale Price</th><th>Visibility</th><th>Action</th></tr>");
                        ResultSet rsAll = conn.createStatement()
                                        .executeQuery("SELECT * FROM products ORDER BY id DESC");
                        while (rsAll.next()) {
                                boolean isHidden = rsAll.getInt("is_hidden") == 1;
                                out.println("<tr><td>#" + rsAll.getInt("id") + "</td>");
                                out.println("<td><img src='" + rsAll.getString("img_url")
                                                + "' width='40' height='40' style='object-fit:cover;border-radius:4px;'></td>");
                                out.println("<td>" + rsAll.getString("cake_name") + "</td>");
                                out.println("<td><span class='badge badge-category'>" + rsAll.getString("category")
                                                + "</span></td>");
                                out.println("<td><b>₹" + rsAll.getDouble("price") + "</b></td>");
                                out.println("<td><span class='badge " + (isHidden ? "btn-del" : "badge-paid") + "'>"
                                                + (isHidden ? "Hidden" : "Visible") + "</span></td>");
                                out.println("<td>");
                                out.println("<a href='AdminDashboard?action=toggleVisibility&id=" + rsAll.getInt("id")
                                                + "' class='btn " + (isHidden ? "btn-view" : "btn-hide")
                                                + "'><i class='fas " + (isHidden ? "fa-eye" : "fa-eye-slash")
                                                + "'></i></a> ");
                                out.println("<a href='AdminDashboard?action=editCake&id=" + rsAll.getInt("id")
                                                + "' class='btn btn-edit'><i class='fas fa-edit'></i></a> ");
                                out.println("<a href='#' class='btn btn-del' onclick=\"confirmDelete('deleteCake', "
                                                + rsAll.getInt("id")
                                                + ")\"><i class='fas fa-trash'></i></a>");
                                out.println("</td></tr>");
                        }
                        out.println("</table></div></div>");

                        out.println("</div>"); // .content

                        out.println("<script>");
                        out.println("document.querySelectorAll('.nav-link').forEach(link => {");
                        out.println("  link.addEventListener('click', function(e) {");
                        out.println("    e.preventDefault();");
                        out.println("    const targetId = this.getAttribute('data-target');");
                        out.println("    document.querySelectorAll('.nav-link').forEach(l => l.classList.remove('active'));");
                        out.println("    this.classList.add('active');");
                        out.println("    document.querySelectorAll('.tab-content').forEach(c => c.classList.remove('active'));");
                        out.println("    const targetEl = document.getElementById(targetId);");
                        out.println("    if(targetEl) targetEl.classList.add('active');");
                        out.println("    window.location.hash = targetId;");
                        out.println("  });");
                        out.println("});");
                        out.println("window.onload = function(){");
                        out.println("  console.log('Admin Dashboard Loaded');");
                        out.println("  const urlParams = new URLSearchParams(window.location.search);");
                        out.println("  let h = window.location.hash.substring(1);");
                        out.println("  if(h){ ");
                        out.println("     let t = document.querySelector('[data-target=\"' + h + '\"]');");
                        out.println("     if(t) { console.log('Auto-clicking tab from hash:', h); t.click(); }");
                        out.println("  } else if(urlParams.get('action') === 'editCake') {");
                        out.println("     let t = document.querySelector('[data-target=\"cakes\"]');");
                        out.println("     if(t) t.click();");
                        out.println("     const formSec = document.getElementById('form-section');");
                        out.println("     if(formSec) formSec.scrollIntoView({ behavior: 'smooth' });");
                        out.println("  } else if(urlParams.has('startDate') || urlParams.get('action') === 'orders') {");
                        out.println("     let t = document.querySelector('[data-target=\"orders\"]');");
                        out.println("     if(t) t.click();");
                        out.println("  }");
                        out.println("  if(urlParams.get('msg') === 'updated') {");
                        out.println("      Swal.fire({ icon: 'success', title: 'Updated!', text: 'Changes saved successfully.', timer: 2000, showConfirmButton: false });");
                        out.println("  } else if(urlParams.get('msg') === 'added') {");
                        out.println("      Swal.fire({ icon: 'success', title: 'Added!', text: 'New item added to menu.', timer: 2000, showConfirmButton: false });");
                        out.println("  } else if(urlParams.get('msg') === 'deleted') {");
                        out.println("      Swal.fire({ icon: 'success', title: 'Deleted!', text: 'Item removed successfully.', timer: 2000, showConfirmButton: false });");
                        out.println("  }");
                        out.println("  ");
                        out.println("  // CHART INITIALIZATION");
                        out.println("  const ctx = document.getElementById('salesChart').getContext('2d');");
                        out.println("  if(ctx) {");
                        out.println("    const gradient = ctx.createLinearGradient(0, 0, 0, 300);");
                        out.println("    gradient.addColorStop(0, 'rgba(160, 32, 240, 0.4)');");
                        out.println("    gradient.addColorStop(1, 'rgba(160, 32, 240, 0)');");
                        out.println("    new Chart(ctx, {");
                        out.println("      type: 'line',");
                        out.println("      data: {");
                        out.println("        labels: [" + dailyDays.toString() + "],");
                        out.println("        datasets: [{");
                        out.println("          label: 'Daily Revenue (₹)',");
                        out.println("          data: [" + dailyRev.toString() + "],");
                        out.println("          borderColor: '#a020f0',");
                        out.println("          backgroundColor: gradient,");
                        out.println("          borderWidth: 4,");
                        out.println("          fill: true,");
                        out.println("          tension: 0.3,");
                        out.println("          pointRadius: 5,");
                        out.println("          pointBackgroundColor: '#fff',");
                        out.println("          pointBorderColor: '#a020f0',");
                        out.println("          pointHoverRadius: 8");
                        out.println("        }]");
                        out.println("      },");
                        out.println("      options: {");
                        out.println("        responsive: true,");
                        out.println("        maintainAspectRatio: false,");
                        out.println("        plugins: { legend: { display: false } },");
                        out.println("        scales: {");
                        out.println("          y: { beginAtZero: true, grid: { color: 'rgba(0,0,0,0.05)' } },");
                        out.println("          x: { grid: { display: false }, ticks: { font: { size: 11 } } }");
                        out.println("        }");
                        out.println("      }");
                        out.println("    });");
                        out.println("  }");
                        out.println("};");

                        out.println("function confirmDelete(action, id) {");
                        out.println("  Swal.fire({");
                        out.println("    title: 'Are you sure?',");
                        out.println("    text: 'Do you really want to delete this? This action cannot be undone.',");
                        out.println("    icon: 'warning',");
                        out.println("    showCancelButton: true,");
                        out.println("    confirmButtonColor: '#e74c3c',");
                        out.println("    cancelButtonColor: '#888',");
                        out.println("    confirmButtonText: 'Yes, delete it!',");
                        out.println("    width: '320px',");
                        out.println("    padding: '1.25rem'");
                        out.println("  }).then((result) => {");
                        out.println("    if (result.isConfirmed) {");
                        out.println("      window.location.href = 'AdminDashboard?action=' + action + '&id=' + id;");
                        out.println("    }");
                        out.println("  });");
                        out.println("}");

                        out.println("function confirmRestore() {");
                        out.println("  Swal.fire({");
                        out.println("    title: 'Restore Default Menu?',");
                        out.println("    text: 'This will reset the shop to the default 15 items. Continue?',");
                        out.println("    icon: 'info',");
                        out.println("    showCancelButton: true,");
                        out.println("    confirmButtonColor: '#ff69b4',");
                        out.println("    cancelButtonColor: '#888',");
                        out.println("    confirmButtonText: 'Yes, restore all!',");
                        out.println("    width: '320px',");
                        out.println("    padding: '1.25rem'");
                        out.println("  }).then((result) => {");
                        out.println("    if (result.isConfirmed) {");
                        out.println("      window.location.href = 'AdminDashboard?action=syncMenu';");
                        out.println("    }");
                        out.println("  });");
                        out.println("}");
                        out.println("</script></body></html>");

                } catch (Exception e) {
                        e.printStackTrace();
                        out.println("<div style='color:red;'>Database Error: " + e.getMessage() + "</div>");
                }
        }

        protected void doPost(HttpServletRequest request, HttpServletResponse response)
                        throws ServletException, IOException {
                HttpSession session = request.getSession(false);
                if (session == null || !"true".equals(session.getAttribute("isAdmin")))
                        return;
                String cakeName = request.getParameter("cake_name");
                String category = request.getParameter("category");
                String price = request.getParameter("price");
                String costPrice = request.getParameter("cost_price");
                String imgUrl = request.getParameter("img_url");
                String updateId = request.getParameter("update_id");
                String orderId = request.getParameter("order_id");
                String newStatus = request.getParameter("new_status");

                try (Connection conn = getConnection()) {
                        ensureColumnsExist(conn);
                        if (orderId != null) {
                                PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status=? WHERE id=?");
                                ps.setString(1, newStatus);
                                ps.setInt(2, Integer.parseInt(orderId));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard#orders");
                        } else if (updateId != null) {
                                PreparedStatement ps = conn.prepareStatement(
                                                "UPDATE products SET cake_name=?, category=?, price=?, cost_price=?, img_url=? WHERE id=?");
                                ps.setString(1, cakeName);
                                ps.setString(2, category);
                                ps.setDouble(3, Double.parseDouble(price));
                                ps.setDouble(4, Double.parseDouble(costPrice));
                                ps.setString(5, imgUrl);
                                ps.setInt(6, Integer.parseInt(updateId));
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard?msg=updated#cakes");
                        } else if (cakeName != null) {
                                PreparedStatement ps = conn.prepareStatement(
                                                "INSERT INTO products (cake_name, category, price, cost_price, img_url, is_hidden) VALUES (?,?,?,?,?,0)");
                                ps.setString(1, cakeName);
                                ps.setString(2, category);
                                ps.setDouble(3, Double.parseDouble(price));
                                ps.setDouble(4, Double.parseDouble(costPrice));
                                ps.setString(5, imgUrl);
                                ps.executeUpdate();
                                response.sendRedirect("AdminDashboard?msg=added#cakes");
                        }
                } catch (Exception e) {
                        e.printStackTrace();
                }
        }

        private void syncDefaultMenu(Connection conn) throws Exception {
                ensureColumnsExist(conn);
                String[][] cakes = {
                                { "Dark Chocolate", "Signature Creations", "950", "500", "Img/DarkChoko.jpg" },
                                { "Red Velvet", "Signature Creations", "800", "450", "Img/RedVelvet.jpg" },
                                { "Pista Rose Delight", "Signature Creations", "1100", "600", "Img/Pista.jpg" },
                                { "Classic Vanilla", "Classic Favorites", "300", "150", "Img/Vanilla.jpg" },
                                { "Tropical Pineapple", "Classic Favorites", "350", "180", "Img/PineApple.jpg" },
                                { "Black Forest Bliss", "Classic Favorites", "400", "220", "Img/BlackForest.jpg" },
                                { "White Forest", "Classic Favorites", "400", "220", "Img/whiteforest.jpg" },
                                { "Butterscotch", "Classic Favorites", "500", "280", "Img/Butterscotch.jpg" },
                                { "Strawberry", "Classic Favorites", "400", "200", "Img/Strawberrycake.jpg" },
                                { "Jungle", "Theme Cakes", "1000", "500", "Img/animal.png" },
                                { "Barbie", "Theme Cakes", "1000", "500", "Img/Barbie1.jpg" },
                                { "Space", "Theme Cakes", "950", "480", "Img/space.jpg" },
                                { "Mini Mouse", "Theme Cakes", "1000", "500", "Img/mici.jpg" },
                                { "Doraemon", "Theme Cakes", "1200", "600", "Img/Dora.png" },
                                { "Butterfly", "Theme Cakes", "1100", "550", "Img/Butterfly.jpg" }
                };
                // Clean start: Delete default ones to prevent weird duplicates/categories if
                // user wants a full sync
                conn.createStatement().execute("DELETE FROM products WHERE TRIM(cake_name) IN (" +
                                "'Dark Chocolate','Red Velvet','Pista Rose Delight','Classic Vanilla','Tropical Pineapple',"
                                +
                                "'Black Forest Bliss','White Forest','Butterscotch','Strawberry','Jungle','Barbie','Space',"
                                +
                                "'Mini Mouse','Doraemon','Butterfly')");

                for (String[] c : cakes) {
                        PreparedStatement ps = conn.prepareStatement(
                                        "INSERT INTO products (cake_name, category, price, cost_price, img_url, is_hidden) VALUES (?,?,?,?,?,0)");
                        ps.setString(1, c[0]);
                        ps.setString(2, c[1]);
                        ps.setDouble(3, Double.parseDouble(c[2]));
                        ps.setDouble(4, Double.parseDouble(c[3]));
                        ps.setString(5, c[4]);
                        ps.executeUpdate();
                }
        }
}