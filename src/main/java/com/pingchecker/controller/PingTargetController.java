package com.pingchecker.controller;

import com.pingchecker.domain.PingTarget;
import com.pingchecker.dto.PingTargetDto;
import com.pingchecker.repository.PingTargetRepository;
import com.pingchecker.service.PingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/targets")
public class PingTargetController {

    private final PingTargetRepository targetRepository;
    private final PingService pingService;

    public PingTargetController(PingTargetRepository targetRepository, PingService pingService) {
        this.targetRepository = targetRepository;
        this.pingService = pingService;
    }

    @GetMapping
    public List<PingTargetDto> getAllTargets() {
        return targetRepository.findAll().stream()
                .map(PingTargetDto::fromEntity)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PingTargetDto> getTarget(@PathVariable Long id) {
        return targetRepository.findById(id)
                .map(PingTargetDto::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<PingTargetDto> createTarget(@Valid @RequestBody PingTargetDto dto) {
        PingTarget target = dto.toEntity();
        target.setId(null);
        PingTarget saved = targetRepository.save(target);
        return ResponseEntity.status(HttpStatus.CREATED).body(PingTargetDto.fromEntity(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PingTargetDto> updateTarget(@PathVariable Long id, @Valid @RequestBody PingTargetDto dto) {
        return targetRepository.findById(id)
                .map(existing -> {
                    existing.setName(dto.getName());
                    existing.setHost(dto.getHost());
                    existing.setPort(dto.getPort());
                    existing.setType(dto.getType());
                    existing.setEnabled(dto.getEnabled());
                    PingTarget updated = targetRepository.save(existing);
                    return ResponseEntity.ok(PingTargetDto.fromEntity(updated));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTarget(@PathVariable Long id) {
        if (targetRepository.existsById(id)) {
            targetRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/{id}/ping")
    public ResponseEntity<?> pingTarget(@PathVariable Long id) {
        try {
            var result = pingService.pingAndSave(id);
            return ResponseEntity.ok(com.pingchecker.dto.PingResultDto.fromEntity(result));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
