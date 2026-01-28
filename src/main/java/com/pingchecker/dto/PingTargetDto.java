package com.pingchecker.dto;

import com.pingchecker.domain.PingTarget;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class PingTargetDto {

    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Host is required")
    private String host;

    @NotNull(message = "Port is required")
    @Positive(message = "Port must be positive")
    private Integer port;

    private PingTarget.PingType type = PingTarget.PingType.TCP;

    private Boolean enabled = true;

    // Convert from Entity
    public static PingTargetDto fromEntity(PingTarget entity) {
        PingTargetDto dto = new PingTargetDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setHost(entity.getHost());
        dto.setPort(entity.getPort());
        dto.setType(entity.getType());
        dto.setEnabled(entity.getEnabled());
        return dto;
    }

    // Convert to Entity
    public PingTarget toEntity() {
        PingTarget entity = new PingTarget();
        entity.setId(this.id);
        entity.setName(this.name);
        entity.setHost(this.host);
        entity.setPort(this.port);
        entity.setType(this.type);
        entity.setEnabled(this.enabled);
        return entity;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public PingTarget.PingType getType() {
        return type;
    }

    public void setType(PingTarget.PingType type) {
        this.type = type;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
