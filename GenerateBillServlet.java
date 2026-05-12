import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/GenerateBillServlet")
public class GenerateBillServlet extends HttpServlet {

        protected void doGet(HttpServletRequest request, HttpServletResponse response)
                        throws ServletException, IOException {
                response.setContentType("text/html;charset=UTF-8");
                PrintWriter out = response.getWriter();
                String orderId = request.getParameter("orderId");

                if (orderId == null || orderId.isEmpty()) {
                        out.println("Invalid Order ID");
                        return;
                }

                Connection conn = null;
                try {
                        Class.forName("com.mysql.cj.jdbc.Driver");
                        conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

                        // 1. Fetch Order Details
                        PreparedStatement psOrder = conn.prepareStatement("SELECT * FROM orders WHERE id = ?");
                        psOrder.setInt(1, Integer.parseInt(orderId));
                        ResultSet rsOrder = psOrder.executeQuery();

                        if (rsOrder.next()) {
                                String customerName = rsOrder.getString("customer_name");
                                String phone = rsOrder.getString("phone");
                                String address = rsOrder.getString("address");
                                String orderDate = rsOrder.getString("order_date");
                                double totalAmount = rsOrder.getDouble("total_amount");
                                String paymentMode = rsOrder.getString("payment_mode");
                                String txnId = rsOrder.getString("txn_id");

                                out.println("<!DOCTYPE html>");
                                out.println("<html>");
                                out.println("<head>");
                                out.println("<title>Invoice #" + orderId + " - Morya Cake Shop</title>");
                                out.println("<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css'>");
                                out.println("<script src='https://cdnjs.cloudflare.com/ajax/libs/html2pdf.js/0.10.1/html2pdf.bundle.min.js'></script>");
                                out.println("<style>");
                                out.println(
                                                "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; padding: 30px; background: #f0f0f0; }");
                                out.println(
                                                ".invoice-box { max-width: 800px; margin: auto; padding: 30px; border: 1px solid #eee; box-shadow: 0 0 10px rgba(0, 0, 0, 0.15); font-size: 16px; line-height: 24px; background: #fff; border-radius: 10px; }");
                                out.println(
                                                ".invoice-header { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #a020f0; padding-bottom: 20px; margin-bottom: 20px; }");
                                out.println(".invoice-header h1 { color: #a020f0; margin: 0; }");
                                out.println(".info-section { display: flex; justify-content: space-between; margin-bottom: 30px; }");
                                out.println(".info-box { width: 45%; }");
                                out.println(".items-table { width: 100%; border-collapse: collapse; margin-bottom: 30px; }");
                                out.println(
                                                ".items-table th { background: #f4f0ff; color: #a020f0; padding: 12px; text-align: left; }");
                                out.println(".items-table td { padding: 12px; border-bottom: 1px solid #eee; }");
                                out.println(
                                                ".total-section { text-align: right; font-size: 20px; font-weight: bold; color: #a020f0; }");
                                out.println(".footer { text-align: center; margin-top: 50px; color: #888; font-size: 14px; }");
                                out.println(".print-btn { background: #a020f0; color: #fff; padding: 12px 25px; border: none; border-radius: 8px; cursor: pointer; float: right; margin-bottom: 25px; font-weight: 600; display: flex; align-items: center; gap: 8px; transition: 0.3s; }");
                                out.println(".print-btn:hover { background: #8e1cd8; box-shadow: 0 5px 15px rgba(160,32,240,0.3); }");
                                out.println(
                                                "@media print { .print-btn { display: none; } body { background: #fff; padding: 0; } .invoice-box { box-shadow: none; border: none; } }");
                                out.println("</style>");
                                out.println("</head>");
                                out.println("<body>");

                                out.println("<button class='print-btn' onclick='downloadPDF()' id='btnPdf' style='margin: 20px auto; float:none; display:flex;'>");
                                out.println("<i class='fas fa-file-pdf'></i> Download PDF Bill");
                                out.println("</button>");
                                out.println("<div class='invoice-box' id='invoice-content'>");
                                out.println("<div class='invoice-header'>");
                                out.println("<div><h1>MORYA CAKE SHOP</h1><p>Deliciously Yours!</p></div>");
                                out.println("<div><p><strong>Invoice #</strong> " + orderId
                                                + "</p><p><strong>Date:</strong> "
                                                + orderDate + "</p></div>");
                                out.println("</div>");

                                out.println("<div class='info-section'>");
                                out.println("<div class='info-box'><strong>Bill To:</strong><br>" + customerName
                                                + "<br>" + phone
                                                + "<br>" + address + "</div>");
                                out.println(
                                                "<div class='info-box' style='text-align: right;'><strong>Order Details:</strong><br>Status: Paid<br>Mode: "
                                                                + paymentMode
                                                                + (txnId != null ? "<br>Txn ID: " + txnId : "")
                                                                + "</div>");
                                out.println("</div>");

                                out.println("<table class='items-table'>");
                                out.println("<tr><th>Item Name</th><th>Weight</th><th>Qty</th><th>Price</th><th>Total</th></tr>");

                                // 2. Fetch Order Items
                                PreparedStatement psItems = conn
                                                .prepareStatement("SELECT * FROM order_items WHERE order_id = ?");
                                psItems.setInt(1, Integer.parseInt(orderId));
                                ResultSet rsItems = psItems.executeQuery();

                                while (rsItems.next()) {
                                        String pName = rsItems.getString("product_name");
                                        String weight = rsItems.getString("weight");
                                        int qty = rsItems.getInt("quantity");
                                        double price = rsItems.getDouble("price");
                                        double subTotal = price * qty;
                                        out.println("<tr><td>" + pName + "</td><td>" + weight + "</td><td>" + qty
                                                        + "</td><td>₹" + price
                                                        + "</td><td>₹" + subTotal + "</td></tr>");
                                }

                                out.println("</table>");
                                out.println("<div class='total-section'>Grand Total: ₹" + totalAmount + "</div>");
                                out.println("<div class='footer'>Thank you for ordering with Morya Cake Shop! Visit again.</div>");
                                out.println("</div>");

                                out.println("<script>");
                                out.println("function downloadPDF() {");
                                out.println("  const element = document.getElementById('invoice-content');");
                                out.println("  const opt = {");
                                out.println("    margin: 10,");
                                out.println("    filename: 'Invoice_Morya_" + orderId + ".pdf',");
                                out.println("    image: { type: 'jpeg', quality: 0.98 },");
                                out.println("    html2canvas: { scale: 2 },");
                                out.println("    jsPDF: { unit: 'mm', format: 'a4', orientation: 'portrait' }");
                                out.println("  };");
                                out.println("  html2pdf().from(element).set(opt).save();");
                                out.println("}");
                                out.println("</script>");

                                out.println("</body>");
                                out.println("</html>");

                        } else {
                                out.println("Order not found.");
                        }

                } catch (Exception e) {
                        out.println("Error generating bill: " + e.getMessage());
                        e.printStackTrace();
                } finally {
                        try {
                                if (conn != null)
                                        conn.close();
                        } catch (Exception ex) {
                        }
                }
        }
}
