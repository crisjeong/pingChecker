package com.pingchecker.controller;

import com.pingchecker.domain.PingTarget;
import com.pingchecker.repository.PingResultRepository;
import com.pingchecker.repository.PingTargetRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final PingTargetRepository targetRepository;
    private final PingResultRepository resultRepository;

    public DashboardController(PingTargetRepository targetRepository, PingResultRepository resultRepository) {
        this.targetRepository = targetRepository;
        this.resultRepository = resultRepository;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        List<PingTarget> targets = targetRepository.findAll();

        // 각 타겟의 최신 결과 조회
        Map<Long, Object> latestResults = new HashMap<>();
        for (PingTarget target : targets) {
            resultRepository.findLatestByTargetId(target.getId())
                    .ifPresent(result -> latestResults.put(target.getId(), result));
        }

        model.addAttribute("targets", targets);
        model.addAttribute("latestResults", latestResults);
        model.addAttribute("pingTypes", PingTarget.PingType.values());

        return "index";
    }
}
