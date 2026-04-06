package com.s2m.activity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import android.view.Gravity;
import android.content.pm.ActivityInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.s2m.entity.SMSInfo;
import com.s2m.util.AppDatabase;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class SMSInfoListActivity extends AppCompatActivity {
    private AppDatabase db;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Executor executor = Executors.newSingleThreadExecutor();

    private TextInputEditText keyWords;
    private LinearLayout container;  // 添加成员变量引用容器

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms_info_list);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);

        keyWords = findViewById(R.id.keyWords);
        container = findViewById(R.id.container);  // 初始化容器引用
        db = AppDatabase.getDatabase(this);

        // 加载所有数据
        loadAllSMS();
    }

    /**
     * 加载所有短信记录
     */
    private void loadAllSMS() {
        showLoading();  // 显示加载状态
        executor.execute(() -> {
            List<SMSInfo> smsInfos = db.smsInfoDao().getAll();
            handler.post(() -> {
                clearContainer();  // 清空容器
                if (smsInfos.isEmpty()) {
                    showEmptyView();  // 显示空状态
                } else {
                    for (SMSInfo smsInfo : smsInfos) {
                        addSMSItemToContainer(smsInfo);
                    }
                }
            });
        });
    }

    /**
     * 搜索短信记录
     */
    public void selectFromSMSList(View view) {
        String keyword = keyWords.getText().toString().trim();

//        if (TextUtils.isEmpty(keyword)) {
//            Toast.makeText(this, "请输入关键词", Toast.LENGTH_SHORT).show();
//            return;
//        }

        showLoading();  // 显示加载状态
        executor.execute(() -> {
            try {
                List<SMSInfo> smsInfos = db.smsInfoDao().getWithCondition(keyword);
                handler.post(() -> {
                    clearContainer();  // 清空容器
                    if (smsInfos.isEmpty()) {
                        //showNoResultsView(keyword);  // 显示无结果状态
                        showToast("未找到"+keyword+"的相关记录");
                    } else {
                        for (SMSInfo smsInfo : smsInfos) {
                            addSMSItemToContainer(smsInfo);
                        }
                    }
                });
            } catch (Exception e) {
                Log.e("SMSInfoListActivity", "搜索出错: " + e.getMessage());
                handler.post(() -> {
                    Toast.makeText(this, "搜索失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * 添加单个短信条目到容器
     */
    private void addSMSItemToContainer(SMSInfo smsInfo) {
        String[][] data = new String[4][2];
        String date = smsInfo.getTime();
        String fromWho = smsInfo.getFromWho();
        String text = smsInfo.getSmsText();
        String isSuccess = smsInfo.getForwardSuccess() == 1 ? "转发成功✅" : "转发失败❌";

        data[0][0] = "⏳时间";
        data[0][1] = date;
        data[1][0] = "✨来自";
        data[1][1] = fromWho;
        data[2][0] = "✉️内容";
        data[2][1] = "【" + text + "】";
        data[3][0] = "\uD83D\uDD14状态";
        data[3][1] = isSuccess;

        View itemView = createSMSItemView(data, smsInfo.getId(), fromWho, text);
        container.addView(itemView);
    }

    /**
     * 创建短信条目视图
     */
    private View createSMSItemView(String[][] resultArray, Integer id, String fromWho, String smsText) {
        LinearLayout itemContainer = new LinearLayout(this);
        itemContainer.setOrientation(LinearLayout.VERTICAL);

        // 外间距
        int marginH = dpToPx(16);
        int marginV = dpToPx(8);
        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        containerParams.setMargins(marginH, marginV, marginH, marginV);
        itemContainer.setLayoutParams(containerParams);

        // 内边距
        int padding = dpToPx(16);
        itemContainer.setPadding(padding, padding, padding, padding);

        // 背景
        itemContainer.setBackgroundResource(R.drawable.bg_item_background);
        itemContainer.setClickable(true);
        itemContainer.setFocusable(true);

        // 添加所有信息行
        for (String[] item : resultArray) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowParams.bottomMargin = dpToPx(12);
            rowLayout.setLayoutParams(rowParams);

            TextView labelTv = createLabelTextView(item[0]);
            TextView contentTv = createContentTextView(item[1]);

            // 特殊处理状态行：成功/失败显示不同颜色
            if ("状态".equals(item[0])) {
                String status = item[1];
                if (status.contains("成功")) {
                    contentTv.setTextColor(ContextCompat.getColor(this, R.color.success_green));
                } else {
                    contentTv.setTextColor(ContextCompat.getColor(this, R.color.error_red));
                }
            }

            rowLayout.addView(labelTv);
            rowLayout.addView(contentTv);
            itemContainer.addView(rowLayout);
        }

        // 长按删除
        // 长按删除（优化后）
        itemContainer.setOnLongClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("⚠️ 删除记录")
                    .setMessage("所有信息均保存在本地，删除后不可恢复。\n\n📱 发件人：" + fromWho + "\n📨 内容：" + smsText)
                    .setPositiveButton("确认删除", (dialog, which) -> deleteSMSItemById(id, itemContainer))
                    .setNegativeButton("取消", null)
                    .show();
            return true;
        });

        return itemContainer;
    }

    /**
     * 删除单个短信条目
     */
    private void deleteSMSItemById(Integer id, View itemView) {
        executor.execute(() -> {
            db.smsInfoDao().deleteById(id);
            handler.post(() -> {
                container.removeView(itemView);
                Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show();

                // 如果容器为空，显示空状态
                if (container.getChildCount() == 0) {
                    showEmptyView();
                }
            });
        });
    }

    /**
     * 清空容器中的所有子视图
     */
    private void clearContainer() {
        if (container != null) {
            container.removeAllViews();
        }
    }

    /**
     * 显示加载状态
     */
    private void showLoading() {
        clearContainer();
        TextView loadingView = new TextView(this);
        loadingView.setText("⏳ 加载中...");
        loadingView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        loadingView.setTextColor(ContextCompat.getColor(this, R.color.label_gray));
        loadingView.setGravity(Gravity.CENTER);
        loadingView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        int padding = dpToPx(32);
        loadingView.setPadding(padding, padding, padding, padding);
        container.addView(loadingView);
    }

    /**
     * 显示空状态
     */
    private void showEmptyView() {
        TextView emptyView = new TextView(this);
        emptyView.setText("📭 暂无短信记录");
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        emptyView.setTextColor(ContextCompat.getColor(this, R.color.label_gray));
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        int padding = dpToPx(32);
        emptyView.setPadding(padding, padding, padding, padding);
        container.addView(emptyView);
    }

    /**
     * 显示无搜索结果状态
     */
    private void showNoResultsView(String keyword) {
        TextView noResultsView = new TextView(this);
        noResultsView.setText("未找到与 \"" + keyword + "\" 相关的记录");
        noResultsView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        noResultsView.setTextColor(ContextCompat.getColor(this, R.color.cardBackground));
        noResultsView.setGravity(View.TEXT_ALIGNMENT_CENTER);
        noResultsView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        container.addView(noResultsView);
    }

    /**
     * 清空所有短信记录
     */
    public void deleteAllSmsInfo(View view) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle("⚠️ 确认清空?")
                .setMessage("记录清空之后不可恢复,如需删除请确认")
                .setPositiveButton("确定", (dialog, which) -> {
                    executor.execute(() -> {
                        db.smsInfoDao().deleteAll();
                        handler.post(() -> {
                            clearContainer();
                            showEmptyView();
                            Toast.makeText(SMSInfoListActivity.this, "删除成功", Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .setNegativeButton("取消", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    /**
     * 创建标签TextView
     */
    private TextView createLabelTextView(String text) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.setMarginEnd(dpToPx(12));
        tv.setLayoutParams(params);
        tv.setText(text + "：");
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTextColor(ContextCompat.getColor(this, R.color.label_gray));
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    /**
     * 创建内容TextView
     */
    private TextView createContentTextView(String text) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 3);
        tv.setLayoutParams(params);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTextColor(ContextCompat.getColor(this, R.color.content_dark));
        tv.setSingleLine(false);
        tv.setMaxLines(Integer.MAX_VALUE);
        return tv;
    }

    /**
     * dp转px
     */
    private int dpToPx(int dp) {
        return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    /**
     * 显示Toast
     */
    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}