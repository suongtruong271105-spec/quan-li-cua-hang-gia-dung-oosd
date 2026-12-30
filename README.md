
# HOUSEHOLD STORE MANAGEMENT SYSTEM

## 1. Giới thiệu

Hệ thống quản lý cửa hàng đồ gia dụng.

Đề tài số 10 - Cửa hàng đồ gia dụng.

Học phần: Phát triển phần mềm hướng đối tượng.

Hệ thống hỗ trợ quản lý hoạt động bán hàng tại một
cửa hàng đồ gia dụng, sử dụng Salespoint Framework.

## 2. Công nghệ sử dụng

- Java 25
- Spring Boot
- Salespoint Framework
- Spring Security
- Spring Data JPA
- Thymeleaf
- Bootstrap 5
- Bootstrap Icons
- H2 Database
- Maven Wrapper
- Eclipse IDE
- Git và GitHub

## 3. Chức năng hệ thống

### Quản lý cửa hàng

- Đăng nhập, đăng xuất.
- Xem và tìm kiếm sản phẩm.
- Thêm, cập nhật, ngừng kinh doanh sản phẩm.
- Xem tồn kho.
- Nhập thêm hàng.
- Tra cứu lịch sử nhập hàng.
- Quản lý giỏ hàng và bán hàng.
- Tra cứu lịch sử đơn hàng.
- Gợi ý sản phẩm cùng nhóm.

### Nhân viên bán hàng

- Đăng nhập, đăng xuất.
- Xem và tìm kiếm sản phẩm.
- Xem tồn kho.
- Quản lý giỏ hàng.
- Thực hiện bán hàng.
- Tra cứu lịch sử đơn hàng của mình.
- Xem gợi ý sản phẩm cùng nhóm.

## 4. Cấu trúc project

src/main/java/com/householdstore/
- config: Cấu hình hệ thống và bảo mật.
- controller: Tiếp nhận và xử lý yêu cầu.
- domain: Các lớp nghiệp vụ.
- service: Xử lý logic nghiệp vụ.
- repository: Truy xuất dữ liệu.
- initializer: Khởi tạo dữ liệu mẫu.

src/main/resources/
- static/css: CSS dùng chung.
- static/js: JavaScript.
- static/images: Hình ảnh.
- templates/auth: Giao diện đăng nhập.
- templates/products: Giao diện sản phẩm.
- templates/inventory: Giao diện tồn kho.
- templates/cart: Giao diện giỏ hàng.
- templates/orders: Giao diện đơn hàng.
- templates/fragments: Thành phần giao diện dùng chung.

## 5. Yêu cầu môi trường

- JDK 25.
- Git.
- Eclipse IDE (khuyến nghị).
- Kết nối Internet để tải thư viện lần đầu.

Không cần cài Maven riêng vì project sử dụng
Maven Wrapper.

## 6. Hướng dẫn chạy project

### Sử dụng Eclipse

1. Import project dưới dạng Existing Maven Projects.
2. Maven > Update Project.
3. Mở HouseholdStoreApplication.java.
4. Run As > Java Application.

### Sử dụng CMD trên Windows

Kiểm tra Maven:

    mvnw.cmd -v

Build project:

    mvnw.cmd clean package

Chạy ứng dụng:

    mvnw.cmd spring-boot:run

Truy cập:

    http://localhost:8080

## 7. Tài khoản kiểm thử

| Vai trò | Username | Password |
|---------|----------|----------|
| Manager | manager  | Manager123 |
| Staff   | staff    | Staff123 |

Các tài khoản trên chỉ sử dụng trong môi trường
phát triển và kiểm thử.

## 8. Cơ sở dữ liệu

Hệ thống sử dụng H2 File-based.

Dữ liệu được lưu tại:

    data/household-store.mv.db

Dữ liệu mẫu được tự động khởi tạo khi chạy lần đầu.

Mỗi thành viên sử dụng cơ sở dữ liệu riêng.

Không commit thư mục data lên GitHub.

## 9. Phân chia công việc

### Thành viên 1 - Trưởng nhóm

- Xây dựng project nền.
- Tài khoản và phân quyền.
- Quản lý sản phẩm.
- Gợi ý sản phẩm cùng nhóm.
- Tích hợp hệ thống.

### Thành viên 2

- Quản lý tồn kho.
- Nhập thêm hàng.
- Lịch sử nhập hàng.

### Thành viên 3

- Quản lý giỏ hàng.
- Kiểm tra giao dịch.
- Thanh toán mô phỏng.
- Quản lý đơn hàng.
- Lịch sử đơn hàng.

## 10. Quy ước Git

- main: Phiên bản ổn định.
- develop: Nhánh tích hợp.
- feature/account-product: Thành viên 1.
- feature/inventory: Thành viên 2.
- feature/sales-order: Thành viên 3.

Không push trực tiếp vào main.

Các chức năng được phát triển trên nhánh riêng
và tích hợp vào develop thông qua Pull Request.

## 11. Trạng thái dự án

Đã hoàn thành project nền:

- Tích hợp Spring Boot và Salespoint.
- Cấu hình H2 Database.
- Đăng nhập, đăng xuất và phân quyền.
- Khởi tạo tài khoản mẫu.
- Khởi tạo sản phẩm và tồn kho mẫu.
- Hiển thị danh sách sản phẩm và tồn kho.
- Giao diện dùng chung.
- Maven Wrapper.
- Kiểm tra build project thành công.

Các chức năng nghiệp vụ còn lại đang được phát triển
theo tài liệu phân tích và thiết kế hệ thống.
