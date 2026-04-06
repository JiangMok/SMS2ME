package com.s2m.service;

import android.content.Context;

import com.s2m.entity.GlobalIdentityInfo;

/**
 * @author 14151
 * @date 2025/5/14 20:57
 * @Description
 */
public interface GlobalIdentityInfoService {
    
    /**
    * @Description: 获取全局标识中标识位为"userEmail"的数据
    * @Param: []
    * @return:  * @param 
    * @Author: 14151
    * @Date: 2025/5/14
    */
    public GlobalIdentityInfo getUserEmailFromGlobalIdentityInfo(Context context,String keyWord);
}
