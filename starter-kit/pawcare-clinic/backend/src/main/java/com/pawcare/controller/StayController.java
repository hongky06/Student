package com.pawcare.controller;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.model.Stay;
import com.pawcare.dto.RescheduleStayRequest;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.model.RescheduleLog;
import com.pawcare.service.StayService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stays")
public class StayController {
  private final StayService stayService;

  public StayController(StayService stayService) {
    this.stayService = stayService;
  }

  @GetMapping
  public Map<String, List<Stay>> listStays(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String petName) {
    return Map.of("stays", stayService.listStays(status, petName));
  }

  @PostMapping
  public ResponseEntity<Map<String, Stay>> createStay(@RequestBody CreateStayRequest request) {
    Stay created = stayService.createStay(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("stay", created));
  }

  @PatchMapping("/{stayId}/cancel")
  public Map<String, Stay> cancelStay(@PathVariable Long stayId) {
    return Map.of("stay", stayService.cancelStay(stayId));
  }

  @PatchMapping("/{stayId}/reschedule")
  public Map<String, Object> rescheduleStay(
      @PathVariable Long stayId,
      @RequestBody RescheduleStayRequest request) {
    return stayService.rescheduleStay(stayId, request == null ? null : request.getNewDate());
  }

  @GetMapping("/{stayId}/history")
  public Map<String, List<RescheduleLog>> getHistory(@PathVariable Long stayId) {
    return Map.of("history", stayService.getHistory(stayId));
  }

  @PostMapping("/{stayId}/complete")
  public Map<String, Stay> completeStay(
      @PathVariable Long stayId,
      @RequestBody(required = false) CompleteStayRequest request) {
    return Map.of("stay", stayService.completeStay(stayId, request));
  }
}
