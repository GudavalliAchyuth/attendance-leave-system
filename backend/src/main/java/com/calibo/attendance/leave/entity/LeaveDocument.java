package com.calibo.attendance.leave.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "leave_documents", schema = "public")
public class LeaveDocument {
    @Id
    @Column(name = "leave_id")
    private Long leaveId;
    @Column(nullable = false, length = 3)
    private String extension;
    @Column(nullable = false)
    private byte[] payload;

    protected LeaveDocument() {}

    public LeaveDocument(Long leaveId, String extension, byte[] payload) {
        this.leaveId = leaveId;
        this.extension = extension;
        this.payload = payload;
    }

    public String extension() { return extension; }
    public byte[] bytes() { return payload; }
}
