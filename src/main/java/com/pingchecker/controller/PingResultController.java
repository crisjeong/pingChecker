package com.pingchecker.controller;

import com.pingchecker.domain.PingResult;
import com.pingchecker.domain.PingTarget;
import com.pingchecker.dto.PingResultDto;
import com.pingchecker.repository.PingResultRepository;
import com.pingchecker.repository.PingTargetRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/results")
public class PingResultController {

    private final PingResultRepository resultRepository;
    private final PingTargetRepository targetRepository;

    public PingResultController(PingResultRepository resultRepository, PingTargetRepository targetRepository) {
        this.resultRepository = resultRepository;
        this.targetRepository = targetRepository;
    }

    @GetMapping
    public List<PingResultDto> getAllResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("checkedAt").descending());
        return resultRepository.findAll(pageable).stream()
                .map(PingResultDto::fromEntity)
                .collect(Collectors.toList());
    }

    @GetMapping("/target/{targetId}")
    public ResponseEntity<List<PingResultDto>> getResultsByTarget(
            @PathVariable Long targetId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        return targetRepository.findById(targetId)
                .map(target -> {
                    PageRequest pageable = PageRequest.of(page, size, Sort.by("checkedAt").descending());
                    Page<PingResult> results = resultRepository.findByTargetOrderByCheckedAtDesc(target, pageable);
                    List<PingResultDto> dtos = results.stream()
                            .map(PingResultDto::fromEntity)
                            .collect(Collectors.toList());
                    return ResponseEntity.ok(dtos);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/target/{targetId}/latest")
    public ResponseEntity<PingResultDto> getLatestResult(@PathVariable Long targetId) {
        return resultRepository.findLatestByTargetId(targetId)
                .map(PingResultDto::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
