<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<!-- Nhúng Header dùng chung phía Nhân viên -->
<jsp:include page="common/staff-header.jsp" />

<div class="px-0">
    <!-- Tiêu đề trang -->
    <div class="mb-4">
        <h1 class="fw-bold mb-1" style="font-size: 1.75rem; color: var(--text-dark);">Điểm Danh &amp; Chấm Công</h1>
        <p class="mb-0" style="color: var(--text-muted);">
            Hệ thống tự động ghi nhận chấm công theo 3 khung ca chuẩn khi nhân viên đăng nhập đúng giờ.
        </p>
    </div>

    <!-- Thông báo kết quả thao tác -->
    <c:if test="${not empty sessionScope.staffSuccessMsg}">
        <div class="alert alert-brand-success alert-dismissible fade show shadow-sm mb-4 d-flex align-items-center" role="alert">
            <i class="bi bi-check-circle me-2 fs-5 flex-shrink-0"></i>
            <div class="flex-grow-1"><strong>Thành công!</strong> ${sessionScope.staffSuccessMsg}</div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
        <c:remove var="staffSuccessMsg" scope="session" />
    </c:if>
    <c:if test="${not empty sessionScope.staffErrorMsg}">
        <div class="alert alert-brand-danger alert-dismissible fade show shadow-sm mb-4 d-flex align-items-center" role="alert">
            <i class="bi bi-exclamation-triangle-fill me-2 fs-5 flex-shrink-0"></i>
            <div class="flex-grow-1"><strong>Thất bại!</strong> ${sessionScope.staffErrorMsg}</div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
        <c:remove var="staffErrorMsg" scope="session" />
    </c:if>

    <!-- Khối Đồng Hồ Thời Gian Thực & Thẻ Chấm Công -->
    <div class="row g-4 mb-4">
        <!-- Cột trái: Đồng hồ thời gian thực & thông tin nhân viên -->
        <div class="col-12 col-lg-5">
            <div class="card border-0 shadow-sm p-4 h-100 text-white rounded-4 d-flex flex-column"
                 style="background-color: var(--sidebar-bg); border: 1px solid rgba(255, 255, 255, 0.08) !important;">
                <div class="p-3 rounded-3 mb-3 d-flex align-items-center"
                     style="background: rgba(255, 255, 255, 0.07); border: 1px solid rgba(248, 246, 242, 0.16);">
                    <c:choose>
                        <c:when test="${not empty staffUser.hinhAnh}">
                            <c:set var="userImgUrl" value="${staffUser.hinhAnh}" />
                            <c:if test="${!staffUser.hinhAnh.startsWith('http') && !staffUser.hinhAnh.startsWith('data:') && !staffUser.hinhAnh.startsWith('/')}">
                                <c:set var="userImgUrl" value="${pageContext.request.contextPath}/admin/images/${staffUser.hinhAnh}" />
                            </c:if>
                            <img src="${userImgUrl}"
                                 class="rounded-circle me-3 flex-shrink-0"
                                 style="width: 54px; height: 54px; object-fit: cover; border: 2px solid var(--accent-bronze);"
                                 alt="${staffUser.hoTen}"
                                 onerror="this.onerror=null; this.src='https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100';">
                        </c:when>
                        <c:otherwise>
                            <div class="rounded-circle me-3 bg-white text-dark d-flex align-items-center justify-content-center flex-shrink-0"
                                 style="width: 54px; height: 54px; border: 2px solid var(--accent-bronze);">
                                <i class="bi bi-person fs-3"></i>
                            </div>
                        </c:otherwise>
                    </c:choose>
                    <div class="overflow-hidden">
                        <small class="d-block" style="font-size: 0.74rem; color: rgba(248, 246, 242, 0.72); font-weight: 500;">Tài khoản đang trực:</small>
                        <h5 class="fw-bold mb-0 text-white text-truncate" title="${staffUser.hoTen}">${staffUser.hoTen}</h5>
                        <small class="text-truncate d-block" style="color: #e6c9a8; font-size: 0.82rem;">${staffUser.email}</small>
                    </div>
                </div>

                <!-- Đồng hồ kỹ thuật số -->
                <div class="my-auto text-center py-3">
                    <span class="text-uppercase fw-semibold d-inline-flex align-items-center gap-1"
                          style="font-size: 0.78rem; letter-spacing: 0.08em; color: rgba(248, 246, 242, 0.72);">
                        <i class="bi bi-clock" style="color: var(--accent-bronze);"></i> Thời gian hiện tại
                    </span>
                    <div id="liveClockTime"
                         class="fw-bold display-5 my-1 tabular-nums"
                         style="color: #f8f6f2; font-family: 'Outfit', monospace; letter-spacing: 0.03em;">
                        00:00:00
                    </div>
                    <div id="liveClockDate" class="small" style="color: rgba(248, 246, 242, 0.75);">
                        Đang tải thời gian...
                    </div>
                </div>

                <div class="mt-auto pt-3 border-top d-flex flex-wrap justify-content-between align-items-center gap-2 small"
                     style="border-color: rgba(255, 255, 255, 0.14) !important; color: rgba(248, 246, 242, 0.78);">
                    <span>
                        <i class="bi bi-calendar-event me-1"></i>Hôm nay:
                        <strong class="text-white tabular-nums" id="todayDateStr">--/--/----</strong>
                    </span>
                    <span class="badge rounded-pill px-3 py-1.5 fw-semibold"
                          style="background-color: rgba(181, 131, 90, 0.22); color: #f5dec2; border: 1px solid rgba(181, 131, 90, 0.45);">
                        ${not empty currentShiftDisplay ? currentShiftDisplay : 'Ngoài khung giờ ca'}
                    </span>
                </div>
            </div>
        </div>

        <!-- Cột phải: Khu vực trạng thái & chấm công -->
        <div class="col-12 col-lg-7">
            <c:choose>
                <c:when test="${not empty activeShift}">
                    <!-- Trường hợp: ĐANG TRONG CA LÀM VIỆC -->
                    <div class="card shadow-sm p-4 h-100 rounded-4 d-flex flex-column"
                         style="background-color: #ffffff; border: 1px solid var(--border-hairline); border-left: 5px solid var(--primary-color);">
                        <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
                            <span class="badge rounded-pill px-3 py-2 fw-semibold"
                                  style="background-color: var(--mint-bg); color: var(--primary-color); border: 1px solid rgba(0, 112, 74, 0.28); font-size: 0.9rem;">
                                <i class="bi bi-record-circle-fill me-1"></i> Đang Trong Ca Làm Việc
                            </span>
                            <small class="tabular-nums" style="color: var(--text-muted);">Mã ca: #${activeShift.maChamCong}</small>
                        </div>

                        <div class="d-flex flex-wrap align-items-center gap-2 mb-2">
                            <h4 class="fw-bold mb-0" style="color: var(--text-dark);">${activeShift.tenCa}</h4>
                            <c:if test="${not empty activeShift.tenCa && activeShift.tenCa.contains('Linh Hoạt')}">
                                <span class="badge rounded-pill px-2.5 py-1 fw-semibold"
                                      style="background-color: rgba(181, 131, 90, 0.16); color: #7c4d24; border: 1px solid rgba(181, 131, 90, 0.35); font-size: 0.78rem;">
                                    <i class="bi bi-stars me-1"></i>Ca Linh Hoạt (Quản lý cấp)
                                </span>
                            </c:if>
                        </div>

                        <p class="mb-3" style="font-size: 0.94rem; color: var(--text-muted);">
                            Thời gian vào ca:
                            <strong class="fs-5 ms-1 tabular-nums" style="color: var(--primary-color);">
                                <fmt:formatDate value="${activeShift.gioVao}" pattern="HH:mm:ss" />
                            </strong>
                            <span class="ms-2 badge rounded-pill ${activeShift.trangThai == 'CoMat' ? '' : ''}"
                                  style="${activeShift.trangThai == 'CoMat'
                                    ? 'background-color: var(--mint-bg); color: var(--primary-color); border: 1px solid rgba(0, 112, 74, 0.28);'
                                    : 'background-color: rgba(181, 131, 90, 0.16); color: #7c4d24; border: 1px solid rgba(181, 131, 90, 0.35);'}">
                                ${activeShift.trangThai == 'CoMat' ? 'Có mặt (Đúng giờ)' : 'Đi muộn'}
                            </span>
                        </p>

                        <c:if test="${not empty activeShift.ghiChu}">
                            <div class="p-3 mb-4 rounded-3 small"
                                 style="background-color: var(--bg-canvas); border: 1px solid var(--border-hairline); color: var(--text-dark);">
                                <i class="bi bi-info-circle me-1" style="color: var(--primary-color);"></i>
                                <strong>Ghi chú:</strong> ${activeShift.ghiChu}
                            </div>
                        </c:if>

                        <div class="mt-auto">
                            <form action="${pageContext.request.contextPath}/staff/attendance" method="post" id="checkoutForm">
                                <input type="hidden" name="action" value="checkout">
                                <input type="hidden" name="maChamCong" value="${activeShift.maChamCong}">
                                <button type="button"
                                        class="btn btn-danger btn-lg w-100 py-3 rounded-3 fw-bold shadow-sm"
                                        style="min-height: 48px;"
                                        data-bs-toggle="modal"
                                        data-bs-target="#confirmCheckoutModal">
                                    <i class="bi bi-box-arrow-right me-2"></i>Kết Thúc Ra Ca (Check-Out)
                                </button>
                            </form>
                        </div>
                    </div>
                </c:when>

                <c:when test="${isCurrentShiftCompleted}">
                    <!-- Trường hợp: ĐÃ KẾT THÚC CA LÀM TRONG KHUNG GIỜ HIỆN TẠI -->
                    <div class="card shadow-sm p-4 h-100 rounded-4 d-flex flex-column"
                         style="background-color: #ffffff; border: 1px solid var(--border-hairline); border-left: 5px solid var(--accent-bronze);">
                        <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
                            <span class="badge rounded-pill px-3 py-2 fw-semibold"
                                  style="background-color: rgba(181, 131, 90, 0.16); color: #7c4d24; border: 1px solid rgba(181, 131, 90, 0.35); font-size: 0.9rem;">
                                <i class="bi bi-check-circle-fill me-1"></i> Ca Làm Việc Đã Hoàn Thành
                            </span>
                            <small style="color: var(--text-muted);">Hệ thống ghi nhận</small>
                        </div>

                        <h4 class="fw-bold mb-2" style="color: var(--text-dark);">${completedShiftName}</h4>
                        <div class="p-3 rounded-3 mb-4 small"
                             style="background-color: var(--mint-bg); border: 1px solid rgba(0, 112, 74, 0.25); color: var(--mint-text);">
                            <i class="bi bi-info-circle-fill me-2 align-middle"></i>
                            <span>${nextShiftMessage}</span>
                        </div>

                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <div class="p-3 rounded-3 text-center" style="background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);">
                                    <small class="d-block mb-1" style="color: var(--text-muted);">Giờ Vào Ca</small>
                                    <strong class="tabular-nums fs-5" style="color: var(--primary-color);">
                                        <fmt:formatDate value="${todayCompletedShift.gioVao}" pattern="HH:mm:ss" />
                                    </strong>
                                </div>
                            </div>
                            <div class="col-6">
                                <div class="p-3 rounded-3 text-center" style="background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);">
                                    <small class="d-block mb-1" style="color: var(--text-muted);">Giờ Ra Ca</small>
                                    <strong class="text-danger tabular-nums fs-5">
                                        <fmt:formatDate value="${todayCompletedShift.gioRa}" pattern="HH:mm:ss" />
                                    </strong>
                                </div>
                            </div>
                        </div>

                        <div class="mt-auto text-center small pt-3 border-top" style="border-color: var(--border-hairline) !important; color: var(--text-muted);">
                            <i class="bi bi-clock-history me-1"></i>Tổng thời gian đã làm:
                            <strong class="tabular-nums" style="color: var(--text-dark);">${todayCompletedShift.soGioLam} giờ</strong>
                        </div>
                    </div>
                </c:when>

                <c:otherwise>
                    <!-- Trường hợp: CHƯA VÀO CA TRONG KHUNG HIỆN TẠI -->
                    <div class="card shadow-sm p-4 h-100 rounded-4 d-flex flex-column"
                         style="background-color: #ffffff; border: 1px solid var(--border-hairline);">
                        <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
                            <h5 class="fw-bold mb-0 d-flex align-items-center" style="color: var(--text-dark);">
                                <i class="bi bi-box-arrow-in-right me-2" style="color: var(--primary-color);"></i>Chấm Công Vào Ca
                            </h5>
                            <span class="badge rounded-pill px-3 py-1.5 fw-semibold"
                                  style="background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);">
                                Nhận diện tự động 3 ca
                            </span>
                        </div>

                        <!-- Banner khi Admin đã cấp Ca Linh Hoạt cho hôm nay -->
                        <c:if test="${not empty pendingFlexibleShift}">
                            <div class="p-3 rounded-3 mb-3 d-flex align-items-start gap-2"
                                 style="background-color: var(--mint-bg); border: 1px solid rgba(0, 112, 74, 0.32); color: var(--mint-text);">
                                <i class="bi bi-stars fs-5 flex-shrink-0 mt-0.5" style="color: var(--primary-color);"></i>
                                <div class="small">
                                    Quản lý đã cấp <strong>Ca Linh Hoạt</strong> cho bạn hôm nay. Hệ thống sẽ tự động chấm công (<strong>Có mặt</strong>) khi bước vào khung giờ Ca Sáng / Ca Chiều / Ca Tối tiếp theo.
                                </div>
                            </div>
                        </c:if>

                        <form action="${pageContext.request.contextPath}/staff/attendance" method="post" id="checkinForm" class="d-flex flex-column flex-grow-1">
                            <input type="hidden" name="action" value="checkin">

                            <div class="mb-3">
                                <label for="tenCaSelect" class="form-label fw-semibold" style="color: var(--text-dark);">
                                    Chọn Ca Làm Việc:
                                </label>
                                <select class="form-select form-select-lg rounded-3"
                                        id="tenCaSelect"
                                        name="tenCa"
                                        style="border-color: var(--border-hairline); min-height: 48px;">
                                    <option value="Ca Sáng (07:00 - 13:00)" ${not empty currentShiftConfig && currentShiftConfig.shiftName.contains('Sáng') ? 'selected' : ''}>
                                        Ca Sáng (07:00 - 13:00)
                                    </option>
                                    <option value="Ca Chiều (14:00 - 19:00)" ${not empty currentShiftConfig && currentShiftConfig.shiftName.contains('Chiều') ? 'selected' : ''}>
                                        Ca Chiều (14:00 - 19:00)
                                    </option>
                                    <option value="Ca Tối (19:30 - 22:30)" ${not empty currentShiftConfig && (currentShiftConfig.shiftName.contains('Đêm') || currentShiftConfig.shiftName.contains('Tối')) ? 'selected' : ''}>
                                        Ca Tối (19:30 - 22:30)
                                    </option>
                                </select>
                            </div>

                            <!-- Lưới quy định 3 ca chuẩn -->
                            <div class="row g-2 mb-3">
                                <c:set var="isMorningActive" value="${isWithinShiftWindow && not empty currentShiftConfig && currentShiftConfig.shiftName.contains('Sáng')}" />
                                <c:set var="isAfternoonActive" value="${isWithinShiftWindow && not empty currentShiftConfig && currentShiftConfig.shiftName.contains('Chiều')}" />
                                <c:set var="isEveningActive" value="${isWithinShiftWindow && not empty currentShiftConfig && (currentShiftConfig.shiftName.contains('Tối') || currentShiftConfig.shiftName.contains('Đêm'))}" />

                                <div class="col-12 col-sm-4">
                                    <div class="p-2.5 rounded-3 text-center h-100"
                                         style="${isMorningActive
                                            ? 'background-color: var(--mint-bg); border: 1.5px solid var(--primary-color);'
                                            : 'background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);'}">
                                        <small class="d-block fw-semibold" style="color: ${isMorningActive ? 'var(--primary-color)' : 'var(--text-muted)'};">Ca Sáng</small>
                                        <strong class="tabular-nums" style="font-size: 0.85rem; color: var(--text-dark);">07:00 – 13:00</strong>
                                    </div>
                                </div>
                                <div class="col-12 col-sm-4">
                                    <div class="p-2.5 rounded-3 text-center h-100"
                                         style="${isAfternoonActive
                                            ? 'background-color: var(--mint-bg); border: 1.5px solid var(--primary-color);'
                                            : 'background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);'}">
                                        <small class="d-block fw-semibold" style="color: ${isAfternoonActive ? 'var(--primary-color)' : 'var(--text-muted)'};">Ca Chiều</small>
                                        <strong class="tabular-nums" style="font-size: 0.85rem; color: var(--text-dark);">14:00 – 19:00</strong>
                                    </div>
                                </div>
                                <div class="col-12 col-sm-4">
                                    <div class="p-2.5 rounded-3 text-center h-100"
                                         style="${isEveningActive
                                            ? 'background-color: var(--mint-bg); border: 1.5px solid var(--primary-color);'
                                            : 'background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);'}">
                                        <small class="d-block fw-semibold" style="color: ${isEveningActive ? 'var(--primary-color)' : 'var(--text-muted)'};">Ca Tối</small>
                                        <strong class="tabular-nums" style="font-size: 0.85rem; color: var(--text-dark);">19:30 – 22:30</strong>
                                    </div>
                                </div>
                            </div>

                            <!-- Trạng thái khung giờ & Nút Check-In -->
                            <div class="mt-auto">
                                <c:choose>
                                    <c:when test="${not isWithinShiftWindow}">
                                        <div class="p-3 rounded-3 mb-3 small d-flex align-items-start gap-2"
                                             style="background-color: rgba(181, 131, 90, 0.12); border: 1px solid rgba(181, 131, 90, 0.35); color: #6e4422;">
                                            <i class="bi bi-clock-history fs-5 flex-shrink-0"></i>
                                            <div>${not empty nextShiftHint ? nextShiftHint : 'Hiện đang ngoài khung giờ 3 ca làm việc.'}</div>
                                        </div>
                                        <button type="button"
                                                class="btn btn-brand-primary btn-lg w-100 py-3 rounded-3 fw-bold"
                                                disabled
                                                aria-disabled="true"
                                                style="min-height: 48px;">
                                            <i class="bi bi-lock me-2"></i>Ngoài Khung Giờ Vào Ca
                                        </button>
                                    </c:when>
                                    <c:otherwise>
                                        <button type="submit"
                                                id="btnCheckinSubmit"
                                                class="btn btn-brand-primary btn-lg w-100 py-3 rounded-3 fw-bold shadow-sm"
                                                style="min-height: 48px;">
                                            <i class="bi bi-play-circle-fill me-2"></i>Bắt Đầu Vào Ca (Check-In)
                                        </button>
                                    </c:otherwise>
                                </c:choose>

                                <p class="small mb-0 mt-2 text-center" style="color: var(--text-muted);">
                                    <i class="bi bi-shield-check me-1" style="color: var(--primary-color);"></i>
                                    Hệ thống tự động chấm công khi đăng nhập đúng khung ca. Ca Linh Hoạt chỉ do Quản trị viên cấp.
                                </p>
                            </div>
                        </form>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <!-- Thống kê cá nhân trong tháng (4 KPI Cards phẳng sạch) -->
    <div class="row g-3 mb-4">
        <div class="col-6 col-md-3">
            <div class="card p-3 rounded-4 bg-white text-center h-100" style="border: 1px solid var(--border-hairline); box-shadow: var(--card-shadow);">
                <small class="d-block mb-1 fw-semibold" style="color: var(--text-muted);">Tổng Ca Trong Tháng</small>
                <h3 class="fw-bold my-0 tabular-nums" style="color: var(--text-dark);">${totalShiftsThisMonth} <small class="fs-6 fw-normal" style="color: var(--text-muted);">ca</small></h3>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="card p-3 rounded-4 bg-white text-center h-100" style="border: 1px solid var(--border-hairline); box-shadow: var(--card-shadow);">
                <small class="d-block mb-1 fw-semibold" style="color: var(--text-muted);">Tổng Số Giờ Làm</small>
                <h3 class="fw-bold my-0 tabular-nums" style="color: var(--primary-color);">${totalHoursThisMonth} <small class="fs-6 fw-normal" style="color: var(--text-muted);">giờ</small></h3>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="card p-3 rounded-4 bg-white text-center h-100" style="border: 1px solid var(--border-hairline); box-shadow: var(--card-shadow);">
                <small class="d-block mb-1 fw-semibold" style="color: var(--text-muted);">Đi Làm Đúng Giờ</small>
                <h3 class="fw-bold my-0 tabular-nums" style="color: var(--primary-hover);">${onTimeCount} <small class="fs-6 fw-normal" style="color: var(--text-muted);">lần</small></h3>
            </div>
        </div>
        <div class="col-6 col-md-3">
            <div class="card p-3 rounded-4 bg-white text-center h-100" style="border: 1px solid var(--border-hairline); box-shadow: var(--card-shadow);">
                <small class="d-block mb-1 fw-semibold" style="color: var(--text-muted);">Đi Muộn / Về Sớm</small>
                <h3 class="fw-bold my-0 tabular-nums" style="color: var(--accent-bronze);">${lateCount} <small class="fs-6 fw-normal" style="color: var(--text-muted);">lần</small></h3>
            </div>
        </div>
    </div>

    <!-- Lịch sử chấm công cá nhân -->
    <div class="custom-card mb-4">
        <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
            <h5 class="fw-bold mb-0 d-flex align-items-center" style="color: var(--text-dark);">
                <i class="bi bi-clock-history me-2" style="color: var(--accent-bronze);"></i>Lịch Sử Chấm Công Cá Nhân
            </h5>
            <span class="badge rounded-pill px-3 py-1.5 fw-semibold tabular-nums"
                  style="background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);">
                ${personalHistory.size()} lượt gần nhất
            </span>
        </div>

        <div class="table-responsive">
            <table class="table align-middle table-hover staff-table mb-0">
                <thead>
                    <tr>
                        <th>Ngày Chấm Công</th>
                        <th>Ca Làm Việc</th>
                        <th class="text-center">Giờ Vào</th>
                        <th class="text-center">Giờ Ra</th>
                        <th class="text-center">Số Giờ Làm</th>
                        <th class="text-center">Trạng Thái</th>
                        <th>Ghi Chú</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="att" items="${personalHistory}">
                        <tr>
                            <td>
                                <strong class="tabular-nums" style="color: var(--text-dark);">
                                    <fmt:formatDate value="${att.ngayChamCong}" pattern="dd/MM/yyyy" />
                                </strong>
                            </td>
                            <td>
                                <span class="fw-semibold" style="color: var(--text-dark);">${att.tenCa}</span>
                            </td>
                            <td class="text-center fw-semibold tabular-nums" style="color: var(--primary-color);">
                                <c:choose>
                                    <c:when test="${not empty att.gioVao}">
                                        <fmt:formatDate value="${att.gioVao}" pattern="HH:mm:ss" />
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-center text-danger fw-semibold tabular-nums">
                                <c:choose>
                                    <c:when test="${not empty att.gioRa}">
                                        <fmt:formatDate value="${att.gioRa}" pattern="HH:mm:ss" />
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge-status status-dathanhtoan">Đang làm việc</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td class="text-center">
                                <span class="badge rounded-pill px-2.5 py-1 fw-bold tabular-nums"
                                      style="background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);">
                                    ${att.soGioLam} giờ
                                </span>
                            </td>
                            <td class="text-center">
                                <c:choose>
                                    <c:when test="${att.trangThai == 'CoMat'}">
                                        <span class="badge-status status-dathanhtoan">
                                            <i class="bi bi-check-circle-fill me-1"></i>Có mặt
                                        </span>
                                    </c:when>
                                    <c:when test="${att.trangThai == 'DiMuon'}">
                                        <span class="badge-status status-chothanhtoan">
                                            <i class="bi bi-clock-history me-1"></i>Đi muộn
                                        </span>
                                    </c:when>
                                    <c:when test="${att.trangThai == 'VeSom'}">
                                        <span class="badge-status status-chothanhtoan">
                                            <i class="bi bi-box-arrow-left me-1"></i>Về sớm
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge-status" style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">${att.trangThai}</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td class="small" style="color: var(--text-muted);">
                                ${not empty att.ghiChu ? att.ghiChu : '—'}
                            </td>
                        </tr>
                    </c:forEach>

                    <c:if test="${empty personalHistory}">
                        <tr>
                            <td colspan="7" class="text-center py-5">
                                <i class="bi bi-inbox fs-1 d-block mb-2" style="color: var(--text-muted); opacity: 0.65;"></i>
                                <div class="fw-semibold mb-1" style="color: var(--text-dark);">Chưa có dữ liệu chấm công</div>
                                <div class="small" style="color: var(--text-muted);">
                                    Bạn chưa có lượt chấm công nào trong hệ thống. Khi đăng nhập đúng khung ca, hệ thống sẽ tự động ghi nhận.
                                </div>
                            </td>
                        </tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal Xác Nhận Kết Thúc Ca Làm -->
<c:if test="${not empty activeShift}">
    <div class="modal fade" id="confirmCheckoutModal" tabindex="-1" aria-labelledby="confirmCheckoutModalLabel" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content rounded-4 shadow border-0 overflow-hidden">
                <div class="modal-header text-white border-0 py-3" style="background-color: var(--sidebar-bg);">
                    <h5 class="modal-title fw-bold mb-0 d-flex align-items-center" id="confirmCheckoutModalLabel" style="color: #f8f6f2;">
                        <i class="bi bi-box-arrow-right me-2" style="color: var(--accent-bronze);"></i>Xác Nhận Kết Thúc Ca Làm
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Đóng"></button>
                </div>
                <div class="modal-body p-4 text-center">
                    <div class="rounded-circle bg-danger bg-opacity-10 d-inline-flex align-items-center justify-content-center p-3 mb-3" style="width: 72px; height: 72px;">
                        <i class="bi bi-stopwatch-fill text-danger display-6"></i>
                    </div>

                    <h5 class="fw-bold mb-2" style="color: var(--text-dark);">Bạn có chắc muốn Kết Thúc Ra Ca ngay bây giờ?</h5>
                    <p class="small mb-3" style="color: var(--text-muted);">
                        Ca làm hiện tại: <strong style="color: var(--text-dark);">${activeShift.tenCa}</strong><br>
                        Thời gian vào ca: <strong class="tabular-nums" style="color: var(--primary-color);"><fmt:formatDate value="${activeShift.gioVao}" pattern="HH:mm:ss" /></strong>
                    </p>

                    <div class="small py-2 px-3 rounded-3"
                         style="background-color: var(--bg-canvas); border: 1px solid var(--border-hairline); color: var(--text-dark);">
                        <i class="bi bi-info-circle-fill me-1" style="color: var(--accent-bronze);"></i>
                        Hệ thống sẽ tự động tính tổng số giờ làm việc thực tế từ lúc vào ca đến thời điểm này.
                    </div>
                </div>
                <div class="modal-footer border-0 py-3 justify-content-center gap-2" style="background-color: var(--bg-canvas);">
                    <button type="button" class="btn btn-brand-outline px-4" data-bs-dismiss="modal">Hủy bỏ</button>
                    <button type="submit" form="checkoutForm" id="btnCheckoutConfirm" class="btn btn-danger px-4 rounded-3 fw-bold shadow-sm" style="min-height: 44px;">
                        <i class="bi bi-check-circle-fill me-1"></i>Xác nhận Ra Ca
                    </button>
                </div>
            </div>
        </div>
    </div>
</c:if>

<!-- JavaScript Đồng Hồ Kỹ Thuật Số Realtime & Chống Double-Submit -->
<script>
    function updateClock() {
        const now = new Date();
        const hours = String(now.getHours()).padStart(2, '0');
        const minutes = String(now.getMinutes()).padStart(2, '0');
        const seconds = String(now.getSeconds()).padStart(2, '0');

        const timeEl = document.getElementById('liveClockTime');
        if (timeEl) timeEl.innerText = hours + ':' + minutes + ':' + seconds;

        const options = { weekday: 'long', year: 'numeric', month: '2-digit', day: '2-digit' };
        const dateEl = document.getElementById('liveClockDate');
        if (dateEl) dateEl.innerText = now.toLocaleDateString('vi-VN', options);

        const todayEl = document.getElementById('todayDateStr');
        if (todayEl) todayEl.innerText = now.toLocaleDateString('vi-VN');
    }

    setInterval(updateClock, 1000);
    updateClock();

    document.addEventListener('DOMContentLoaded', function () {
        const checkinForm = document.getElementById('checkinForm');
        const btnCheckin = document.getElementById('btnCheckinSubmit');
        if (checkinForm && btnCheckin) {
            checkinForm.addEventListener('submit', function () {
                btnCheckin.disabled = true;
                btnCheckin.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang chấm công...';
            });
        }

        const checkoutForm = document.getElementById('checkoutForm');
        const btnCheckoutConfirm = document.getElementById('btnCheckoutConfirm');
        if (checkoutForm && btnCheckoutConfirm) {
            checkoutForm.addEventListener('submit', function () {
                btnCheckoutConfirm.disabled = true;
                btnCheckoutConfirm.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
            });
        }
    });
</script>

<!-- Nhúng Footer dùng chung phía Nhân viên -->
<jsp:include page="common/staff-footer.jsp" />
