package com.s2m.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.s2m.entity.GlobalIdentityInfo;


import java.util.List;

/***
* @Description: 全局标识dao
* @Param:
* @return:  * @param null
* @Author: 14151
* @Date: 2025/5/14
*/

@Dao
public interface GlobalIdentityDao {

    /**
    * @Description: 通过identityName查询一条数据
    * @Param: [identityName]
    * @return:  * @param identityName
    * @Author: 14151
    * @Date: 2025/4/2
    */
    @Query("SELECT * FROM global_identity_info WHERE identity_name = :identityName ")
    GlobalIdentityInfo getGlobalIdentityInfo(String identityName);

    /**
    * @Description: 通过identityName修改flag
    * @Param: [flag, identityName]
    * @return:  * @param flag
 * @param identityName
    * @Author: 14151
    * @Date: 2025/4/2
    */
    @Query("UPDATE global_identity_info SET flag = :flag WHERE identity_name = :identityName")
    int updateIdentityNameFlag(String  flag, String identityName);

    /**
    * @Description: 插入数据
    * @Param: [globalIdentityInfos]
    * @return:  * @param globalIdentityInfos
    * @Author: 14151
    * @Date: 2025/4/2
    */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(GlobalIdentityInfo... globalIdentityInfos);

    @Query("DELETE FROM global_identity_info WHERE identity_name = :identityName")
    void deleteByIdentityName(String identityName);
}
