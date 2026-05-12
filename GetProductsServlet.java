import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.util.*;

@WebServlet("/GetProductsServlet")
public class GetProductsServlet extends HttpServlet {
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            // Fetch EVERYTHING to debug; we'll filter on frontend if needed
            String query = "SELECT * FROM products ORDER BY id ASC";
            PreparedStatement ps = con.prepareStatement(query);
            ResultSet rs = ps.executeQuery();

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            while (rs.next()) {
                if (!first)
                    json.append(",");
                json.append("{");

                json.append("\"id\":").append(rs.getInt("id")).append(",");

                String name = rs.getString("cake_name");
                String cat = rs.getString("category");
                String img = rs.getString("img_url");

                // Safe JSON construction
                json.append("\"cake_name\":\"").append(name != null ? name.replace("\"", "\\\"") : "Unnamed")
                        .append("\",");
                json.append("\"category\":\"").append(cat != null ? cat.trim().replace("\"", "\\\"") : "Miscellaneous")
                        .append("\",");
                json.append("\"price\":").append(rs.getDouble("price")).append(",");
                json.append("\"img_url\":\"").append(img != null ? img.replace("\"", "\\\"") : "").append("\",");

                // Try to get is_hidden, default to 0 (visible) if column missing
                int isHidden = 0;
                try {
                    isHidden = rs.getInt("is_hidden");
                } catch (Exception e) {
                }
                json.append("\"is_hidden\":").append(isHidden);

                json.append("}");
                first = false;
            }

            // If completely empty, return a signal item
            if (first) {
                json.append("{");
                json.append("\"id\":-1,");
                json.append("\"cake_name\":\"No products found in database\",");
                json.append("\"category\":\"System Message\",");
                json.append("\"price\":0.0,");
                json.append("\"img_url\":\"\",");
                json.append("\"is_hidden\":0");
                json.append("}");
            }

            json.append("]");
            out.print(json.toString());
            con.close();
        } catch (Exception e) {
            response.setStatus(500);
            out.print("[{\"cake_name\":\"Database Error: " + e.getMessage().replace("\"", "'")
                    + "\", \"category\":\"System Message\", \"price\":0, \"img_url\":\"\", \"is_hidden\":0}]");
            e.printStackTrace();
        }
    }
}
