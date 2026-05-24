package com.example.caycanhpy;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ResultActivity extends AppCompatActivity {

    private ImageView imgPlant;
    private TextView textSubTitle;
    private Button btnRetake;
    private TextView txtPlantName, txtAccuracy, txtDescription, txtCare;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_result);

        initUI();

        // nhận dl
        String imageUriString = getIntent().getStringExtra("IMAGE_URI");
        String filePathString = getIntent().getStringExtra("FILE_PATH");

        File fileUpload = null;

        if(imageUriString != null) {
            Uri imgUri = Uri.parse(imageUriString);
            imgPlant.setImageURI(imgUri);
            String realPath = getRealPathFromUri(imgUri);
            if(realPath != null) {
                fileUpload = new File(realPath);
            }
        } else if(filePathString != null) {
            imgPlant.setImageURI(Uri.fromFile(new File(filePathString)));
            fileUpload = new File(filePathString);
        }
        
        if(fileUpload != null && fileUpload.exists()) {
            textSubTitle.setText("Hệ thống AI đang phân tích ảnh...");
            callPredictApi(fileUpload);
        } else {
            textSubTitle.setText("Lỗi: Không tìm thấy dữ liệu ảnh!");
            Toast.makeText(this, "File ảnh không hợp lệ!", Toast.LENGTH_SHORT).show();
        }

        // chụp lại
        btnRetake.setOnClickListener(v -> finish());

        // lưu kết quả
    }

    private void callPredictApi(File fileUpload) {
        RequestBody requestBody = RequestBody.create(MediaType.parse("image/jpeg"), fileUpload);
        MultipartBody.Part part = MultipartBody.Part.createFormData("image", fileUpload.getName(), requestBody);

        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<Plant> call = apiService.predictPlant(part);

        call.enqueue(new Callback<Plant>() {
            @Override
            public void onResponse(Call<Plant> call, Response<Plant> response) {
                if(response.isSuccessful() && response.body() != null) {
                    Plant plant = response.body();

                    textSubTitle.setText("Thông tin cây cảnh");
                    txtPlantName.setText(plant.getName());
                    txtAccuracy.setText("Độ chính xác: " + plant.getAccuracy());
                    txtDescription.setText(plant.getDescription());
                    txtCare.setText(plant.getCareInstructions());
                } else {
                    textSubTitle.setText("Server trả lỗi: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Plant> call, Throwable t) {
                Log.e("API_Error", t.getMessage());
                textSubTitle.setText("Kết nối thất bại tới Server Python!");
                Toast.makeText(ResultActivity.this, "Hãy chắc chắn rằng Server Python đang bật!", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void initUI() {
        imgPlant = findViewById(R.id.imgPlant);
        textSubTitle = findViewById(R.id.textSubTitle);
        btnRetake = findViewById(R.id.btnRetake);
        txtPlantName = findViewById(R.id.txtPlantName);
        txtAccuracy = findViewById(R.id.txtAccuracy);
        txtDescription = findViewById(R.id.txtDescription);
        txtCare = findViewById(R.id.txtCare);
    }

    private String getRealPathFromUri(Uri imgUri) {
        String[] proj = {MediaStore.Images.Media.DATA};
        Cursor cursor = getContentResolver().query(imgUri, proj, null, null, null);
        if(cursor == null) return null;
        int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
        cursor.moveToFirst();
        String path = cursor.getString(columnIndex);
        cursor.close();
        return path;
    }

}
