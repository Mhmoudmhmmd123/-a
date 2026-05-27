package com.touchcontroller.whatsapp;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

public class TouchControlService extends AccessibilityService {
    
    private WindowManager windowManager;
    private View overlayView;
    private TextView tvCoordinates;
    private StringBuilder commandBuffer = new StringBuilder();
    private boolean isRecording = false;
    private float startX, startY;
    private long startTime;

    @Override
    public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createOverlay();
    }

    private void createOverlay() {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        );
        
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 100;
        params.y = 100;
        
        LayoutInflater inflater = LayoutInflater.from(this);
        overlayView = inflater.inflate(R.layout.overlay_control, null);
        
        tvCoordinates = overlayView.findViewById(R.id.tv_coordinates);
        Button btnRecord = overlayView.findViewById(R.id.btn_record);
        Button btnSend = overlayView.findViewById(R.id.btn_send);
        Button btnClear = overlayView.findViewById(R.id.btn_clear);
        View dragHandle = overlayView.findViewById(R.id.drag_handle);
        
        btnRecord.setOnClickListener(v -> {
            isRecording = !isRecording;
            if (isRecording) {
                commandBuffer.setLength(0);
                btnRecord.setText("⏹️");
                tvCoordinates.setText("🔴 تسجيل...");
            } else {
                btnRecord.setText("🔴");
                tvCoordinates.setText("⏸️ متوقف");
            }
        });
        
        btnSend.setOnClickListener(v -> {
            if (commandBuffer.length() > 0) {
                sendToWhatsApp(commandBuffer.toString());
            }
        });
        
        btnClear.setOnClickListener(v -> {
            commandBuffer.setLength(0);
            tvCoordinates.setText("🗑️ تم المسح");
        });
        
        dragHandle.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(overlayView, params);
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(overlayView, params);
    }

    private void sendToWhatsApp(String commands) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.setPackage("com.whatsapp");
        intent.putExtra(Intent.EXTRA_TEXT, commands);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            // WhatsApp not installed
        }
    }

    @Override
    public void onDestroy() {
        if (overlayView != null) {
            windowManager.removeView(overlayView);
        }
        super.onDestroy();
    }
}
