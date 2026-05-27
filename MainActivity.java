package com.touchcontroller.whatsapp;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {
    
    private static final int OVERLAY_PERMISSION_REQUEST = 100;
    private static final int ACCESSIBILITY_REQUEST = 101;
    
    private Switch switchService;
    private TextView tvStatus;
    private Button btnStartFloating;
    private Button btnTest;
    private TextView tvCommandsPreview;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        switchService = findViewById(R.id.switch_service);
        tvStatus = findViewById(R.id.tv_status);
        btnStartFloating = findViewById(R.id.btn_start_floating);
        btnTest = findViewById(R.id.btn_test);
        tvCommandsPreview = findViewById(R.id.tv_commands_preview);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                requestOverlayPermission();
            }
        }
        
        switchService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                enableAccessibilityService();
            } else {
                stopFloatingService();
            }
        });
        
        btnStartFloating.setOnClickListener(v -> {
            if (isAccessibilityServiceEnabled()) {
                startFloatingService();
            } else {
                Toast.makeText(this, "يجب تفعيل خدمة الوصول أولاً", Toast.LENGTH_SHORT).show();
                switchService.setChecked(true);
            }
        });
        
        btnTest.setOnClickListener(v -> {
            sendTestCommand();
        });
        
        checkAccessibilityStatus();
    }
    
    private void enableAccessibilityService() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🔓 تفعيل خدمة الوصول");
        builder.setMessage("هذه الخدمة ضرورية لتسجيل حركات اللمس على الشاشة.\n\nسيتم نقلك إلى إعدادات الهاتف، اختر التطبيق وقم بتفعيله.");
        builder.setPositiveButton("تفعيل", (dialog, which) -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivityForResult(intent, ACCESSIBILITY_REQUEST);
        });
        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }
    
    private void requestOverlayPermission() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🪟 صلاحية النافذة العائمة");
        builder.setMessage("الصلاحية مطلوبة لعرض زر التحكم العائم فوق جميع التطبيقات.");
        builder.setPositiveButton("موافق", (dialog, which) -> {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST);
        });
        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }
    
    private void startFloatingService() {
        Intent intent = new Intent(this, FloatingControlService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        Toast.makeText(this, "✅ زر التحكم العائم مفعل", Toast.LENGTH_SHORT).show();
    }
    
    private void stopFloatingService() {
        Intent intent = new Intent(this, FloatingControlService.class);
        stopService(intent);
    }
    
    private void sendTestCommand() {
        String testCommand = "TAP 540 800";
        
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("Command", testCommand);
        clipboard.setPrimaryClip(clip);
        
        Toast.makeText(this, "📋 تم نسخ: " + testCommand, Toast.LENGTH_SHORT).show();
        
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.setPackage("com.whatsapp");
        intent.putExtra(Intent.EXTRA_TEXT, testCommand);
        
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "❌ واتساب غير مثبت", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void checkAccessibilityStatus() {
        if (isAccessibilityServiceEnabled()) {
            switchService.setChecked(true);
            tvStatus.setText("✅ خدمة الوصول مفعلة");
            tvStatus.setTextColor(getColor(android.R.color.holo_green_dark));
        } else {
            switchService.setChecked(false);
            tvStatus.setText("❌ خدمة الوصول غير مفعلة");
            tvStatus.setTextColor(getColor(android.R.color.holo_red_dark));
        }
    }
    
    private boolean isAccessibilityServiceEnabled() {
        try {
            android.view.accessibility.AccessibilityManager am = (android.view.accessibility.AccessibilityManager) getSystemService(Context.ACCESSIBILITY_MANAGER_SERVICE);
            java.util.List<android.accessibilityservice.AccessibilityServiceInfo> enabledServices = am.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            for (android.accessibilityservice.AccessibilityServiceInfo enabledService : enabledServices) {
                if (enabledService.getResolveInfo().serviceInfo.packageName.equals(getPackageName())) {
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == ACCESSIBILITY_REQUEST || requestCode == OVERLAY_PERMISSION_REQUEST) {
            checkAccessibilityStatus();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        checkAccessibilityStatus();
    }
}
