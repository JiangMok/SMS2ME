package com.s2m.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.s2m.entity.GlobalIdentityInfo;

import java.lang.ref.WeakReference;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
* @Description: 邮箱发送工具
* @Param: 
* @return:  * @param null
* @Author: 14151
* @Date: 2025/12/1
*/
public class MailSender {
    private final WeakReference<Context> contextRef; // 弱引用避免内存泄漏
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private String smsText = "验证码短信";

    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();


    public MailSender(Context context) {
        this.contextRef = new WeakReference<>(context.getApplicationContext());
    }

    public void setSmsText(String smsText) {
        this.smsText = smsText;
    }

    // Database

    public Boolean sendMail() {
        Future<Boolean> future = dbExecutor.submit(() -> {
            try {
                boolean success = sendMailInBackground();
                notifyResult(success);
                return success;
            } catch (Exception e) {
                Log.e("MailSender", "Background Error: " + e.getMessage());
                notifyResult(false);
                return false;
            }
        });

        try {
            // 等待结果，设置合理的超时时间
            return future.get(30, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            Log.e("MailSender", "发送邮件超时");
            return false;
        } catch (Exception e) {
            Log.e("MailSender", "发送邮件异常: " + e.getMessage());
            return false;
        }
    }

    /**
    * @Description: 邮件发送代码
    * @Param: []
    * @return:  * @param 
    * @Author: 14151
    * @Date: 2025/4/19
    */
    private boolean sendMailInBackground() {
            GlobalIdentityInfo serviceState = AppDatabase.getDatabase(contextRef.get()).globalIdentityDao()
                    .getGlobalIdentityInfo("userEmail");
        GlobalIdentityInfo serviceState1 = AppDatabase.getDatabase(contextRef.get()).globalIdentityDao().getGlobalIdentityInfo("userSentEmail");
        GlobalIdentityInfo serviceState2 = AppDatabase.getDatabase(contextRef.get()).globalIdentityDao().getGlobalIdentityInfo("userSentEmailPwdKey");
        try {
            Context context = contextRef.get();
            if (context == null) return false; // 上下文已销毁
            // 邮件配置（敏感信息建议加密存储）
            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp.163.com");
            props.put("mail.smtp.port", "587");
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.auth", "true");
            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(
                            serviceState1.getFlag(), serviceState2.getFlag() // 建议改用密钥管理
                    );
                }
            });
//            Session session = Session.getInstance(props, new Authenticator() {
//                @Override
//                protected PasswordAuthentication getPasswordAuthentication() {
//                    return new PasswordAuthentication(
//                            "sms2meservicemail@163.com", "TFTc3RMPN27v4yAi" // 建议改用密钥管理
//                    );
//                }
//            });
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress("sms2meservicemail@163.com"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(serviceState.getFlag()));
            message.setSubject("sms2me短信转发邮件");
            message.setText(smsText);
            Transport.send(message);
            return true;
        } catch (Exception e) {
            Log.e("MailSender", "Send Error: " + e.getMessage());
            return false;
        }
    }

    /**
    * @Description: 弹出发送结果
    * @Param: [success]
    * @return:  * @param success
    * @Author: 14151
    * @Date: 2025/4/19
    */
    private void notifyResult(boolean success) {
        mainHandler.post(() -> {
            Context context = contextRef.get();
            if (context == null) return; // 避免销毁后显示 Toast

            String message = success ? "邮件发送成功" : "邮件发送失败";
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        });
    }

    // 可选：在生命周期结束时关闭
    public void shutdown() {
        dbExecutor.shutdownNow();
    }
}