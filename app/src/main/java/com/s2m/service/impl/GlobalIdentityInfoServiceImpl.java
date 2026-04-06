package com.s2m.service.impl;

import android.content.Context;

import com.s2m.entity.GlobalIdentityInfo;
import com.s2m.service.GlobalIdentityInfoService;
import com.s2m.util.AppDatabase;

/**
 * @author 14151
 * @date 2025/5/14 20:57
 * @Description
 */
public class GlobalIdentityInfoServiceImpl implements GlobalIdentityInfoService {

    public GlobalIdentityInfo getUserEmailFromGlobalIdentityInfo(Context context,String KeyWord) {
        return AppDatabase.getDatabase(context).globalIdentityDao().getGlobalIdentityInfo(KeyWord);
    }
}
