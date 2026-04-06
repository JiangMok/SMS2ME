package com.s2m.util;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;


import com.s2m.dao.GlobalIdentityDao;
import com.s2m.dao.SMSInfoDao;
import com.s2m.entity.GlobalIdentityInfo;
import com.s2m.entity.SMSInfo;


/**
* @Description: 数据库工具
* @Param: 
* @return:  * @param null
* @Author: 14151
* @Date: 2025/12/1
*/
@Database(entities = {SMSInfo.class,GlobalIdentityInfo.class}, version = 1,exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

public abstract SMSInfoDao smsInfoDao();
public abstract GlobalIdentityDao globalIdentityDao();
    // 单例模式
    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "my_database.db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}