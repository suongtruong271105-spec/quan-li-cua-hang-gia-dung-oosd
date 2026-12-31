document.addEventListener("DOMContentLoaded", function () {

    const imageFile = document.getElementById("imageFile");
    const imagePreview = document.getElementById("imagePreview");
    const imagePlaceholder =
        document.getElementById("imagePlaceholder");

    const imageError = document.getElementById("imageError");
    const resetButton =
        document.getElementById("resetImageButton");

    // Không xử lý nếu trang không có biểu mẫu ảnh
    if (!imageFile || !imagePreview || !imagePlaceholder) {
        return;
    }

    // Lưu đường dẫn ảnh ban đầu
    const originalImage = imagePreview.getAttribute("src");

    const MAX_FILE_SIZE = 5 * 1024 * 1024;

    const allowedTypes = [
        "image/jpeg",
        "image/png"
    ];

    let previewUrl = null;

    // Giải phóng URL ảnh xem trước
    function releasePreviewUrl() {

        if (previewUrl) {
            URL.revokeObjectURL(previewUrl);
            previewUrl = null;
        }
    }

    // Khôi phục ảnh ban đầu
    function restoreOriginalImage() {

        releasePreviewUrl();

        if (originalImage) {

            imagePreview.src = originalImage;

            imagePreview.classList.remove("d-none");
            imagePlaceholder.classList.add("d-none");

        } else {

            imagePreview.removeAttribute("src");

            imagePreview.classList.add("d-none");
            imagePlaceholder.classList.remove("d-none");
        }
    }

    // Hiển thị thông báo lỗi
    function showError(message) {

        imageError.textContent = message;

        imageFile.classList.add("is-invalid");
        imageFile.value = "";

        restoreOriginalImage();
    }

    // Xóa thông báo lỗi
    function clearError() {

        imageError.textContent = "";

        imageFile.classList.remove("is-invalid");
    }

    // Khi người dùng chọn ảnh
    imageFile.addEventListener("change", function () {

        clearError();

        const file = this.files[0];

        if (!file) {

            restoreOriginalImage();

            return;
        }

        // Kiểm tra định dạng
        if (!allowedTypes.includes(file.type)) {

            showError(
                "Chỉ hỗ trợ hình ảnh JPG và PNG."
            );

            return;
        }

        // Kiểm tra dung lượng
        if (file.size > MAX_FILE_SIZE) {

            showError(
                "Hình ảnh không được vượt quá 5 MB."
            );

            return;
        }

        // Hiển thị ảnh xem trước
        releasePreviewUrl();

        previewUrl = URL.createObjectURL(file);

        imagePreview.src = previewUrl;

        imagePreview.classList.remove("d-none");
        imagePlaceholder.classList.add("d-none");
    });

    // Khi ảnh không thể hiển thị
    imagePreview.addEventListener("error", function () {

        if (previewUrl) {

            showError("Không thể hiển thị hình ảnh đã chọn.");

        } else {

            imagePreview.classList.add("d-none");
            imagePlaceholder.classList.remove("d-none");
        }
    });

    // Hủy ảnh vừa chọn
    if (resetButton) {

        resetButton.addEventListener("click", function () {

            imageFile.value = "";

            clearError();

            restoreOriginalImage();
        });
    }

    window.addEventListener("pagehide", releasePreviewUrl);
});