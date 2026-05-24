package com.example.caycanhpy;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {
    private PreviewView previewView;
    private ImageCapture imageCapture;

    // đăng ký bộ lắng nghe sự kiện chọn ảnh từ thư viện
    private ActivityResultLauncher<String> pickImageLauncher;

    private String[] REQUIRED_PERMISSIONS = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU)
            ? new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES}
            : new String[]{Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        previewView = findViewById(R.id.viewFinder);

        // khởi tạo bộ công cụ chọn ảnh từ máy
        initPhotoPicker();

        // Kiểm tra quyền và mở Camera
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            // first
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10);
        }

        // chụp
        findViewById(R.id.btnCapture).setOnClickListener(v -> {
            takePhoto();
        });

        // upload
        findViewById(R.id.button).setOnClickListener(v -> {
            pickImageLauncher.launch("image/*");
        });
    }

    private void initPhotoPicker() {
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if(uri != null) {
                        File seleFile = convertUriToFile(uri);
                        if(seleFile != null && seleFile.exists()) {
                            Intent intent = new Intent(MainActivity.this, ResultActivity.class);
                            intent.putExtra("FILE_PATH", seleFile.getAbsolutePath());
                            startActivity(intent);
                        } else {
                            Toast.makeText(this, "Không thể xử lý file ảnh đã chọn!", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    private File convertUriToFile(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if(is == null) return null;

            File tempFile = new File(getExternalCacheDir(), "temp_upload_image.jpg");
            FileOutputStream fos = new FileOutputStream(tempFile);

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }

            fos.close();
            is.close();
            return tempFile;
        } catch (IOException e) {
            Log.e("ConvertError", e.getMessage());
            return null;
        }
    }

    // hanh dong nguoi dung, he thong tu goi
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10) {
            if (allPermissionsGranted()) {
                startCamera(); // Người dùng vừa cho phép xong -> Mở camera ngay
            } else {
                Toast.makeText(this, "Bạn phải cấp quyền camera để sử dụng tính năng này!", Toast.LENGTH_SHORT).show();
                finish(); // nếu từ chối
            }
        }
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        // Tạo tên file dựa trên thời gian để không bị trùng
        String name = new java.text.SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", java.util.Locale.US)
                .format(System.currentTimeMillis());

        ContentValues contentValues = new ContentValues();
        contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        // Định dạng file là image/jpeg
        contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");

        // Thiết lập file đầu ra
        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(
                getContentResolver(),
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues).build();

        // Thực hiện chụp
        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                        Toast.makeText(MainActivity.this, "Chụp ảnh thành công!", Toast.LENGTH_SHORT).show();

                        // lấy uri ảnh vừa lưu trong hệ thống máy công cộng
                        Uri savedUri = outputFileResults.getSavedUri();

                        if(savedUri != null) {
                            Intent intent = new Intent(MainActivity.this, ResultActivity.class);
                            intent.putExtra("IMAGE_URI", savedUri.toString());
                            startActivity(intent);
                        }
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e("CameraX", "Lỗi chụp ảnh: " + exception.getMessage());

                    }
                });
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // Preview
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // Chụp ảnh
                imageCapture = new ImageCapture.Builder()
                        .setTargetRotation(getWindowManager().getDefaultDisplay().getRotation())
                        .build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (Exception e) {
                Log.e("CameraX", "Lỗi khởi tạo", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }
}