package com.s2m.activity;

import com.s2m.entity.GlobalIdentityInfo;
import com.s2m.entity.SMSInfo;
import com.s2m.receiver.SMSReceiver;
import com.s2m.service.GlobalIdentityInfoService;
import com.s2m.service.impl.GlobalIdentityInfoServiceImpl;
import com.s2m.util.AppDatabase;
import com.s2m.util.NetworkUtils;
import com.s2m.util.SMSForwardingService;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.Manifest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * MainActivity
 *
 * @author 14151
 * @since 2025/3/18 15:41
 */
public class MainActivity extends AppCompatActivity {

    SMSReceiver receiver = new SMSReceiver();
    private boolean isListening = false; // 监听状态标志
    TextView serverStatusTextView;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();

    private final GlobalIdentityInfoService globalIdentityInfoService = new GlobalIdentityInfoServiceImpl();

    // 前台服务相关变量
    private SMSForwardingService forwardingService;
    private boolean isServiceBound = false;
    private Button btnStartService, btnStopService;

    // 服务连接
    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            SMSForwardingService.LocalBinder binder = (SMSForwardingService.LocalBinder) service;
            forwardingService = binder.getService();
            isServiceBound = true;

            // 更新按钮状态
            updateButtonState(true);
            Log.d("Service", "服务已绑定");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isServiceBound = false;
            forwardingService = null;
            updateButtonState(false);
            Log.d("Service", "服务已解绑");
        }
    };

    // 广播接收器，用于接收服务状态更新
    private BroadcastReceiver serviceStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("SMS_FORWARDING_SERVICE_STATUS".equals(intent.getAction())) {
                String status = intent.getStringExtra("status");
                if (status != null) {
                    runOnUiThread(() -> {
                        serverStatusTextView.setText(status);
                    });
                }
            }
        }
    };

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

        // 初始化视图
        serverStatusTextView = findViewById(R.id.serverStatusTextView);
        btnStartService = findViewById(R.id.serverOnBtn);
        btnStopService = findViewById(R.id.serverOffBtn);

        // 修复：Android 12+ 广播注册问题
        registerBroadcastReceiver();

        changeServerStatusText(isListening);
        checkAndRequestPermissions();
        // 锁定屏幕方向
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        db = AppDatabase.getDatabase(this);

        // 设置按钮点击监听器
        setupButtonListeners();
        updateButtonState(false);

        // 检查是否是开启按钮修改的标识,如果是通过启动按钮启动了服务,那在重启应用时直接启动服务
        executor.execute(() -> {
            db = AppDatabase.getDatabase(this);
            GlobalIdentityInfo globalIdentityInfo = db.globalIdentityDao().getGlobalIdentityInfo("forwardStatus");//forwardStatus表示转发状态,Integer类型
            if (globalIdentityInfo == null) {
                globalIdentityInfo = new GlobalIdentityInfo();
                globalIdentityInfo.setIdentity_name("forwardStatus");
                globalIdentityInfo.setFlag("0");
                db.globalIdentityDao().insertAll(globalIdentityInfo);
            } else if (globalIdentityInfo.getFlag().equals("1")) {
                // ✅ 确保在主线程调用
                runOnUiThread(() -> {
                    startSms2MeService(1); // ✅ 确保在主线程调用
                });
            }
        });
    }

    /**
     * 修复：Android 12+ 广播注册方法
     */
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerBroadcastReceiver() {
        IntentFilter filter = new IntentFilter("SMS_FORWARDING_SERVICE_STATUS");
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13+ 需要指定导出标志
                registerReceiver(serviceStatusReceiver, filter, Context.RECEIVER_EXPORTED);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Android 8.0-12
                registerReceiver(serviceStatusReceiver, filter);
            } else {
                // Android 8.0 以下
                registerReceiver(serviceStatusReceiver, filter);
            }
        } catch (Exception e) {
            Log.e("Broadcast", "注册广播接收器失败: " + e.getMessage());
            // 备用方案：使用兼容方式注册
            try {
                registerReceiver(serviceStatusReceiver, filter);
            } catch (Exception ex) {
                Log.e("Broadcast", "备用注册也失败: " + ex.getMessage());
            }
        }
    }

    private void setupButtonListeners() {
        btnStartService.setOnClickListener(v -> serverStartEvent(v));
        btnStopService.setOnClickListener(v -> serverOffEvent(v));
    }

    private void updateButtonState(boolean serviceRunning) {
        btnStartService.setEnabled(!serviceRunning);
        btnStopService.setEnabled(serviceRunning);
    }

    /***
     * @Description: 服务启动按钮事件
     * @Param: [view]
     * @return:  * @param view
     * @Author: 14151
     * @Date: 2025/3/18
     */
    public void serverStartEvent(View view) {
        startSms2MeService(0);
    }

    /***
     * @Description: 服务关闭按钮事件
     * @Param: [view]
     * @return:  * @param view
     * @Author: 14151
     * @Date: 2025/3/18
     */
    public void serverOffEvent(View view) {
        Log.d("监听状态isListening", String.valueOf(isListening));

        // 先更新服务状态为"正在停止"
        if (isServiceBound && forwardingService != null) {
            forwardingService.updateNotificationText("服务正在停止...");
        }

        // 发送广播更新界面状态
        sendServiceStatusBroadcast("服务正在停止...");

        new Handler().postDelayed(() -> {
            try {
                if (isListening) {
                    isListening = false;
                    changeServerStatusText(isListening);
                }

                // 解绑服务
                if (isServiceBound) {
                    unbindService(serviceConnection);
                    isServiceBound = false;
                }

                // 停止服务
                Intent serviceIntent = new Intent(this, SMSForwardingService.class);
                stopService(serviceIntent);

                updateButtonState(false);

                // 更新数据库状态
                executor.execute(() -> {
                    db = AppDatabase.getDatabase(this);
                    db.globalIdentityDao().updateIdentityNameFlag("0", "forwardStatus");
                });

                Toast.makeText(MainActivity.this, "转发服务已关闭", Toast.LENGTH_SHORT).show();
                Log.d("监听状态", "监听已关闭");

                // 发送最终状态广播
                sendServiceStatusBroadcast("服务已关闭");

            } catch (IllegalArgumentException e) {
                Log.d("监听已关闭后再次关闭产生的异常", e.getMessage());
                isListening = false;
                changeServerStatusText(isListening);
            }
        }, 1000);
    }

    /**
     * @Description: 转发记录按钮事件
     * @Param: [view]
     * @return:  * @param view
     * @Author: 14151
     * @Date: 2025/4/8
     */
    public void forwardBtnEvent(View view) {
        Intent intent = new Intent(this, SMSInfoListActivity.class);
        startActivity(intent);
    }

    /**
     * @Description: 配置邮件地址按钮的点击事件
     * @Param: [view]
     * @return:  * @param view
     * @Author: 14151
     * @Date: 2025/4/8
     */
    public void addEmailBtnEvent(View view) {
        startActivity(new Intent(this, AddEmailActivity.class));
    }

    /***
     * @Description: 更换服务状态的文字提示
     * @Param: [result]
     * @return:  * @param result
     * @Author: 14151
     * @Date: 2025/3/18
     */
    private void changeServerStatusText(boolean result) {
        String statusText = result ?
                "服务运行中\n• 请保持后台锁定运行\n• 确保网络连接\n• 开启自启动权限\n• 确保\"耗电管理->允许应用后台行为\"为打开状态" :
                "服务已关闭";
        serverStatusTextView.setText(statusText);
    }

    /**
     * @Description: 添加数据按钮,用来前期增加测试数据
     * @Param: [view]
     * @return:  * @param view
     * @Author: 14151
     * @Date: 2025/4/8
     */
    public void dataAddOneEvent(View view){
        executor.execute(() -> {
            //获取当前时间并格式化
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String formattedTime = now.format(formatter);
            //创建数据
            SMSInfo smsInfo = new SMSInfo();
            smsInfo.setSmsText("测试测试测试测试测试:"+formattedTime);
            smsInfo.setTime(formattedTime);
            smsInfo.setFromWho("10086");
            int number = (int) (Math.random() * 10) + 1;
            smsInfo.setForwardSuccess(number > 5 ? 1 : 0);
            //保存到数据库
            db.smsInfoDao().insertAll(smsInfo);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // 解绑广播接收器
        if (serviceStatusReceiver != null) {
            try {
                unregisterReceiver(serviceStatusReceiver);
            } catch (IllegalArgumentException e) {
                Log.e("Broadcast", "解注册广播接收器失败: " + e.getMessage());
            }
        }

        // 解绑服务
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }

        if (isListening) {
            try {
                unregisterReceiver(receiver);
                isListening = false;
            } catch (IllegalArgumentException e) {
                Log.d("销毁activity后注销监听的异常", Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    /***
     * @Description: 启动转发服务,如果flag=0代表正常退出,1则代表非正常退出,比如切换亮色或者暗色模式
     * @Param: [flag]
     * @return:  * @param flag
     * @Author: 14151
     * @Date: 2025/4/2
     */
    private void startSms2MeService(Integer flag) {
        if (hasEmailWithTimeout()) {
            // 先启动服务
            Intent serviceIntent = new Intent(this, SMSForwardingService.class);

            // 根据flag设置初始状态
            String initialStatus = flag == 0 ? "服务正在启动..." : "服务正在恢复...";
            serviceIntent.putExtra("initial_status", initialStatus);

            Log.d("ServiceStart", "准备启动服务，flag: " + flag);

            try {
                if(isListening){
                    unregisterReceiver(receiver);
                    isListening = false;
                    Log.d("尝试关闭启动按钮里的监听", "启动按钮的监听已经关闭");
                }
                if (NetworkUtils.isNetworkAvailable(this)) {
                    if (isListening) {
                        Toast.makeText(MainActivity.this, "转发服务已启动,如未生效请关闭服务再重新开启", Toast.LENGTH_SHORT).show();
                    } else {
                        IntentFilter filter = new IntentFilter("android.provider.Telephony.SMS_RECEIVED");
                        registerReceiver(receiver, filter);
                        String res = "";
//                        switch (flag) {
//                            case 0:
//                                Toast.makeText(MainActivity.this, "转发服务已启动", Toast.LENGTH_SHORT).show();
//                                break;
//                            case 1:
//                                showCustomToast(MainActivity.this, "程序意外退出或更换了显示模式,转发服务已恢复", 7000);
//                                break;
//                        }
                        isListening = true;
                        //检查是否是开启按钮修改的标识,如果是通过启动按钮启动了服务,那在重启应用时直接启动服务
                        executor.execute(() -> {
                            // ------保存记录到数据库---开始------
                            db = AppDatabase.getDatabase(this);
                            db.globalIdentityDao().updateIdentityNameFlag("1","forwardStatus");
                        });
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Log.d("ServiceStart", "使用 startForegroundService");
                            startForegroundService(serviceIntent);
                        } else {
                            Log.d("ServiceStart", "使用传统 startService");
                            startService(serviceIntent);
                        }
                        changeServerStatusText(true);
                    }
                    // 绑定服务以获取服务实例
                    boolean bindResult = bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
                    Log.d("ServiceStart", "服务绑定结果: " + bindResult);
                } else {
                    serverStatusTextView.setText("没有网络可以使用,服务已关闭");
                    Toast.makeText(this, "没有网络可以使用,服务已关闭", Toast.LENGTH_LONG).show();
                    return;
                }
            } catch (Exception e) {
                Log.e("ServiceStart", "启动服务失败: " + e.getMessage());
                Toast.makeText(this, "启动服务失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }

            // 更新UI状态
            isListening = true;
            updateButtonState(true);

            // 延迟更新服务状态
            new Handler().postDelayed(() -> {
                if (isServiceBound && forwardingService != null) {
                    String runningStatus = "服务运行中\n• 请保持后台锁定运行\n• 确保网络连接\n• 开启自启动权限\n• 确保\"耗电管理->允许应用后台行为\"为打开状态";
                    forwardingService.updateNotificationText(runningStatus);
                    sendServiceStatusBroadcast(runningStatus);
                    Log.d("ServiceStart", "服务状态更新: " + runningStatus);
                } else {
                    Log.w("ServiceStart", "服务未绑定，无法更新状态");
                }
            }, 1000);

            // 显示Toast
            switch (flag) {
                case 0:
                    Toast.makeText(MainActivity.this, "转发服务已启动", Toast.LENGTH_SHORT).show();
                    break;
                case 1:
                    showCustomToast(MainActivity.this, "程序意外退出或更换了显示模式,转发服务已恢复", 7000);
                    break;
            }

//            // 更新数据库状态
//            executor.execute(() -> {
//                try {
//                    db = AppDatabase.getDatabase(this);
//                    db.globalIdentityDao().updateIdentityNameFlag("1", "forwardStatus");
//                    Log.d("ServiceStart", "数据库状态已更新");
//                } catch (Exception e) {
//                    Log.e("ServiceStart", "更新数据库状态失败: " + e.getMessage());
//                }
//            });

//            changeServerStatusText(true);

        } else {
            showCustomToast(MainActivity.this, "请配置正确的邮件地址", 7000);
        }
    }

    /**
     * @Description: 发送服务状态广播
     * @Param: [status]
     * @return:  * @param status
     * @Author: 14151
     * @Date: 2025/4/8
     */
    private void sendServiceStatusBroadcast(String status) {
        Intent intent = new Intent("SMS_FORWARDING_SERVICE_STATUS");
        intent.putExtra("status", status);

        // Android 12+ 需要设置包名
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    /**
     * @Description: 自定义 Toast 显示时间（单位：毫秒）
     * @Param: [context, message, duration]
     * @return:  * @param context
     * @param message
     * @param duration
     * @Author: 14151
     * @Date: 2025/4/8
     */
    public static void showCustomToast(Context context, String message, int duration) {
        final Toast toast = Toast.makeText(context, message, Toast.LENGTH_LONG);
        toast.show();

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                toast.cancel(); // 强制取消 Toast
            }
        }, duration);
    }

    /**
     * @Description: 检查是否配置了邮箱,设置2秒等待数据库查询,防止出现线程不同步问题一直返回false
     * @Param: []
     * @return:  * @param
     * @Author: 14151
     * @Date: 2025/4/8
     */
    private boolean hasEmailWithTimeout() {
        showCustomToast(MainActivity.this, "正在启动服务", 2000);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<Boolean> future = executor.submit(() -> {
            GlobalIdentityInfo userEmailinfo = globalIdentityInfoService.getUserEmailFromGlobalIdentityInfo(this,"userEmail");
            GlobalIdentityInfo userSentEmailinfo = globalIdentityInfoService.getUserEmailFromGlobalIdentityInfo(this,"userSentEmail");
            GlobalIdentityInfo userSentEmailPwdKeyinfo = globalIdentityInfoService.getUserEmailFromGlobalIdentityInfo(this,"userSentEmailPwdKey");
            return userEmailinfo != null & userSentEmailinfo != null & userSentEmailPwdKeyinfo != null;
        });

        try {
            return future.get(2, TimeUnit.SECONDS); // 设置超时时间
        } catch (TimeoutException e) {
            Log.w("Timeout", "查询超时");
            future.cancel(true);
            return false;
        } catch (Exception e) {
            return false;
        } finally {
            executor.shutdown();
        }
    }

    // 在 Activity 或 Fragment 中编写
    private static final int REQUEST_CODE_PERMISSIONS = 101;

    // 检查并请求权限
    private void checkAndRequestPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();

        // 1. 检查短信权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.RECEIVE_SMS);
        }

        // 2. 检查通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        // 3. 检查前台服务权限（Android 9.0+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.FOREGROUND_SERVICE)
                        != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.FOREGROUND_SERVICE);
        }

        // 4. Android 14+ 特定权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // 根据需要添加特定类型的前台服务权限
            if (ContextCompat.checkSelfPermission(this, "android.permission.FOREGROUND_SERVICE_DATA_SYNC")
                    != PackageManager.PERMISSION_GRANTED) {
                // 注意：这个权限可能需要在清单中声明
                permissionsNeeded.add("android.permission.FOREGROUND_SERVICE_DATA_SYNC");
            }
        }

        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this,
                    permissionsNeeded.toArray(new String[0]),
                    REQUEST_CODE_PERMISSIONS
            );
        }
    }

    // 处理权限请求结果
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            boolean allGranted = true;
            Map<String, Boolean> permissionResults = new HashMap<>();

            // 遍历每个权限结果
            for (int i = 0; i < permissions.length; i++) {
                String perm = permissions[i];
                boolean granted = grantResults[i] == PackageManager.PERMISSION_GRANTED;
                permissionResults.put(perm, granted);
                if (!granted) allGranted = false;
            }

            if (allGranted) {
                // 全部权限已允许
                // startSmsAndNotification();
            } else {
                // 处理部分权限被拒绝的情况
                handlePartialPermissions(permissionResults);
            }
        }
    }

    // 权限全部允许后的操作
    private void startSmsAndNotification() {
        // 启动短信监听服务
        // startService(new Intent(this, SmsReceiverService.class));

        // 发送示例通知（需处理 Android 8.0+ 的通知渠道）
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "default",
                    "General Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "default")
                .setContentTitle("权限已授权")
                .setContentText("可以正常接收短信和通知了")
                .setSmallIcon(R.drawable.ic_sms2me);

        manager.notify(1, builder.build());
    }

    // 处理部分权限被拒绝的情况
    private void handlePartialPermissions(Map<String, Boolean> results) {
        StringBuilder message = new StringBuilder("需要以下权限：\n");

        if (results.containsKey(Manifest.permission.RECEIVE_SMS)
                && !results.get(Manifest.permission.RECEIVE_SMS)) {
            message.append("- 接收短信\n");
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && results.containsKey(Manifest.permission.POST_NOTIFICATIONS)
                && !results.get(Manifest.permission.POST_NOTIFICATIONS)) {
            message.append("- 显示通知\n");
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                && results.containsKey(Manifest.permission.FOREGROUND_SERVICE)
                && !results.get(Manifest.permission.FOREGROUND_SERVICE)) {
            message.append("- 前台服务\n");
        }

        // 显示解释弹窗
        new AlertDialog.Builder(this)
                .setTitle("权限提示")
                .setMessage(message)
                .setPositiveButton("去设置", (dialog, which) -> openAppSettings())
                .setNegativeButton("取消", null)
                .show();
    }

    // 打开应用设置页面
    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }
}