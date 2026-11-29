package dao;

import entity.Customer;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import utils.JpaUtils;

import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lớp DAO thực hiện các thao tác CRUD trên bảng KhachHang (Khách hàng).
 */
public class CustomerDao {

    private static final Logger LOGGER = Logger.getLogger(CustomerDao.class.getName());

    private static String escapeLike(String input) {
        return input.replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
    }

    private static String normalizeVietnamese(String input) {
        if (input == null) {
            return "";
        }
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                         .replaceAll("\\p{M}+", "")
                         .replace('đ', 'd')
                         .replace('Đ', 'd')
                         .toLowerCase(Locale.ROOT)
                         .trim()
                         .replaceAll("\\s+", " ");
    }

    /**
     * Lấy toàn bộ danh sách khách hàng.
     * 
     * @return List<Customer>
     */
    public List<Customer> findAll() {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT c FROM Customer c ORDER BY c.maKhachHang DESC";
            TypedQuery<Customer> query = em.createQuery(jpql, Customer.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Tìm khách hàng theo mã định danh.
     * 
     * @param id Mã khách hàng
     * @return Customer
     */
    public Customer findById(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            return em.find(Customer.class, id);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm khách hàng theo Số điện thoại.
     * 
     * @param phone Số điện thoại
     * @return Customer hoặc null nếu không tìm thấy
     */
    public Customer findByPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return null;
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT c FROM Customer c WHERE c.soDienThoai = :phone";
            TypedQuery<Customer> query = em.createQuery(jpql, Customer.class);
            query.setParameter("phone", phone.trim());
            List<Customer> list = query.getResultList();
            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm danh sách tối đa 5 khách hàng theo Tên hoặc Số điện thoại (Hỗ trợ tìm tiếng Việt không dấu).
     */
    public List<Customer> searchByNameOrPhone(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String trimmed = keyword.trim();
        EntityManager em = JpaUtils.getEntityManager();
        try {
            if (trimmed.matches("^\\d+$")) {
                String jpqlPhone = "SELECT c FROM Customer c WHERE c.soDienThoai LIKE :kw ESCAPE '\\' ORDER BY c.maKhachHang DESC";
                TypedQuery<Customer> phoneQuery = em.createQuery(jpqlPhone, Customer.class);
                phoneQuery.setParameter("kw", "%" + escapeLike(trimmed) + "%");
                phoneQuery.setMaxResults(5);
                return phoneQuery.getResultList();
            }

            // Bước A: Truy vấn trực tiếp có dấu / SĐT
            String jpql = "SELECT c FROM Customer c WHERE LOWER(c.hoTen) LIKE LOWER(:kw) ESCAPE '\\' OR c.soDienThoai LIKE :kw ESCAPE '\\' ORDER BY c.maKhachHang DESC";
            TypedQuery<Customer> query = em.createQuery(jpql, Customer.class);
            query.setParameter("kw", "%" + escapeLike(trimmed) + "%");
            query.setMaxResults(5);
            List<Customer> primary = query.getResultList();

            List<Customer> merged = new ArrayList<>(primary);
            Set<Integer> seenIds = new HashSet<>();
            for (Customer c : primary) {
                seenIds.add(c.getMaKhachHang());
            }

            // Bước B: Fallback không dấu tiếng Việt trên tối đa 500 bản ghi gần nhất
            if (merged.size() < 5) {
                String normKw = normalizeVietnamese(trimmed);
                // shortcut: Vietnamese accent-insensitive fallback capped at 500 recent rows; migrate to PostgreSQL unaccent + indexed column when KhachHang exceeds 500 rows
                List<Customer> recent = em.createQuery("SELECT c FROM Customer c ORDER BY c.maKhachHang DESC", Customer.class)
                                          .setMaxResults(500)
                                          .getResultList();
                for (Customer c : recent) {
                    if (seenIds.contains(c.getMaKhachHang())) {
                        continue;
                    }
                    boolean nameMatches = !normKw.isEmpty() && normalizeVietnamese(c.getHoTen()).contains(normKw);
                    boolean phoneMatches = c.getSoDienThoai() != null && c.getSoDienThoai().contains(trimmed);
                    if (nameMatches || phoneMatches) {
                        merged.add(c);
                        seenIds.add(c.getMaKhachHang());
                        if (merged.size() >= 5) {
                            break;
                        }
                    }
                }
            }
            return merged;
        } finally {
            em.close();
        }
    }

    /**
     * Tìm khách hàng theo Email.
     * 
     * @param email Email khách hàng
     * @return Customer hoặc null nếu không tìm thấy
     */
    public Customer findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT c FROM Customer c WHERE c.email = :email";
            TypedQuery<Customer> query = em.createQuery(jpql, Customer.class);
            query.setParameter("email", email.trim());
            List<Customer> list = query.getResultList();
            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }

    /**
     * Thêm mới một khách hàng.
     * 
     * @param customer Đối tượng khách hàng cần thêm
     * @return Customer đối tượng sau khi lưu
     */
    public Customer create(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Đối tượng khách hàng không được null.");
        }
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(customer);
            tx.commit();
            return customer;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi thêm khách hàng.", e);
            throw new RuntimeException("Lỗi khi thêm khách hàng.", e);
        } finally {
            em.close();
        }
    }

    /**
     * Cập nhật thông tin khách hàng.
     * 
     * @param customer Đối tượng khách hàng chứa thông tin mới
     * @return Customer đối tượng sau khi cập nhật
     */
    public Customer update(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Đối tượng khách hàng không được null.");
        }
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Customer updated = em.merge(customer);
            tx.commit();
            return updated;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi cập nhật khách hàng.", e);
            throw new RuntimeException("Lỗi khi cập nhật khách hàng.", e);
        } finally {
            em.close();
        }
    }

    /**
     * Xóa khách hàng theo mã định danh.
     * 
     * @param id Mã khách hàng cần xóa
     */
    public void delete(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Customer customer = em.find(Customer.class, id);
            if (customer != null) {
                em.remove(customer);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi xóa khách hàng id=" + id, e);
            throw new RuntimeException("Lỗi khi xóa khách hàng.", e);
        } finally {
            em.close();
        }
    }

    /**
     * DTO đại diện cho một dòng trong bảng xếp hạng Khách Hàng Thân Thiết.
     */
    public static final class TopCustomerRow {
        private final int maKhachHang;
        private final String hoTen;
        private final String maskedHoTen;
        private final String soDienThoai;
        private final String maskedSoDienThoai;
        private final String email;
        private final int tongDiemTichLuy;
        private final int periodEarnedPoints;
        private final int diemKhaDung;
        private final long soDonMua;
        private final double tongChiTieu;
        private final Date lanMuaGanNhat;

        public TopCustomerRow(int maKhachHang, String hoTen, String soDienThoai, String email,
                              int tongDiemTichLuy, int periodEarnedPoints, int diemKhaDung,
                              long soDonMua, double tongChiTieu, Date lanMuaGanNhat) {
            this.maKhachHang = maKhachHang;
            this.hoTen = hoTen != null ? hoTen : "";
            this.maskedHoTen = maskName(this.hoTen);
            this.soDienThoai = soDienThoai != null ? soDienThoai : "";
            this.maskedSoDienThoai = maskPhone(this.soDienThoai);
            this.email = email != null ? email : "";
            this.tongDiemTichLuy = tongDiemTichLuy;
            this.periodEarnedPoints = periodEarnedPoints;
            this.diemKhaDung = diemKhaDung;
            this.soDonMua = soDonMua;
            this.tongChiTieu = tongChiTieu;
            this.lanMuaGanNhat = lanMuaGanNhat;
        }

        public int getMaKhachHang() {
            return maKhachHang;
        }

        public String getHoTen() {
            return hoTen;
        }

        public String getMaskedHoTen() {
            return maskedHoTen;
        }

        public String getSoDienThoai() {
            return soDienThoai;
        }

        public String getMaskedSoDienThoai() {
            return maskedSoDienThoai;
        }

        public String getEmail() {
            return email;
        }

        public int getTongDiemTichLuy() {
            return tongDiemTichLuy;
        }

        public int getPeriodEarnedPoints() {
            return periodEarnedPoints;
        }

        public int getDiemKhaDung() {
            return diemKhaDung;
        }

        public long getSoDonMua() {
            return soDonMua;
        }

        public double getTongChiTieu() {
            return tongChiTieu;
        }

        public Date getLanMuaGanNhat() {
            return lanMuaGanNhat;
        }

        private static String maskPhone(String phone) {
            if (phone == null || phone.trim().isEmpty()) {
                return "";
            }
            String cleanPhone = phone.trim();
            int len = cleanPhone.length();
            if (len <= 6) {
                return "*".repeat(len);
            }
            return cleanPhone.substring(0, 3) + "*".repeat(len - 6) + cleanPhone.substring(len - 3);
        }

        private static String maskName(String name) {
            if (name == null || name.trim().isEmpty()) {
                return "";
            }
            String[] words = name.trim().split("\\s+");
            if (words.length == 0) {
                return "";
            }
            if (words.length == 1) {
                String w = words[0];
                if (w.length() <= 1) {
                    return "*";
                }
                return w.charAt(0) + "*".repeat(w.length() - 1);
            }
            if (words.length == 2) {
                return words[0] + " *";
            }
            return words[0] + " * " + words[words.length - 1];
        }
    }

    /**
     * Lấy bảng xếp hạng Khách Hàng Thân Thiết trong 1 truy vấn SQL tổng hợp duy nhất (không N+1).
     *
     * @param startDate Mốc bắt đầu lọc theo NgayTao (inclusive), có thể null
     * @param endDate   Mốc kết thúc lọc theo NgayTao (exclusive), có thể null
     * @param limit     Giới hạn số dòng tối đa (chặn cứng trong [1, 100])
     */
    public List<TopCustomerRow> getTopLoyalCustomers(Date startDate, Date endDate, int limit) {
        int safeLimit = Math.min(Math.max(1, limit), 100);
        boolean isFiltered = (startDate != null || endDate != null);

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT k.MaKhachHang, k.HoTen, k.SoDienThoai, k.Email, ")
           .append("k.TongDiemTichLuy, ")
           .append("COALESCE(SUM(FLOOR(h.TongTien / 10000.0)), 0) AS period_earned_points, ")
           .append("k.DiemTichLuy, ")
           .append("COUNT(h.MaHoaDon) AS so_don_mua, ")
           .append("COALESCE(SUM(h.TongTien), 0) AS tong_chi_tieu, ")
           .append("MAX(h.NgayTao) AS lan_mua_gan_nhat ")
           .append("FROM KhachHang k ")
           .append("LEFT JOIN HoaDon h ON h.MaKhachHang = k.MaKhachHang AND h.TrangThai <> 'DaHuy'");

        if (startDate != null) {
            sql.append(" AND h.NgayTao >= :startDate");
        }
        if (endDate != null) {
            sql.append(" AND h.NgayTao < :endDate");
        }

        sql.append(" GROUP BY k.MaKhachHang, k.HoTen, k.SoDienThoai, k.Email, k.TongDiemTichLuy, k.DiemTichLuy");
        if (isFiltered) {
            sql.append(" HAVING COUNT(h.MaHoaDon) > 0");
            sql.append(" ORDER BY period_earned_points DESC, k.TongDiemTichLuy DESC, tong_chi_tieu DESC, k.MaKhachHang ASC");
        } else {
            sql.append(" HAVING k.TongDiemTichLuy > 0 OR COUNT(h.MaHoaDon) > 0");
            sql.append(" ORDER BY k.TongDiemTichLuy DESC, tong_chi_tieu DESC, k.MaKhachHang ASC");
        }

        EntityManager em = JpaUtils.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql.toString());
            if (startDate != null) {
                query.setParameter("startDate", new Timestamp(startDate.getTime()));
            }
            if (endDate != null) {
                query.setParameter("endDate", new Timestamp(endDate.getTime()));
            }
            query.setMaxResults(safeLimit);

            @SuppressWarnings("unchecked")
            List<Object[]> rows = query.getResultList();
            List<TopCustomerRow> result = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                int maKhachHang = row[0] != null ? ((Number) row[0]).intValue() : 0;
                String hoTen = row[1] != null ? String.valueOf(row[1]) : "";
                String soDienThoai = row[2] != null ? String.valueOf(row[2]) : "";
                String email = row[3] != null ? String.valueOf(row[3]) : "";
                int tongDiemTichLuy = row[4] != null ? ((Number) row[4]).intValue() : 0;
                int periodEarnedPoints = row[5] != null ? ((Number) row[5]).intValue() : 0;
                int diemKhaDung = row[6] != null ? ((Number) row[6]).intValue() : 0;
                long soDonMua = row[7] != null ? ((Number) row[7]).longValue() : 0L;
                double tongChiTieu = row[8] != null ? ((Number) row[8]).doubleValue() : 0.0;
                Date lanMuaGanNhat = toDateSafe(row[9]);

                result.add(new TopCustomerRow(
                        maKhachHang, hoTen, soDienThoai, email,
                        tongDiemTichLuy, periodEarnedPoints, diemKhaDung,
                        soDonMua, tongChiTieu, lanMuaGanNhat
                ));
            }
            return result;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Lỗi khi truy vấn bảng xếp hạng khách hàng thân thiết.", e);
            return Collections.emptyList();
        } finally {
            em.close();
        }
    }

    private static Date toDateSafe(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Date d) {
            return d;
        }
        if (raw instanceof LocalDateTime ldt) {
            return Timestamp.valueOf(ldt);
        }
        if (raw instanceof OffsetDateTime odt) {
            return Date.from(odt.toInstant());
        }
        return null;
    }
}
