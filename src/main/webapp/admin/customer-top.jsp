<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<jsp:include page="common/header.jsp" />

<style>
    @keyframes cowSkeletonPulse {
        0%, 100% { opacity: 0.55; }
        50% { opacity: 1; }
    }
    .cow-skeleton-line {
        height: 14px;
        border-radius: 8px;
        background: rgba(45, 26, 18, 0.10);
        animation: cowSkeletonPulse 1.3s ease-in-out infinite;
    }
</style>

<div class="container-fluid px-0">
    <!-- Header & Bộ lọc khoảng ngày -->
    <div class="row mb-4 align-items-end g-3">
        <div class="col-12 col-xxl-5">
            <h2 class="page-header-title">Khách Hàng Thân Thiết</h2>
            <p class="page-header-subtitle">Xếp hạng khách hàng có điểm tích lũy cao nhất — chỉ cộng khi mua, không trừ khi dùng điểm ưu đãi.</p>
        </div>
        <div class="col-12 col-xxl-7 text-xxl-end">
            <c:set var="isAllPeriod" value="${empty startDateStr && empty endDateStr}" />
            <c:set var="isThisMonthPeriod" value="${not empty startDateStr && startDateStr == currentMonthStart && endDateStr == currentMonthEnd}" />
            <form id="topCustomersFilterForm"
                  action="${pageContext.request.contextPath}/admin/customers"
                  method="get"
                  class="d-inline-flex flex-wrap align-items-center justify-content-xxl-end gap-2">
                <input type="hidden" name="view" value="top">

                <div class="d-inline-flex align-items-center gap-1">
                    <label for="topCustStartDate" class="small fw-semibold text-muted mb-0 text-nowrap">Từ ngày</label>
                    <input type="date"
                           id="topCustStartDate"
                           name="startDate"
                           value="<c:out value='${startDateStr}' />"
                           class="form-control form-control-sm bg-white"
                           style="width: auto; min-height: 44px;"
                           aria-label="Từ ngày">
                </div>

                <div class="d-inline-flex align-items-center gap-1">
                    <label for="topCustEndDate" class="small fw-semibold text-muted mb-0 text-nowrap">Đến ngày</label>
                    <input type="date"
                           id="topCustEndDate"
                           name="endDate"
                           value="<c:out value='${endDateStr}' />"
                           class="form-control form-control-sm bg-white"
                           style="width: auto; min-height: 44px;"
                           aria-label="Đến ngày">
                </div>

                <button type="submit"
                        id="topCustFilterSubmitBtn"
                        class="btn btn-sm btn-brand-primary px-3 d-inline-flex align-items-center justify-content-center"
                        style="min-height: 44px;">
                    <i class="bi bi-funnel me-1" aria-hidden="true"></i>
                    <span id="topCustFilterSubmitText">Lọc</span>
                </button>

                <a href="${pageContext.request.contextPath}/admin/customers?view=top"
                   class="btn btn-sm ${isAllPeriod ? 'btn-brand-primary' : 'btn-brand-outline'} d-inline-flex align-items-center justify-content-center js-period-nav"
                   style="min-height: 44px;">
                    Tất cả
                </a>
                <a href="${pageContext.request.contextPath}/admin/customers?view=top&startDate=${currentMonthStart}&endDate=${currentMonthEnd}"
                   class="btn btn-sm ${isThisMonthPeriod ? 'btn-brand-primary' : 'btn-brand-outline'} d-inline-flex align-items-center justify-content-center js-period-nav"
                   style="min-height: 44px;">
                    Tháng này
                </a>
                <a href="${pageContext.request.contextPath}/admin/customers"
                   class="btn btn-sm btn-brand-outline d-inline-flex align-items-center justify-content-center"
                   style="min-height: 44px;">
                    <i class="bi bi-arrow-left me-1" aria-hidden="true"></i>Danh sách
                </a>
            </form>
        </div>
    </div>

    <!-- Trạng thái Loading Skeleton khi đang tải dữ liệu lọc -->
    <div id="topCustomersLoadingState" class="custom-card mb-4" hidden aria-live="polite" aria-busy="true">
        <div class="d-flex align-items-center gap-3 mb-3">
            <div class="spinner-border spinner-border-sm" role="status" style="color: var(--primary-color);" aria-hidden="true"></div>
            <span class="fw-semibold" style="color: var(--text-dark);">Đang tổng hợp bảng xếp hạng khách hàng thân thiết...</span>
        </div>
        <div class="row g-3">
            <div class="col-12 col-md-4"><div class="cow-skeleton-line" style="width: 85%;"></div></div>
            <div class="col-12 col-md-4"><div class="cow-skeleton-line" style="width: 70%;"></div></div>
            <div class="col-12 col-md-4"><div class="cow-skeleton-line" style="width: 90%;"></div></div>
        </div>
    </div>

    <!-- Trạng thái Lỗi (Error State) nếu có -->
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger alert-dismissible fade show border-0 shadow-sm mb-4" role="alert" style="border-radius: 12px;">
            <i class="bi bi-exclamation-triangle-fill me-2" aria-hidden="true"></i>
            <strong>Không thể tải bảng xếp hạng!</strong> <c:out value="${errorMessage}" />
            <a href="${pageContext.request.contextPath}/admin/customers?view=top" class="alert-link ms-2">Thử lại</a>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
    </c:if>

    <!-- Hàng 4 Thẻ KPI -->
    <div class="row g-4 mb-4">
        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Khách Hàng Xếp Hạng</div>
                    <div class="stat-number">${not empty rankedCustomersCount ? rankedCustomersCount : 0} khách</div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        ${isPeriodFiltered ? 'Có phát sinh đơn trong kỳ lọc' : 'Thành viên có điểm tích lũy'}
                    </small>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-people"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Top #1 Thân Thiết</div>
                    <div class="stat-number"
                         style="font-size: 1.12rem; line-height: 1.3; white-space: normal; overflow-wrap: anywhere; word-break: break-word;">
                        <c:out value="${not empty top1CustomerName ? top1CustomerName : 'Chưa có'}" />
                    </div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        ${not empty top1CustomerPoints ? top1CustomerPoints : 0} điểm tích lũy
                    </small>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-trophy"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-sm-6 col-xl-3">
            <div class="stat-card h-100 d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Tổng Điểm Tích Lũy (Không Trừ)</div>
                    <div class="stat-number">${not empty sumLifetimePoints ? sumLifetimePoints : 0} điểm</div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        Chỉ cộng khi mua, không trừ đổi quà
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
                    <div class="stat-title pe-0">Khách Vãng Lai Online</div>
                    <div class="stat-number">${not empty onlineVisitsToday ? onlineVisitsToday : 0} lượt</div>
                    <small class="text-muted fw-semibold d-block mt-1">
                        Hôm nay: ${not empty onlineVisitsToday ? onlineVisitsToday : 0} &bull; Tháng: ${not empty onlineVisitsThisMonth ? onlineVisitsThisMonth : 0} &bull; Tổng: ${not empty onlineVisitsTotal ? onlineVisitsTotal : 0}
                    </small>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-globe2"></i>
                </div>
            </div>
        </div>
    </div>

    <!-- Biểu Đồ Chart.js Bar Chart Top 10 Khách Hàng Điểm Tích Lũy Cao Nhất -->
    <div class="row g-4 mb-4">
        <div class="col-12">
            <div class="custom-card mb-0">
                <div class="card-title-container flex-wrap gap-2">
                    <h3 class="custom-card-title">Top 10 Khách Hàng Có Điểm Tích Lũy Cao Nhất</h3>
                    <span class="badge rounded-pill px-3 py-1 fw-semibold"
                          style="background-color: rgba(0, 112, 74, 0.10); color: var(--primary-color); border: 1px solid rgba(0, 112, 74, 0.22);">
                        Điểm tích lũy (Không trừ)
                    </span>
                </div>
                <c:choose>
                    <c:when test="${not empty topCustomers}">
                        <div style="height: 320px; position: relative;">
                            <canvas id="topCustomersBarChart"
                                    role="img"
                                    aria-label="Biểu đồ cột xếp hạng Top 10 khách hàng có điểm tích lũy cao nhất"></canvas>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="empty-state-box">
                            <i class="bi bi-bar-chart empty-state-icon" aria-hidden="true"></i>
                            <p class="mb-3">Chưa có dữ liệu khách hàng thân thiết để vẽ biểu đồ trong khoảng thời gian này.</p>
                            <a href="${pageContext.request.contextPath}/admin/customers?view=top"
                               class="btn btn-sm btn-brand-primary d-inline-flex align-items-center"
                               style="min-height: 40px;">
                                Xem tất cả thời gian
                            </a>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <!-- Bảng Xếp Hạng Chi Tiết Khách Hàng Thân Thiết -->
    <div class="row">
        <div class="col-12">
            <div class="custom-card mb-0">
                <div class="card-title-container flex-wrap gap-2">
                    <h3 class="custom-card-title">Bảng Xếp Hạng Khách Hàng Thân Thiết</h3>
                    <span class="badge rounded-pill px-3 py-1 fw-semibold"
                          style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                        ${topCustomers != null ? topCustomers.size() : 0} khách hàng
                    </span>
                </div>

                <div class="table-responsive">
                    <table class="table custom-table align-middle">
                        <thead>
                            <tr>
                                <th style="width: 85px;">Hạng</th>
                                <th>Khách Hàng</th>
                                <th>Số Điện Thoại</th>
                                <th class="text-center">Điểm Tích Lũy (Không Trừ)</th>
                                <th class="text-center">Điểm Khả Dụng</th>
                                <th class="text-end">Số Lần Mua</th>
                                <th class="text-end">Tổng Chi Tiêu</th>
                                <th class="text-center">Lần Mua Gần Nhất</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:choose>
                                <c:when test="${not empty topCustomers}">
                                    <c:forEach var="item" items="${topCustomers}" varStatus="loop">
                                        <c:set var="rank" value="${loop.count}" />
                                        <tr>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${rank == 1}">
                                                        <span class="badge rounded-pill px-3 py-1 fw-bold"
                                                              style="background-color: #fef3c7; color: #92400e; border: 1px solid #fde68a;">#1</span>
                                                    </c:when>
                                                    <c:when test="${rank == 2}">
                                                        <span class="badge rounded-pill px-3 py-1 fw-bold"
                                                              style="background-color: #e5e7eb; color: #374151; border: 1px solid #d1d5db;">#2</span>
                                                    </c:when>
                                                    <c:when test="${rank == 3}">
                                                        <span class="badge rounded-pill px-3 py-1 fw-bold"
                                                              style="background-color: rgba(181, 131, 90, 0.20); color: #7c4a21; border: 1px solid rgba(181, 131, 90, 0.40);">#3</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="badge rounded-pill px-3 py-1 fw-semibold"
                                                              style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">#${rank}</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                            <td>
                                                <div class="d-flex align-items-center gap-3">
                                                    <div class="rounded-circle border d-flex align-items-center justify-content-center flex-shrink-0"
                                                         style="width: 42px; height: 42px; background-color: rgba(0, 112, 74, 0.08); color: var(--primary-color);"
                                                         aria-hidden="true">
                                                        <i class="bi bi-person-check"></i>
                                                    </div>
                                                    <div class="min-w-0">
                                                        <div class="fw-bold" style="color: var(--text-dark); white-space: normal; overflow-wrap: break-word;">
                                                            <c:out value="${not empty item.maskedHoTen ? item.maskedHoTen : (not empty item.hoTen ? item.hoTen : '—')}" />
                                                        </div>
                                                        <small class="text-muted">
                                                            <c:out value="${not empty item.email ? item.email : 'Chưa cập nhật email'}" />
                                                        </small>
                                                    </div>
                                                </div>
                                            </td>
                                            <td>
                                                <span class="fw-semibold text-secondary">
                                                    <c:out value="${not empty item.maskedSoDienThoai ? item.maskedSoDienThoai : '—'}" />
                                                </span>
                                            </td>
                                            <td class="text-center">
                                                <span class="badge rounded-pill fw-bold px-3 py-2"
                                                      style="font-size: 0.88rem; background-color: rgba(0, 112, 74, 0.12); color: #005a3b; border: 1px solid rgba(0, 112, 74, 0.28);">
                                                    <i class="bi bi-award-fill me-1" aria-hidden="true"></i>${not empty item.tongDiemTichLuy ? item.tongDiemTichLuy : 0}
                                                </span>
                                                <c:if test="${isPeriodFiltered}">
                                                    <small class="d-block mt-1 fw-semibold" style="color: var(--primary-color);">
                                                        +${not empty item.periodEarnedPoints ? item.periodEarnedPoints : 0} trong kỳ
                                                    </small>
                                                </c:if>
                                            </td>
                                            <td class="text-center">
                                                <span class="badge rounded-pill fw-semibold px-3 py-2"
                                                      style="font-size: 0.85rem; background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);">
                                                    <i class="bi bi-star me-1" style="color: var(--accent-bronze);" aria-hidden="true"></i>${not empty item.diemKhaDung ? item.diemKhaDung : 0}
                                                </span>
                                            </td>
                                            <td class="text-end fw-bold" style="color: var(--text-dark);">
                                                ${not empty item.soDonMua ? item.soDonMua : 0} đơn
                                            </td>
                                            <td class="text-end fw-bold" style="color: var(--primary-color);">
                                                <fmt:formatNumber value="${not empty item.tongChiTieu ? item.tongChiTieu : 0}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                                            </td>
                                            <td class="text-center text-muted" style="font-size: 0.86rem;">
                                                <c:choose>
                                                    <c:when test="${not empty item.lanMuaGanNhat}">
                                                        <fmt:formatDate value="${item.lanMuaGanNhat}" pattern="dd/MM/yyyy HH:mm" />
                                                    </c:when>
                                                    <c:otherwise>—</c:otherwise>
                                                </c:choose>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:when>
                                <c:otherwise>
                                    <tr>
                                        <td colspan="8" class="p-0">
                                            <div class="empty-state-box">
                                                <i class="bi bi-inbox empty-state-icon" aria-hidden="true"></i>
                                                <p class="mb-3">Chưa có dữ liệu khách hàng thân thiết phù hợp với bộ lọc hiện tại.</p>
                                                <a href="${pageContext.request.contextPath}/admin/customers?view=top"
                                                   class="btn btn-sm btn-brand-primary d-inline-flex align-items-center"
                                                   style="min-height: 40px;">
                                                    Xem tất cả thời gian
                                                </a>
                                            </div>
                                        </td>
                                    </tr>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Chart.js CDN -->
<script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
<script>
    document.addEventListener('DOMContentLoaded', function () {
        const loadingState = document.getElementById('topCustomersLoadingState');
        const filterForm = document.getElementById('topCustomersFilterForm');
        const filterBtn = document.getElementById('topCustFilterSubmitBtn');
        const filterText = document.getElementById('topCustFilterSubmitText');

        // Chống double-submit + hiển thị Loading State tức thì
        if (filterForm && filterBtn && filterText) {
            filterForm.addEventListener('submit', function () {
                filterBtn.disabled = true;
                filterText.textContent = 'Đang lọc...';
                if (loadingState) {
                    loadingState.removeAttribute('hidden');
                }
            });
        }

        document.querySelectorAll('.js-period-nav').forEach(function (linkEl) {
            linkEl.addEventListener('click', function () {
                if (loadingState) {
                    loadingState.removeAttribute('hidden');
                }
            });
        });

        const chartLabels = ${not empty chartLabelsJson ? chartLabelsJson : '[]'};
        const chartPoints = ${not empty chartPointsJson ? chartPointsJson : '[]'};
        const chartOrders = ${not empty chartOrdersJson ? chartOrdersJson : '[]'};

        if (typeof Chart === 'undefined' || !Array.isArray(chartLabels) || chartLabels.length === 0) {
            return;
        }

        const palette = [
            '#00704a',
            '#1e3932',
            '#b5835a',
            '#2e7d67',
            '#d4a373',
            '#6e625e',
            '#8c7a6b',
            '#a47148'
        ];
        const barColors = chartLabels.map(function (_, idx) {
            return palette[idx % palette.length];
        });

        function wrapChartLabel(label, maxLen = 14) {
            if (!label || typeof label !== 'string') return [''];
            const words = label.trim().split(/\s+/);
            const lines = [];
            let currentLine = '';

            words.forEach(function (word) {
                if (!currentLine) {
                    currentLine = word;
                } else if ((currentLine + ' ' + word).length <= maxLen) {
                    currentLine += ' ' + word;
                } else {
                    lines.push(currentLine);
                    currentLine = word;
                }
            });
            if (currentLine) {
                lines.push(currentLine);
            }
            return lines;
        }

        const wrappedBarLabels = chartLabels.map(function (lbl) {
            return wrapChartLabel(lbl, 14);
        });

        const barCanvas = document.getElementById('topCustomersBarChart');
        if (barCanvas) {
            new Chart(barCanvas.getContext('2d'), {
                type: 'bar',
                data: {
                    labels: wrappedBarLabels,
                    datasets: [{
                        label: 'Điểm tích lũy (Không trừ)',
                        data: chartPoints,
                        backgroundColor: barColors,
                        borderRadius: 8,
                        maxBarThickness: 44
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            callbacks: {
                                title: function (items) {
                                    if (items && items.length > 0) {
                                        return chartLabels[items[0].dataIndex] || '';
                                    }
                                    return '';
                                },
                                label: function (ctx) {
                                    const pts = Number(ctx.parsed.y) || 0;
                                    const orders = Number(chartOrders[ctx.dataIndex]) || 0;
                                    return pts.toLocaleString('vi-VN') + ' điểm tích lũy (' + orders + ' đơn)';
                                }
                            }
                        }
                    },
                    scales: {
                        x: {
                            grid: { display: false },
                            ticks: {
                                autoSkip: false,
                                maxRotation: 0,
                                minRotation: 0,
                                color: '#6e625e',
                                font: { family: "'Plus Jakarta Sans', sans-serif", size: 11, weight: '600' }
                            }
                        },
                        y: {
                            beginAtZero: true,
                            ticks: {
                                precision: 0,
                                color: '#6e625e',
                                font: { family: "'Plus Jakarta Sans', sans-serif", size: 12 }
                            },
                            grid: { color: 'rgba(45, 26, 18, 0.06)' }
                        }
                    }
                }
            });
        }
    });
</script>

<jsp:include page="common/footer.jsp" />
