package com.s2m.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * @author 14151
 * @date 2025/4/2 21:15
 * @Description
 */
@Entity(tableName = "global_identity_info")
public class GlobalIdentityInfo {
    @PrimaryKey(autoGenerate = true)
    private Integer id;


    //表示位名称
    @ColumnInfo(name = "identity_name")
    private String identity_name;


    //标识位对应的数据结果
    @ColumnInfo(name = "flag")
    private String flag;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getIdentity_name() {
        return identity_name;
    }

    public void setIdentity_name(String identity_name) {
        this.identity_name = identity_name;
    }

    public String getFlag() {
        return flag;
    }

    public void setFlag(String flag) {
        this.flag = flag;
    }

    @Override
    public String toString() {
        return "GlobalIdentityInfo{" +
                "id=" + id +
                ", identity_name='" + identity_name + '\'' +
                ", flag='" + flag + '\'' +
                '}';
    }
}
