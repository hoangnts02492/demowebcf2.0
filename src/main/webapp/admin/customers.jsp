<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<!-- Nhúng Header dùng chung -->
<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header trang chuẩn The Cow Coffee -->
    <div class="row mb-4 align-items-end g-3">
        <div class="col-12 col-lg-8">
            <h2 class="page-header-title">Quản Lý Khách Hàng</h2>
            <p class="page-header-subtitle">Theo dõi danh sách thành viên, điểm tích lũy trọn đời (không trừ khi đổi quà), điểm khả dụng và lượt khách vãng lai online.</p>
        </div>
        <div class="col-12 col-lg-4 text-lg-end">
            <a href="${pageContext.request.contextPath}/admin/customers?view=top"
               class="btn btn-brand-primary d-inline-flex align-items-center justify-content-center gap-2"
               style="min-height: 44px;">
                <i class="bi bi-trophy" aria-hidden="true"></i>
                <span>Khách hàng thân thiết</span>
            </a>
        </div>
    </div>

    <!-- Thông báo lỗi nếu có -->
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger alert-dismissible fade show border-0 shadow-sm mb-4" role="alert" style="border-radius: 12px;">
            <i class="bi bi-exclamation-triangle-fill me-2" aria-hidden="true"></i>
            <strong>Không thể tải dữ liệu!</strong> <c:out value="${errorMessage}" />
            <a href="${pageContext.request.contextPath}/admin/customers" class="alert-link ms-2">Thử lại</a>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
    </c:if>

    <!-- Hàng 4 Thẻ KPI -->
    <div class="row g-4 mb-4">
        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Khách Vãng Lai Online</div>
                    <div class="stat-number">${not empty onlineVisitsToday ? onlineVisitsToday : 0} lượt</div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        Tháng này: ${not empty onlineVisitsThisMonth ? onlineVisitsThisMonth : 0} &bull; Tổng: ${not empty onlineVisitsTotal ? onlineVisitsTotal : 0}
                    </small>
                    <small class="text-muted d-block" style="font-size: 0.76rem;">
                        Link /menu không có tableId
                    </small>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-globe2"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Tổng Khách Thành Viên</div>
                    <div class="stat-number">${not empty totalCustomersCount ? totalCustomersCount : (customers != null ? customers.size() : 0)} thành viên</div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        Tài khoản tích điểm tại quán
                    </small>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-people"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Tích Lũy Cao Nhất #1</div>
                    <div class="stat-number"
                         style="font-size: 1.12rem; line-height: 1.3; white-space: normal; overflow-wrap: anywhere; word-break: break-word;">
                        <c:out value="${not empty topLoyalCustomerName ? topLoyalCustomerName : 'Chưa có'}" />
                    </div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        ${not empty topLoyalCustomerPoints ? topLoyalCustomerPoints : 0} điểm tích lũy
                    </small>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-award"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Bảng Xếp Hạng Thân Thiết</div>
                    <a href="${pageContext.request.contextPath}/admin/customers?view=top"
                       class="stretched-link text-decoration-none fw-bold d-inline-flex align-items-center gap-1"
                       style="font-family: 'Outfit', 'Plus Jakarta Sans', sans-serif; font-size: 1.08rem; color: var(--primary-color);">
                        <span>Xem xếp hạng</span>
                        <i class="bi bi-arrow-right" aria-hidden="true"></i>
                    </a>
                    <small class="text-muted d-block mt-1" style="font-size: 0.78rem; line-height: 1.35;">
                        Điểm tích lũy chỉ cộng, không trừ khi đổi ưu đãi
                    </small>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-trophy"></i>
                </div>
            </div>
        </div>
    </div>

    <div class="row g-4">
        <!-- Cột Danh sách khách hàng (Chiếm 8/12 cột trên màn hình lớn) -->
        <div class="col-12 col-lg-8">
            <div class="custom-card mb-0">
                <div class="card-title-container flex-wrap gap-2">
                    <h3 class="custom-card-title">
                        <i class="bi bi-list-task me-2" style="color: var(--accent-bronze);" aria-hidden="true"></i>Danh Sách Khách Hàng
                    </h3>
                    <span class="badge rounded-pill px-3 py-1 fw-semibold"
                          style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                        ${customers != null ? customers.size() : 0} thành viên
                    </span>
                </div>

                <div class="table-responsive">
                    <table class="table custom-table align-middle">
                        <thead>
                            <tr>
                                <th style="width: 60px;">ID</th>
                                <th>Họ Tên &amp; Email</th>
                                <th>Số Điện Thoại</th>
                                <th class="text-center">Điểm Tích Lũy (Không Trừ)</th>
                                <th class="text-center">Điểm Khả Dụng</th>
                                <th class="text-center">Ngày Đăng Ký</th>
                                <th class="text-center">Trạng Thái</th>
                                <th class="text-center" style="width: 100px;">Thao Tác</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="cust" items="${customers}">
                                <%
                                    entity.Customer c = (entity.Customer) pageContext.getAttribute("cust");

                                    // Che giấu số điện thoại an toàn
                                    String maskedPhone = "";
                                    if (c != null && c.getSoDienThoai() != null) {
                                        String phone = c.getSoDienThoai().trim();
                                        int len = phone.length();
                                        if (len > 6) {
                                            maskedPhone = phone.substring(0, 3) + "****" + phone.substring(len - 3);
                                        } else {
                                            maskedPhone = "****";
                                        }
                                    }
                                    pageContext.setAttribute("maskedPhone", maskedPhone);

                                    // Che giấu họ tên an toàn
                                    String maskedName = "";
                                    if (c != null && c.getHoTen() != null) {
                                        String name = c.getHoTen().trim();
                                        String[] words = name.split("\\s+");
                                        if (words.length > 2) {
                                            maskedName = words[0] + " * " + words[words.length - 1];
                                        } else if (words.length == 2) {
                                            maskedName = words[0] + " *";
                                        } else if (words.length == 1) {
                                            maskedName = words[0];
                                        }
                                    }
                                    pageContext.setAttribute("maskedName", maskedName);
                                %>
                                <tr>
                                    <td>
                                        <span class="fw-bold text-secondary">#${cust.maKhachHang}</span>
                                    </td>
                                    <td>
                                        <div class="fw-bold" style="color: var(--text-dark);">
                                            <c:out value="${not empty maskedName ? maskedName : '—'}" />
                                        </div>
                                        <div class="text-muted" style="font-size: 0.85rem;">
                                            <c:out value="${not empty cust.email ? cust.email : 'Chưa cập nhật email'}" />
                                        </div>
                                    </td>
                                    <td>
                                        <span class="fw-semibold text-secondary">
                                            <c:out value="${not empty maskedPhone ? maskedPhone : '—'}" />
                                        </span>
                                    </td>
                                    <td class="text-center">
                                        <span class="badge rounded-pill fw-bold px-3 py-2"
                                              style="font-size: 0.86rem; background-color: rgba(0, 112, 74, 0.12); color: #005a3b; border: 1px solid rgba(0, 112, 74, 0.28);"
                                              title="Tổng điểm tích lũy trọn đời (chỉ cộng, không trừ khi đổi ưu đãi)">
                                            <i class="bi bi-award-fill me-1" aria-hidden="true"></i>${not empty cust.tongDiemTichLuy ? cust.tongDiemTichLuy : 0}
                                        </span>
                                    </td>
                                    <td class="text-center">
                                        <span class="badge rounded-pill fw-semibold px-3 py-2"
                                              style="font-size: 0.85rem; background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);"
                                              title="Điểm khả dụng hiện có để đổi ưu đãi">
                                            <i class="bi bi-star me-1" style="color: var(--accent-bronze);" aria-hidden="true"></i>${not empty cust.diemTichLuy ? cust.diemTichLuy : 0}
                                        </span>
                                    </td>
                                    <td class="text-center text-muted" style="font-size: 0.85rem;">
                                        <c:choose>
                                            <c:when test="${not empty cust.ngayDangKy}">
                                                <fmt:formatDate value="${cust.ngayDangKy}" pattern="dd/MM/yyyy HH:mm"/>
                                            </c:when>
                                            <c:otherwise>—</c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="text-center">
                                        <c:choose>
                                            <c:when test="${cust.trangThai == 'HoatDong'}">
                                                <span class="badge-active"><i class="bi bi-check-circle-fill me-1" aria-hidden="true"></i>Hoạt động</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge-inactive"><i class="bi bi-lock-fill me-1" aria-hidden="true"></i>Ngừng hoạt động</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="text-center">
                                        <div class="d-inline-flex align-items-center justify-content-center gap-1">
                                            <!-- Nút sửa khách hàng -->
                                            <a href="${pageContext.request.contextPath}/admin/customers?action=edit&id=${cust.maKhachHang}"
                                               class="btn btn-sm btn-outline-warning action-btn"
                                               title="Chỉnh sửa"
                                               aria-label="Chỉnh sửa khách hàng <c:out value='${maskedName}' />">
                                                <i class="bi bi-pencil-square" aria-hidden="true"></i>
                                            </a>
                                            <!-- Nút xóa khách hàng (Mở Modal xác nhận 2 bước chống XSS) -->
                                            <button type="button"
                                                    class="btn btn-sm btn-outline-danger action-btn js-delete-customer"
                                                    title="Xóa"
                                                    aria-label="Xóa khách hàng <c:out value='${maskedName}' />"
                                                    data-delete-url="${pageContext.request.contextPath}/admin/customers?action=delete&id=${cust.maKhachHang}"
                                                    data-customer-name="<c:out value='${not empty maskedName ? maskedName : cust.hoTen}' />">
                                                <i class="bi bi-trash" aria-hidden="true"></i>
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty customers}">
                                <tr>
                                    <td colspan="8" class="p-0">
                                        <div class="empty-state-box">
                                            <i class="bi bi-inbox empty-state-icon" aria-hidden="true"></i>
                                            <p class="mb-2 fw-semibold">Chưa có thông tin khách hàng nào trong cơ sở dữ liệu.</p>
                                            <small class="text-muted">Sử dụng biểu mẫu bên cạnh để thêm khách hàng thành viên mới.</small>
                                        </div>
                                    </td>
                                </tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <!-- Cột Form thêm / cập nhật khách hàng -->
        <div class="col-12 col-lg-4">
            <div class="form-card">
                <h3 class="custom-card-title mb-4 border-bottom pb-3">
                    <c:choose>
                        <c:when test="${isEdit}">
                            <i class="bi bi-pencil-square me-2" style="color: var(--accent-bronze);" aria-hidden="true"></i>Cập Nhật Khách Hàng
                        </c:when>
                        <c:otherwise>
                            <i class="bi bi-plus-circle-fill me-2" style="color: var(--primary-color);" aria-hidden="true"></i>Thêm Khách Hàng Mới
                        </c:otherwise>
                    </c:choose>
                </h3>

                <form id="customerCrudForm" action="${pageContext.request.contextPath}/admin/customers" method="post">
                    <!-- Truyền ID và Hành động tương ứng -->
                    <c:choose>
                        <c:when test="${isEdit}">
                            <input type="hidden" name="action" value="update">
                            <input type="hidden" name="id" value="${selectedCustomer.maKhachHang}">
                        </c:when>
                        <c:otherwise>
                            <input type="hidden" name="action" value="insert">
                        </c:otherwise>
                    </c:choose>

                    <!-- Họ và tên -->
                    <div class="mb-3">
                        <label for="hoTen" class="form-label">Họ và tên khách hàng <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="hoTen" name="hoTen"
                               placeholder="Ví dụ: Nguyễn Văn A"
                               value="<c:out value='${selectedCustomer.hoTen}' />" required>
                    </div>

                    <!-- Số điện thoại -->
                    <div class="mb-3">
                        <label for="soDienThoai" class="form-label">Số điện thoại <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="soDienThoai" name="soDienThoai"
                               placeholder="Ví dụ: 0912345678, 0381234567"
                               value="<c:out value='${selectedCustomer.soDienThoai}' />"
                               pattern="(03|05|07|08|09)[0-9]{8}"
                               title="Số điện thoại phải gồm 10 chữ số bắt đầu bằng các đầu số 03, 05, 07, 08 hoặc 09" required>
                    </div>

                    <!-- Email -->
                    <div class="mb-3">
                        <label for="email" class="form-label">Địa chỉ Email</label>
                        <input type="email" class="form-control" id="email" name="email"
                               placeholder="Ví dụ: nva@gmail.com"
                               value="<c:out value='${selectedCustomer.email}' />">
                    </div>

                    <!-- Điểm khả dụng hiện tại -->
                    <div class="mb-3">
                        <label for="diemTichLuy" class="form-label">Điểm khả dụng hiện tại</label>
                        <input type="number" class="form-control" id="diemTichLuy" name="diemTichLuy" min="0"
                               placeholder="Ví dụ: 10"
                               value="${not empty selectedCustomer ? selectedCustomer.diemTichLuy : '0'}">
                        <div class="form-text text-muted" style="font-size: 0.8rem;">
                            Đây là số điểm khách có thể dùng để đổi ưu đãi. <strong>Điểm tích lũy (Không trừ)</strong> dùng để xếp hạng thân thiết và không bị giảm khi đổi quà.
                        </div>
                    </div>

                    <!-- Trạng thái tài khoản -->
                    <div class="mb-3">
                        <label for="trangThai" class="form-label">Trạng thái hoạt động</label>
                        <select class="form-select" id="trangThai" name="trangThai">
                            <option value="HoatDong" ${selectedCustomer.trangThai == 'HoatDong' ? 'selected' : ''}>Hoạt động</option>
                            <option value="NgungHoatDong" ${selectedCustomer.trangThai == 'NgungHoatDong' ? 'selected' : ''}>Ngừng hoạt động</option>
                        </select>
                    </div>

                    <!-- Nút gửi -->
                    <div class="d-flex gap-2 pt-1">
                        <button type="submit" id="customerSubmitBtn" class="btn btn-brand-primary flex-grow-1" style="min-height: 44px;">
                            <i class="bi bi-cloud-arrow-up-fill me-2" aria-hidden="true"></i>
                            <span id="customerSubmitText">Lưu lại</span>
                        </button>
                        <c:if test="${isEdit}">
                            <a href="${pageContext.request.contextPath}/admin/customers"
                               class="btn btn-brand-outline d-inline-flex align-items-center justify-content-center"
                               style="min-height: 44px;">
                                Hủy
                            </a>
                        </c:if>
                    </div>
                </form>
            </div>
        </div>
    </div>
</div>

<!-- Modal xác nhận xóa khách hàng 2 bước (a11y + chống XSS) -->
<div class="modal fade" id="deleteCustomerModal" tabindex="-1" aria-labelledby="deleteCustomerModalLabel" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content border-0 shadow" style="border-radius: 16px;">
            <div class="modal-header border-bottom">
                <h5 class="modal-title fw-bold" id="deleteCustomerModalLabel">
                    <i class="bi bi-exclamation-triangle-fill text-danger me-2" aria-hidden="true"></i>Xác nhận xóa khách hàng
                </h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body">
                <p class="mb-0">
                    Bạn có chắc chắn muốn xóa khách hàng <strong id="deleteCustomerNamePreview">—</strong> khỏi hệ thống không? Thao tác này không thể hoàn tác.
                </p>
            </div>
            <div class="modal-footer border-top">
                <button type="button" class="btn btn-brand-outline" data-bs-dismiss="modal" style="min-height: 40px;">Hủy</button>
                <a id="confirmDeleteCustomerLink" href="#" class="btn btn-danger fw-semibold px-3 d-inline-flex align-items-center" style="min-height: 40px; border-radius: 10px;">
                    <i class="bi bi-trash me-1" aria-hidden="true"></i>Xác nhận xóa
                </a>
            </div>
        </div>
    </div>
</div>

<script>
    document.addEventListener('DOMContentLoaded', function () {
        // Chống double-submit form Thêm/Cập nhật khách hàng
        const crudForm = document.getElementById('customerCrudForm');
        const submitBtn = document.getElementById('customerSubmitBtn');
        const submitText = document.getElementById('customerSubmitText');
        if (crudForm && submitBtn && submitText) {
            crudForm.addEventListener('submit', function () {
                submitBtn.disabled = true;
                submitText.textContent = 'Đang lưu...';
            });
        }

        // Modal xác nhận xóa 2 bước an toàn XSS
        const deleteModalEl = document.getElementById('deleteCustomerModal');
        const namePreviewEl = document.getElementById('deleteCustomerNamePreview');
        const confirmLinkEl = document.getElementById('confirmDeleteCustomerLink');

        if (deleteModalEl && namePreviewEl && confirmLinkEl && typeof bootstrap !== 'undefined') {
            const deleteModal = new bootstrap.Modal(deleteModalEl);
            document.querySelectorAll('.js-delete-customer').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    const deleteUrl = btn.getAttribute('data-delete-url') || '#';
                    const customerName = btn.getAttribute('data-customer-name') || 'khách hàng này';
                    namePreviewEl.textContent = customerName;
                    confirmLinkEl.setAttribute('href', deleteUrl);
                    deleteModal.show();
                });
            });

            confirmLinkEl.addEventListener('click', function () {
                confirmLinkEl.classList.add('disabled');
                confirmLinkEl.setAttribute('aria-disabled', 'true');
            });
        }
    });
</script>

<!-- Nhúng Footer dùng chung -->
<jsp:include page="common/footer.jsp" />
