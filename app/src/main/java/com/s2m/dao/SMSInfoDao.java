package com.s2m.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.s2m.entity.SMSInfo;

import java.util.List;

@Dao
public interface SMSInfoDao {
    @Query("SELECT * FROM sms_info order by time desc")
    List<SMSInfo> getAll();

    @Query("SELECT * FROM sms_info WHERE id IN (:id) ")
    List<SMSInfo> loadAllByIds(int[] id);

    // 模糊查询 - 根据关键词查询 id, sms_text, from_who
    @Query("SELECT * FROM sms_info WHERE " +
            "sms_text LIKE '%' || (:keyword) || '%' OR " +
            "from_who LIKE '%' || (:keyword)  || '%'order by time desc" )
    List<SMSInfo> getWithCondition(String keyword);


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(SMSInfo... smsInfos);

    @Delete
    void delete(SMSInfo smsInfo);
    @Query("DELETE FROM sms_info")
    void deleteAll();

    @Query("DELETE FROM sms_info WHERE id = :id")
    void deleteById(Integer id);

}