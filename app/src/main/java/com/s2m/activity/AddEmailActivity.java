package com.s2m.activity;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.s2m.entity.GlobalIdentityInfo;
import com.s2m.util.AppDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

public class AddEmailActivity extends AppCompatActivity {

    private MaterialButton saveUserEmailBtn;
    private MaterialButton saveUserSentEmailBtn;
    private MaterialButton deleteUserEmailBtn;
    private TextInputEditText userEmail;
    private TextInputEditText userSentEmail;
    private TextInputEditText userSentEmailPwdKey;
    private TextInputEditText userEmailCheck;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    // Database
    private AppDatabase appDatabase;

    // 匹配 99% 常见邮箱的正则表达式
    private static final String EMAIL_REGEX = "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$";

    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_email);
        // 锁定屏幕方向
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        initializeUI();
        initializeDatabase();
        hasUserEmail("userEmail");
        hasUserSentEmail();
    }

    /**
     * @Description: 初始化UI
     * @Param: []
     * @return: * @param
     * @Author: 14151
     * @Date: 2025/4/8
     */
    private void initializeUI() {
        userEmail = findViewById(R.id.userEmail);
        userSentEmail = findViewById(R.id.userSentEmail);
        userSentEmailPwdKey = findViewById(R.id.userSentEmailPwdKey);
        userEmailCheck = findViewById(R.id.userEmailCheck);
        saveUserEmailBtn = findViewById(R.id.saveUserEmailBtn);
        deleteUserEmailBtn = findViewById(R.id.deleteUserEmailBtn);
        saveUserSentEmailBtn = findViewById(R.id.saveUserSentEmailBtn);

        saveUserEmailBtn.setOnClickListener(this::saveUsrEmailBtnEvent);
        saveUserSentEmailBtn.setOnClickListener(this::saveUsrSentEmailBtnEvent);
        deleteUserEmailBtn.setOnClickListener(this::deleteUsrEmailBtnEvent);
    }

    /**
     * @Description: 删除用户配置的邮箱地址
     * @Param: [view]
     * @return: * @param view
     * @Author: 14151
     * @Date: 2025/4/8
     */
    private void deleteUsrEmailBtnEvent(View view) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this).setTitle("注意!!!").setMessage("确定要删除邮箱地址吗？如果服务已经启动,删除邮件地址需要手动关闭服务,防止未知错误导致程序异常退出.")
            .setPositiveButton("确认", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    // 确认操作
                    dbExecutor.execute(() -> {
                        appDatabase.globalIdentityDao().deleteByIdentityName("userEmail");
                    });
                    // 可选：显示成功提示
                    showToast("删除成功");
                    Intent intent = getIntent();
                    finish();
                    startActivity(intent);
                }
            }).setNegativeButton("取消", (dialog, which) -> {
                // 取消操作
                dialog.dismiss();
            });
        AlertDialog dialog = builder.create();
        dialog.show();

    }

    /**
     * @Description: 保存按钮的点击事件
     * @Param: [view]
     * @return: * @param view
     * @Author: 14151
     * @Date: 2025/4/3
     */
    private synchronized void saveUsrEmailBtnEvent(View view) {
        //判断是否存在用户接受邮箱
        boolean hasUserEmail = hasUserEmail("userEmail");
        String userEmailStr = String.valueOf(userEmail.getText());
        String userEmailCheckStr = String.valueOf(userEmailCheck.getText());
        if (!userEmailStr.equals(userEmailCheckStr)) {
            showMaterialAlertDialogWithoutListener("提示", "输入的两次邮箱地址不相同,请重新检查后再次输入", "确定");
        } else if (!Pattern.compile(EMAIL_REGEX).matcher(userEmailStr).matches() || !Pattern.compile(EMAIL_REGEX).matcher(userEmailCheckStr).matches()) {
            showMaterialAlertDialogWithoutListener("提示", "请输入正确的邮件地址", "确定");
        } else {
            MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(this)
                        .setTitle("操作提示")
                        .setMessage("确定要保存邮箱地址吗？" + userEmailStr)
                        .setPositiveButton("确认", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                // 确认操作
                                Log.w("---hasUserEmail---",hasUserEmail? "存在":"不存在");
                                if (hasUserEmail) {
                                    dbExecutor.execute(() -> {
                                        appDatabase.globalIdentityDao().updateIdentityNameFlag(userEmailCheckStr, "userEmail");
                                    });

                                } else {
                                    dbExecutor.execute(() -> {
                                        GlobalIdentityInfo globalIdentityInfo = new GlobalIdentityInfo();
                                        globalIdentityInfo.setIdentity_name("userEmail");
                                        globalIdentityInfo.setFlag(userEmailCheckStr);
                                        appDatabase.globalIdentityDao().insertAll(globalIdentityInfo);
                                    });
                                }
                                // 可选：显示成功提示
                                showToast("保存成功");
                                Intent intent = getIntent();
                                finish();
                                startActivity(intent);
                            }
                }).setNegativeButton("取消", (dialog, which) -> {
                    // 取消操作
                    dialog.dismiss();
                });
            AlertDialog dialog = builder.create();
            dialog.show();
        }
    }

    private synchronized void saveUsrSentEmailBtnEvent(View view) {
        //判断是否存在用户发送邮箱
        boolean hasUserEmail = hasUserSentEmail();
        String userSentEmailStr = String.valueOf(userSentEmail.getText());
        String userSentEmailPwdKeyStr = String.valueOf(userSentEmailPwdKey.getText());
        if(userSentEmailStr.equals(null) || userSentEmailPwdKeyStr.equals(null)){
            showMaterialAlertDialogWithoutListener("提示", "输入的两次邮箱地址不相同,请重新检查后再次输入", "确定");
        }else{
            MaterialAlertDialogBuilder builder =
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("操作提示")
                            .setMessage("确定要保存发件邮箱地址:" + userSentEmailStr+"\n且密钥为:"+userSentEmailPwdKeyStr+"吗?\n目前仅支持163邮箱作为发件邮箱")
                            .setPositiveButton("确认", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    // 确认操作
                                    Log.w("---hasUserSentEmail---",hasUserEmail? "存在":"不存在");
                                    if (hasUserEmail) {
                                        dbExecutor.execute(() -> {
                                            appDatabase.globalIdentityDao().updateIdentityNameFlag(userSentEmailStr, "userSentEmail");
                                            appDatabase.globalIdentityDao().updateIdentityNameFlag(userSentEmailPwdKeyStr, "userSentEmailPwdKey");
                                        });

                                    } else {
                                        dbExecutor.execute(() -> {
                                            GlobalIdentityInfo globalIdentityInfo1 = new GlobalIdentityInfo();
                                            globalIdentityInfo1.setIdentity_name("userSentEmail");
                                            globalIdentityInfo1.setFlag(userSentEmailStr);
                                            appDatabase.globalIdentityDao().insertAll(globalIdentityInfo1);
                                            GlobalIdentityInfo globalIdentityInfo2 = new GlobalIdentityInfo();
                                            globalIdentityInfo2.setIdentity_name("userSentEmailPwdKey");
                                            globalIdentityInfo2.setFlag(userSentEmailPwdKeyStr);
                                            appDatabase.globalIdentityDao().insertAll(globalIdentityInfo2);
                                        });
                                    }
                                    // 可选：显示成功提示
                                    showToast("保存成功");
                                    Intent intent = getIntent();
                                    finish();
                                    startActivity(intent);
                                }
                            }).setNegativeButton("取消", (dialog, which) -> {
                                // 取消操作
                                dialog.dismiss();
                            });
            AlertDialog dialog = builder.create();
            dialog.show();
        }

        }


    /**
     * @Description: 检查是否输入了邮件,如果存在邮件就显示在邮件地址里
     * @Param: []
     * @return: * @param
     * @Author: 14151
     * @Date: 2025/4/3
     */
    private boolean hasUserEmail(String identityName) {

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<Boolean> future = executor.submit(() -> {
            GlobalIdentityInfo serviceState = appDatabase.globalIdentityDao().getGlobalIdentityInfo(identityName);
            if (serviceState != null) {
                runOnUiThread(() -> userEmail.setText(serviceState.getFlag()));//
            }
            return serviceState != null ;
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

    private boolean hasUserSentEmail() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<Boolean> future = executor.submit(() -> {
            GlobalIdentityInfo serviceState1 = appDatabase.globalIdentityDao().getGlobalIdentityInfo("userSentEmail");
            GlobalIdentityInfo serviceState2 = appDatabase.globalIdentityDao().getGlobalIdentityInfo("userSentEmailPwdKey");
            if (serviceState1 != null && serviceState2 != null) {
                runOnUiThread(() -> {
                    userSentEmail.setText(serviceState1.getFlag());
                    userSentEmailPwdKey.setText(serviceState2.getFlag());
                });//
            }
            return serviceState1 != null && serviceState2 != null;
        });
        try {
            return future.get(3, TimeUnit.SECONDS); // 设置超时时间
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

    /**
     * @Description: 弹出下方提示,不带时间
     * @Param: [message]
     * @return: * @param message
     * @Author: 14151
     * @Date: 2025/4/3
     */
    private void showToast(String message) {
        mainHandler.post(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    /**
     * @Description: 初始化数据库
     * @Param: []
     * @return: * @param
     * @Author: 14151
     * @Date: 2025/4/3
     */
    private void initializeDatabase() {
        appDatabase = AppDatabase.getDatabase(this);
    }

    /**
     * @Description: 不带有listener的信息提示窗口
     * @Param: [title, message, positiveButtonText]
     * @return: * @param title
     * @param message
     * @param positiveButtonText
     * @Author: 14151
     * @Date: 2025/4/19
     */
    private void showMaterialAlertDialogWithoutListener(String title, String message, String positiveButtonText) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setMessage(message).setPositiveButton(positiveButtonText, null).show();
    }

}