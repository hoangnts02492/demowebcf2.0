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

/**
 * Servlet tra cứu điểm tích lũy của khách hàng theo Số điện thoại.
 */
@WebServlet("/check-points")
public class CheckPointsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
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
        if (phone == null || phone.trim().isEmpty()) {
            out.print("{\"exists\": false, \"points\": 0}");
            return;
        }

        try {
            Customer customer = customerDao.findByPhone(phone.trim());
            if (customer != null) {
                String safeName = customer.getHoTen() != null ? customer.getHoTen().replace("\"", "\\\"") : "";
                int points = customer.getDiemTichLuy();
                out.print("{\"exists\": true, \"name\": \"" + safeName + "\", \"points\": " + points + "}");
            } else {
                out.print("{\"exists\": false, \"points\": 0}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            out.print("{\"exists\": false, \"points\": 0, \"error\": \"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
