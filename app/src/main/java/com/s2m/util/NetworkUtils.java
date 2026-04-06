package com.s2m.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

/**
* @Description: 网络监测工具
* @Param: 
* @return:  * @param null
* @Author: 14151
* @Date: 2025/12/1
*/
public class NetworkUtils {

    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null)
            return false;

        // 根据 Android 版本选择检测方式
        return checkNetworkCapabilities(cm);
    }

    // API 23 (Android 6.0) 及以上
    private static boolean checkNetworkCapabilities(ConnectivityManager cm) {
        Network network = cm.getActiveNetwork();
        if (network == null)
            return false;

        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        if (capabilities == null)
            return false;

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    // API 23 以下
    private static boolean checkNetworkInfo(ConnectivityManager cm) {
        NetworkInfo networkInfo = cm.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }
}