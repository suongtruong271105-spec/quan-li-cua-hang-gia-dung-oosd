package com.householdstore.service;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;

import org.salespointframework.files.FileStorage;
import org.salespointframework.files.NamedBinary;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductImageService {

    private static final long MAX_FILE_SIZE =
            5 * 1024 * 1024;

    private final FileStorage fileStorage;

    public ProductImageService(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
    }

    // Kiểm tra và lưu ảnh sản phẩm
    public String storeImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return null;
        }

        // Kiểm tra dung lượng
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Hình ảnh không được vượt quá 5 MB");
        }

        // Kiểm tra định dạng thực tế
        String extension = validateImage(file);

        // Tạo tên file duy nhất
        String fileName =
                UUID.randomUUID() + extension;

        // Sử dụng Salespoint NamedBinary
        NamedBinary binary = NamedBinary.of(file)
                .withName(fileName);

        // Lưu bằng Salespoint FileStorage
        Resource storedFile = fileStorage.store(binary);

        return storedFile.getFilename();
    }

    // Kiểm tra nội dung và định dạng ảnh
    private String validateImage(MultipartFile file) {

        try (var input = file.getInputStream();
             ImageInputStream imageInput =
                     ImageIO.createImageInputStream(input)) {

            if (imageInput == null) {
                throw new IllegalArgumentException(
                        "Hình ảnh không hợp lệ");
            }

            var readers = ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "File tải lên không phải hình ảnh hợp lệ");
            }

            var reader = readers.next();

            try {
                reader.setInput(imageInput);

                String format = reader.getFormatName()
                        .toLowerCase(java.util.Locale.ROOT);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || width > 5000 || height > 5000
                        || (long) width * height > 20000000) {

                    throw new IllegalArgumentException(
                            "Kích thước hình ảnh không hợp lệ hoặc quá lớn");
                }

                String extension = switch (format) {

                    case "jpeg", "jpg" -> ".jpg";

                    case "png" -> ".png";

                    default -> throw new IllegalArgumentException(
                            "Chỉ hỗ trợ hình ảnh JPG và PNG");
                };

                // Kiểm tra ảnh có thể giải mã được
                reader.read(0);

                return extension;

            } finally {
                reader.dispose();
            }

        } catch (IOException ex) {

            throw new IllegalArgumentException(
                    "Không thể đọc hình ảnh", ex);
        }
    }

    // Truy xuất ảnh đã lưu
    public Optional<Resource> loadImage(String fileName) {

        if (fileName == null ||
                !fileName.matches(
                    "[0-9a-fA-F-]{36}\\.(jpg|png)")) {

            return Optional.empty();
        }

        return fileStorage.getResource(fileName)
                .filter(Resource::exists)
                .filter(Resource::isReadable);
    }
}