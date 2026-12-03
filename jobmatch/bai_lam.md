# Bài làm Applied AI

Họ tên:Phạm Quốc Lộc
Mã sinh viên: PTIT-HN-097
Lớp:HN-KS24-CNTT4
Repository:
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot):

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 |  |  |  |  |
| 2 |  |  |  |  |
| 3 |  |  |  |  |
| 4 |  |  |  |  |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `JobRepository.java` dòng 14: câu `@Query` dùng `j.skills = :skill` (so khớp chính xác toàn chuỗi) nên lọc theo từng kỹ năng như `java` hay `sql` không khớp. | Sửa thành `lower(j.skills) like lower(concat('%', :skill, '%'))` để tìm theo chuỗi con không phân biệt hoa thường. | `BugFixTest.b1_locSkillKhongPhanBietHoaThuongTheoChuoiCon` (`.\gradlew.bat test` pass) |
| B2 | `JobRepository.java` dòng 13–15: `search(...)` không lọc trạng thái nên trả cả tin `CLOSED`. | Thêm điều kiện `j.status = 'OPEN'` vào câu `@Query` của `search(...)`. | `BugFixTest.b2_danhSachChiHienTinOpen` (`.\gradlew.bat test` pass) |
| B3 | `ApplicationService.java` dòng 24–30: `apply(...)` không kiểm tra trạng thái của `Job` trước khi lưu hồ sơ. | Kiểm tra `!"OPEN".equals(job.getStatus())` và ném `BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", ...)`. | `BugFixTest.b3_nopHoSoVaoTinDaDongTra409JobClosed` (`.\gradlew.bat test` pass) |

## 3. Tính năng AI POST /api/ai/match (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
