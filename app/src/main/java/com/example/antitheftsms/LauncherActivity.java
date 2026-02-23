package com.example.antitheftsms;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class LauncherActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Open MainActivity
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);

        // Close launcher
        finish();
    }
}