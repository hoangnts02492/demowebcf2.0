package controller.customer;

import dao.CustomerDao;
import entity.Customer;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet tra cứu điểm tích lũy của khách hàng theo Số điện thoại hoặc Tên/Từ khóa.
 */
@WebServlet("/check-points")
public class CheckPointsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CheckPointsServlet.class.getName());

    private CustomerDao customerDao;

    @Override
    public void init() throws ServletException {
        customerDao = new CustomerDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String phone = request.getParameter("phone");
        String name = request.getParameter("name");
        String query = request.getParameter("query");

        try {
            // Chế độ 1: Tra cứu chính xác theo SĐT (không rơi xuống LIKE tìm gần đúng)
            if (phone != null && !phone.trim().isEmpty() && query == null) {
                Customer customer = customerDao.findByPhone(phone.trim());
                if (customer != null) {
                    out.print("{\"exists\": true, \"name\": \"" + escapeJson(customer.getHoTen())
                            + "\", \"phone\": \"" + escapeJson(customer.getSoDienThoai())
                            + "\", \"points\": " + customer.getDiemTichLuy() + "}");
                } else {
                    out.print("{\"exists\": false, \"points\": 0, \"customers\": []}");
                }
                return;
            }

            // Chế độ 2: Gợi ý danh sách khách hàng theo từ khóa Tên hoặc SĐT (tối đa 5 kết quả)
            String keyword = query != null ? query : name;
            if (keyword == null || keyword.trim().isEmpty()) {
                out.print("{\"exists\": false, \"points\": 0, \"customers\": []}");
                return;
            }

            List<Customer> list = customerDao.searchByNameOrPhone(keyword.trim());
            if (!list.isEmpty()) {
                StringBuilder json = new StringBuilder("{\"exists\": true, \"customers\": [");
                for (int i = 0; i < list.size(); i++) {
                    Customer c = list.get(i);
                    if (i > 0) {
                        json.append(',');
                    }
                    json.append("{\"name\": \"").append(escapeJson(c.getHoTen()))
                        .append("\", \"phone\": \"").append(escapeJson(c.getSoDienThoai()))
                        .append("\", \"points\": ").append(c.getDiemTichLuy()).append('}');
                }
                json.append("]}");
                out.print(json.toString());
            } else {
                out.print("{\"exists\": false, \"points\": 0, \"customers\": []}");
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Lỗi tra cứu điểm tích lũy khách hàng", e);
            out.print("{\"exists\": false, \"points\": 0, \"error\": \"Không thể tra cứu dữ liệu lúc này.\", \"customers\": []}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }

    private static String escapeJson(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '/': sb.append("\\/"); break;
                case '<': sb.append("\\u003c"); break;
                case '>': sb.append("\\u003e"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }
}
