package com.s2m.receiver;

import android.content.BroadcastReceiver;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import com.s2m.entity.SMSInfo;
import com.s2m.util.AppDatabase;
import com.s2m.util.MailSender;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.regex.*;

public class SMSReceiver extends BroadcastReceiver {
    private AppDatabase db;

    private final Executor executor = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        Log.d("----------SMSReceiver", "onReceive:bundle对象" + bundle);
        SMSInfo smsInfo = new SMSInfo();
        String sender = "";
        StringBuilder messageBody = new StringBuilder();
        if (bundle != null) {
            // 提取PDU数组和格式
            Object[] pdus = (Object[])bundle.get("pdus");
            String format = bundle.getString("format");
            if (pdus != null) {
                for (Object pdu : pdus) {
                    // 创建SmsMessage对象
                    SmsMessage sms = SmsMessage.createFromPdu((byte[])pdu, format);
                    // 提取信息
                     sender = sms.getDisplayOriginatingAddress();
                     messageBody.append(sms.getMessageBody());
                    }
                }
            smsInfo.setFromWho(sender);
            smsInfo.setSmsText(messageBody.toString());
//            if (messageBody.toString().contains("验证码") || messageBody.toString().contains("code") || messageBody.toString().contains("验证密码")) {
                try {
                    // ------通过邮件转发出去---开始------
                    MailSender mailSender = new MailSender(context);
                    mailSender.setSmsText("➤[来自 " + sender + " 的信息]:\n\n" + messageBody);
                    boolean result = mailSender.sendMail();
                    // ------通过邮件转发出去---结束------
                    smsInfo.setForwardSuccess(result ? 1:0);
                    saveSmsInfoToDB(context, smsInfo);
                } catch (Exception e) {
                    smsInfo.setForwardSuccess(0);
                    saveSmsInfoToDB(context, smsInfo);
//                }

            }
        }
        Log.d("smsInfo", "getForwardSuccess: " + smsInfo.getForwardSuccess());
        Log.d("SMSReceiver", "收到短信，触发次数: " + System.currentTimeMillis());
    }

    /***
     * @Description: 保存数据到数据库
     * @Param: [context, smsInfo]
     * @return: * @param context
     * @param smsInfo
     * @Author: 14151
     * @Date: 2025/3/18
     */
    private void saveSmsInfoToDB(Context context, SMSInfo smsInfo) {
        executor.execute(() -> {
            // ------保存记录到数据库---开始------
            db = AppDatabase.getDatabase(context);
            // 获取当前时间并格式化
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String formattedTime = now.format(formatter);
            // 创建数据
            //List<String> strList = verificationCodeDesensitizationStr(smsInfo.getSmsText());
            //smsInfo.setSmsText(smsInfo.getSmsText().replaceAll(strList.get(0), strList.get(1)));
            smsInfo.setSmsText(desensitizeVerificationCode(smsInfo.getSmsText()));
            smsInfo.setTime(formattedTime);
            smsInfo.setFromWho(smsInfo.getFromWho());
            smsInfo.setForwardSuccess(smsInfo.getForwardSuccess());
            // 保存到数据库
            db.smsInfoDao().insertAll(smsInfo);
        });
    }

    /**
    * @Description: 验证码脱敏
    * @Param: [sms]
    * @return:  * @param sms
    * @Author: 14151
    * @Date: 2025/12/1
    */
    public static String desensitizeVerificationCode(String sms) {
        // 匹配全数字、全字母或数字字母组合，至少3个字符
        Pattern pattern = Pattern.compile("([A-Za-z0-9]{3,})");
        Matcher matcher = pattern.matcher(sms);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String code = matcher.group(1);
            int length = code.length();
            // 构建脱敏字符串
            String masked = code.charAt(0)
                    + String.join("", Collections.nCopies(length - 2, "*"))
                    + code.charAt(length - 1);
            matcher.appendReplacement(sb, masked);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }




}