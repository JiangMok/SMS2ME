package com.s2m.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import androidx.core.app.NotificationCompat;

/**
* @Description: 前台通知
* @Param: 
* @return:  * @param null
* @Author: 14151
* @Date: 2025/12/1
*/
public class SMSForwardingService extends Service {
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = "sms_forwarding_channel";

    private NotificationManager notificationManager;
    private String currentStatus = "服务运行中";

    // Binder 用于 Activity 绑定服务
    public class LocalBinder extends Binder {
        public SMSForwardingService getService() {
            return SMSForwardingService.this;
        }
    }

    private final IBinder binder = new LocalBinder();

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();
        Log.d("SMSForwardingService", "服务已创建");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d("SMSForwardingService", "服务启动命令收到");

        // 从 Intent 获取初始状态
        if (intent != null && intent.hasExtra("initial_status")) {
            currentStatus = intent.getStringExtra("initial_status");
            Log.d("SMSForwardingService", "初始状态: " + currentStatus);
        } else {
            currentStatus = "服务运行中";
        }

        // 启动前台服务
        startForegroundServiceCompat(currentStatus);

        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    /**
     * 兼容 Android 版本的前台服务启动方法
     */
    private void startForegroundServiceCompat(String status) {
        Notification notification = createNotification(status);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Android 14+ 需要指定前台服务类型
                // 使用正确的服务类型常量
                int foregroundServiceType = getCustomForegroundServiceType();
                startForeground(NOTIFICATION_ID, notification, foregroundServiceType);
                Log.d("SMSForwardingService", "Android 14+ 前台服务已启动，类型: " + foregroundServiceType);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Android 8.0-13
                startForeground(NOTIFICATION_ID, notification);
                Log.d("SMSForwardingService", "Android 8.0-13 前台服务已启动");
            } else {
                // Android 8.0 以下
                startForeground(NOTIFICATION_ID, notification);
                Log.d("SMSForwardingService", "Android 8.0 以下前台服务已启动");
            }
        } catch (Exception e) {
            Log.e("SMSForwardingService", "启动前台服务失败: " + e.getMessage());
            // 备用方案
            try {
                startForeground(NOTIFICATION_ID, notification);
            } catch (Exception ex) {
                Log.e("SMSForwardingService", "备用启动也失败: " + ex.getMessage());
            }
        }
    }

    /**
     * 获取前台服务类型（Android 14+）
     * 重命名为避免与父类冲突
     */
    private int getCustomForegroundServiceType() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // 使用数据同步类型
            return android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC;
        }
        return 0;
    }

    // 更新通知文本的方法
    public void updateNotificationText(String newText) {
        currentStatus = newText;
        Notification notification = createNotification(newText);

        try {
            notificationManager.notify(NOTIFICATION_ID, notification);
            Log.d("SMSForwardingService", "通知已更新: " + newText);
        } catch (Exception e) {
            Log.e("SMSForwardingService", "更新通知失败: " + e.getMessage());
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "短信转发服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("短信转发服务运行状态");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            // 重要：设置渠道为不可清除
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.setImportance(NotificationManager.IMPORTANCE_LOW);

            notificationManager.createNotificationChannel(channel);
            Log.d("SMSForwardingService", "通知渠道已创建");
        }
    }

    private Notification createNotification(String text) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("短信转发服务")
                .setContentText(text)
                .setSmallIcon(getNotificationIcon()) // 使用正确的图标
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)                    // 设置为持续通知
                .setAutoCancel(false)               // 禁止自动取消
                .setOnlyAlertOnce(true)              // 只提醒一次
                .setShowWhen(true)                  // 不显示时间
//                .setColorized(true)                  // 启用颜色
//                .setColor(0xFF2196F3)               // 设置通知颜色（蓝色）
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC); // 锁屏可见

        // 关键设置：防止被手动划掉
        makeNotificationUnclearable(builder);

        return builder.build();
    }

    /**
     * 关键方法：使通知不可清除
     */
    private void makeNotificationUnclearable(NotificationCompat.Builder builder) {
        // 1. 设置为持续通知（最重要）
        builder.setOngoing(true);

        // 2. 禁止滑动清除
        builder.setAutoCancel(false);

        // 3. 不显示删除按钮（某些ROM有效）
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            // Android 7.0 以下可以设置优先级为 MAX 来防止清除
            builder.setPriority(NotificationCompat.PRIORITY_MAX);
        }

        // 4. 设置无操作（不添加可清除的Action）
        // 不要添加会取消通知的Action

        Log.d("SMSForwardingService", "通知已设置为不可清除");
    }

    /**
     * 获取通知图标
     */
    private int getNotificationIcon() {
        // 先尝试获取应用图标
        try {
            int icon = getApplicationInfo().icon;
            if (icon != 0) {
                return icon;
            }
        } catch (Exception e) {
            Log.e("SMSForwardingService", "获取应用图标失败: " + e.getMessage());
        }

        // 备用方案：使用系统图标
        return android.R.drawable.ic_dialog_info;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // 服务停止时取消通知
        try {
            stopForeground(true); // true表示移除通知
            Log.d("SMSForwardingService", "服务已销毁，通知已取消");
        } catch (Exception e) {
            Log.e("SMSForwardingService", "取消通知失败: " + e.getMessage());
        }
    }

    /**
     * 强制重新创建通知（在某些设备上有效）
     */
    public void recreateNotification() {
        Notification notification = createNotification(currentStatus);
        try {
            notificationManager.notify(NOTIFICATION_ID, notification);
            Log.d("SMSForwardingService", "通知已重新创建");
        } catch (Exception e) {
            Log.e("SMSForwardingService", "重新创建通知失败: " + e.getMessage());
        }
    }
}