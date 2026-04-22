package tn.stadna.project.controller.StoreManagement;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.services.storeServices.IProductService;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "http://localhost:4200")
public class UploadController {

    private final IProductService productService;

    public UploadController(IProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/upload")
    public ResponseEntity<List<String>> uploadMultiple(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("productId") Long productId) {

        List<String> urls = new ArrayList<>();

        try {
            String baseDir = System.getProperty("user.dir") + "/uploads/products/" + productId + "/";
            File dir = new File(baseDir);
            if (!dir.exists()) dir.mkdirs();

            for (MultipartFile file : files) {
                byte[] newFileBytes = file.getBytes();
                String newFileHash = getMD5Hash(newFileBytes);

                File[] existingFiles = dir.listFiles();
                boolean isDuplicate = false;

                if (existingFiles != null) {
                    for (File existingFile : existingFiles) {
                        String existingHash = getMD5Hash(Files.readAllBytes(existingFile.toPath()));
                        if (newFileHash.equals(existingHash)) {
                            urls.add("http://localhost:8081/uploads/products/" + productId + "/" + existingFile.getName());
                            isDuplicate = true;
                            break;
                        }
                    }
                }

                if (!isDuplicate) {
                    int index = existingFiles != null ? existingFiles.length + 1 : 1;
                    String originalName = file.getOriginalFilename();
                    String extension = "jpg";
                    if (originalName != null && originalName.contains(".")) {
                        extension = originalName.substring(originalName.lastIndexOf('.') + 1).replaceAll("[^a-zA-Z0-9]", "");
                        if (extension.isEmpty()) {
                            extension = "jpg";
                        }
                    }
                    String fileName = index + "." + extension;

                    Path path = Paths.get(baseDir + fileName);
                    Files.write(path, newFileBytes);
                    urls.add("http://localhost:8081/uploads/products/" + productId + "/" + fileName);
                }
            }

            // ✅ Save URLs into the product in the database
            Product product = productService.getProductById(productId);
            if (product == null) {
                return ResponseEntity.notFound().build();
            }
            if (product.getImageUrls() == null) {
                product.setImageUrls(new ArrayList<>());
            }
            for (String u : urls) {
                if (!product.getImageUrls().contains(u)) {
                    product.getImageUrls().add(u);
                }
            }
            if (!product.getImageUrls().isEmpty()) {
                product.setImageUrl(product.getImageUrls().get(0));
            }
            productService.updateProduct(product);

            return ResponseEntity.ok(urls);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private String getMD5Hash(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] hashBytes = md.digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : hashBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}