package com.approval;

import com.approval.dto.AttachmentDTO;
import com.approval.dto.BusinessTripDTO;
import com.approval.dto.PettyCashDTO;
import com.approval.dto.TripExpenseDTO;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApprovalValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void cashMustBePositiveAndFitTheDatabase() {
        var cash = new PettyCashDTO();
        cash.setReason("备用金测试");
        for (String amount : List.of("-1", "0", "12.345", "100000000")) {
            cash.setAmount(new BigDecimal(amount));
            assertFalse(validator.validate(cash).isEmpty());
        }
        cash.setAmount(new BigDecimal("3000.01"));
        assertTrue(validator.validate(cash).isEmpty());
    }

    @Test
    void nestedExpenseAndAttachmentValidation() {
        var trip = new BusinessTripDTO();
        trip.setReason("出差测试");
        trip.setStartDate(LocalDate.now());
        trip.setEndDate(LocalDate.now());
        trip.setStartPlace("杭州");
        trip.setDestination("婺源");
        var expense = new TripExpenseDTO();
        trip.setExpenses(List.of(expense));
        assertFalse(validator.validate(trip).isEmpty());
        expense.setExpenseType("交通费");
        expense.setAmount(BigDecimal.TEN);
        var file = new AttachmentDTO();
        file.setFileName("车票.pdf");
        file.setUrl("file:///test.pdf");
        expense.setAttachments(List.of(file));
        assertFalse(validator.validate(trip).isEmpty());
        file.setUrl("https://example.org/test.pdf");
        assertTrue(validator.validate(trip).isEmpty());
        expense.setAttachments(List.of(file, file, file, file));
        assertFalse(validator.validate(trip).isEmpty());
    }
}
