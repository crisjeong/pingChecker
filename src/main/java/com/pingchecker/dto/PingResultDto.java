package com.pingchecker.dto;

import com.pingchecker.domain.PingResult;

import java.time.LocalDateTime;

public class PingResultDto {

    private Long id;
    private Long targetId;
    private String targetName;
    private String targetHost;
    private Boolean success;
    private Long responseTime;
    private LocalDateTime checkedAt;
    private String errorMessage;

    public static PingResultDto fromEntity(PingResult entity) {
        PingResultDto dto = new PingResultDto();
        dto.setId(entity.getId());
        dto.setTargetId(entity.getTarget().getId());
        dto.setTargetName(entity.getTarget().getName());
        dto.setTargetHost(entity.getTarget().getHost());
        dto.setSuccess(entity.getSuccess());
        dto.setResponseTime(entity.getResponseTime());
        dto.setCheckedAt(entity.getCheckedAt());
        dto.setErrorMessage(entity.getErrorMessage());
        return dto;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getTargetHost() {
        return targetHost;
    }

    public void setTargetHost(String targetHost) {
        this.targetHost = targetHost;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public Long getResponseTime() {
        return responseTime;
    }

    public void setResponseTime(Long responseTime) {
        this.responseTime = responseTime;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
