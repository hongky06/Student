package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.model.RescheduleLog;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.StayRepository;
import com.pawcare.repository.RescheduleLogRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Stay> listStays(String statusFilter, String petNameFilter) {
    List<Stay> stays = stayRepository.findAllByOrderByIdAsc();
    if (statusFilter != null && !statusFilter.isEmpty()) {
      StayStatus targetStatus;
      try {
        targetStatus = StayStatus.valueOf(statusFilter.trim().toUpperCase());
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
      stays = stays.stream().filter(stay -> stay.getStatus() == targetStatus).toList();
    }
    if (petNameFilter != null && !petNameFilter.trim().isEmpty()) {
      String needle = petNameFilter.trim().toLowerCase();
      stays = stays.stream()
          .filter(stay -> stay.getPetName().toLowerCase().contains(needle))
          .toList();
    }
    return stays;
  }

  public Stay cancelStay(Long stayId) {
    Stay stay = findStay(stayId);
    requireStatus(stay, StayStatus.BOOKED, "cancelled");
    stay.setStatus(StayStatus.CANCELLED);
    return stayRepository.save(stay);
  }

  public Stay findStayOrThrow(Long stayId) {
    return findStay(stayId);
  }

  @Transactional
  public Map<String, Object> rescheduleStay(Long stayId, String rawNewDate) {
    LocalDate newDate = parseStrictDate(rawNewDate, "newDate");
    LocalDate today = getToday();
    Stay stay = findStay(stayId);
    requireStatus(stay, StayStatus.BOOKED, "rescheduled");
    if (newDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot reschedule to a date in the past");
    }
    if (newDate.equals(stay.getCheckInDate())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate must differ from current checkInDate");
    }
    if (stay.getRescheduleCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit (2) reached");
    }

    long daysBefore = ChronoUnit.DAYS.between(today, stay.getCheckInDate());
    if (daysBefore < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot reschedule a stay whose check-in date has passed");
    }

    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        newDate, stay.getKennelType(), StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels of this type on the new date");
    }

    int fee = daysBefore >= 3 ? 0 : (daysBefore >= 1 ? roundPercent(stay.getTotalPrice(), 15)
        : roundPercent(stay.getTotalPrice(), 30));
    LocalDate oldDate = stay.getCheckInDate();
    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay savedStay = stayRepository.save(stay);

    RescheduleLog log = new RescheduleLog();
    log.setStayId(stayId);
    log.setOldDate(oldDate);
    log.setNewDate(newDate);
    log.setDaysBefore((int) daysBefore);
    log.setFee(fee);
    log.setCreatedAt(today);
    rescheduleLogRepository.save(log);

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("stay", savedStay);
    response.put("fee", fee);
    response.put("history", rescheduleLogRepository.findByStayIdOrderByIdAsc(stayId));
    return response;
  }

  public List<RescheduleLog> getHistory(Long stayId) {
    findStay(stayId);
    return rescheduleLogRepository.findByStayIdOrderByIdAsc(stayId);
  }

  @Transactional
  public Stay completeStay(Long stayId, CompleteStayRequest request) {
    Stay stay = findStay(stayId);
    requireStatus(stay, StayStatus.BOOKED, "completed");
    if (stay.getCheckInDate().isAfter(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Stay has not reached check-in date");
    }

    String loyaltyCode = request == null || request.getLoyaltyCode() == null
        ? "" : request.getLoyaltyCode().trim();
    int discount = 0;
    if (!loyaltyCode.isEmpty()) {
      if (!"PAW10".equals(loyaltyCode)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid loyaltyCode");
      }
      if (stay.getNights() < 2) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "PAW10 requires at least 2 nights");
      }
      discount = Math.min(roundPercent(stay.getTotalPrice(), 10), 100000);
    }
    stay.setDiscount(discount);
    stay.setFinalAmount(stay.getTotalPrice() + stay.getTotalFee() - discount);
    stay.setStatus(StayStatus.COMPLETED);
    stay.setCompletedDate(getToday());
    return stayRepository.save(stay);
  }

  public Map<String, Object> getDailyReport(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    long smallBooked = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        date, KennelType.SMALL, StayStatus.BOOKED);
    long largeBooked = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        date, KennelType.LARGE, StayStatus.BOOKED);
    List<Stay> completed = stayRepository.findByCompletedDateAndStatus(date, StayStatus.COMPLETED);

    int totalPrice = completed.stream().mapToInt(Stay::getTotalPrice).sum();
    int totalFee = completed.stream().mapToInt(Stay::getTotalFee).sum();
    int discount = completed.stream().mapToInt(Stay::getDiscount).sum();
    int finalAmount = completed.stream().mapToInt(Stay::getFinalAmount).sum();

    Map<String, Object> capacity = new LinkedHashMap<>();
    capacity.put("SMALL", Map.of("booked", smallBooked, "available", Math.max(0, 4 - smallBooked)));
    capacity.put("LARGE", Map.of("booked", largeBooked, "available", Math.max(0, 4 - largeBooked)));

    Map<String, Object> revenue = new LinkedHashMap<>();
    revenue.put("count", completed.size());
    revenue.put("totalPrice", totalPrice);
    revenue.put("totalFee", totalFee);
    revenue.put("discount", discount);
    revenue.put("finalAmount", finalAmount);

    Map<String, Object> report = new LinkedHashMap<>();
    report.put("date", date.toString());
    report.put("capacity", capacity);
    report.put("revenue", revenue);
    return report;
  }

  private Stay findStay(Long stayId) {
    return stayRepository.findById(stayId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
  }

  private void requireStatus(Stay stay, StayStatus required, String action) {
    if (stay.getStatus() != required) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be " + action);
    }
  }

  private int roundPercent(int amount, int percent) {
    return (int) Math.round(amount * percent / 100.0);
  }

  public Stay createStay(CreateStayRequest request) {
    if (request == null || request.getPetName() == null || request.getPetName().isBlank()
        || request.getOwnerName() == null || request.getOwnerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName and ownerName are required");
    }
    KennelType kennelType;
    try {
      kennelType = KennelType.valueOf(request.getKennelType());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a date in the past");
    }
    if (request.getNights() == null || request.getNights() < 1 || request.getNights() > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "nights must be between 1 and 30");
    }
    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        checkInDate, kennelType, StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for this date");
    }

    Stay stay = new Stay();
    stay.setPetName(request.getPetName().trim());
    stay.setOwnerName(request.getOwnerName().trim());
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(request.getNights());
    stay.setTotalPrice(kennelType.getPricePerNight() * request.getNights());
    stay.setStatus(StayStatus.BOOKED);
    return stayRepository.save(stay);
  }
}
