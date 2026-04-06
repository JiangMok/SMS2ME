package com.s2m.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import lombok.Data;



@Entity(tableName = "sms_info")
public class SMSInfo {

    @PrimaryKey(autoGenerate = true)
    private Integer id;


    @ColumnInfo(name = "sms_text")
    private String smsText;


    @ColumnInfo(name = "time")
    private String time;

    @ColumnInfo(name = "from_who")
    private String fromWho;

    @ColumnInfo(name = "forward_success")
    private Integer forwardSuccess;

    private Integer forwardSuccessFormat;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getSmsText() {
        return smsText;
    }

    public void setSmsText(String smsText) {
        this.smsText = smsText;
    }


    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getFromWho() {
        return fromWho;
    }

    public void setFromWho(String fromWho) {
        this.fromWho = fromWho;
    }

    public Integer getForwardSuccess() {
        return forwardSuccess;
    }

    public void setForwardSuccess(Integer forwardSuccess) {
        this.forwardSuccess = forwardSuccess;
    }

    public Integer getForwardSuccessFormat() {
        return forwardSuccessFormat;
    }

    public void setForwardSuccessFormat(Integer forwardSuccessFormat) {
        this.forwardSuccessFormat = forwardSuccessFormat;
    }

    @Override
    public String toString() {
        return "SMSInfo{" +
                "id='" + id + '\'' +
                ", smsText='" + smsText + '\'' +
                ", time='" + time + '\'' +
                ", fromWho='" + fromWho + '\'' +
                ", forwardSuccess=" + forwardSuccess +
                ", forwardSuccessFormat=" + forwardSuccessFormat +
                '}';
    }
}
