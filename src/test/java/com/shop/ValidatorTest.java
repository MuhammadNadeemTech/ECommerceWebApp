package com.shop;

import static org.junit.jupiter.api.Assertions.*;

import com.shop.util.AppException;
import com.shop.util.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ValidatorTest {

    @Test
    void phoneIsFormatted() {
        assertEquals("0300-1234567", Validator.phone("03001234567"));
        assertEquals("0300-1234567", Validator.phone("0300-1234567"));
    }

    @Test
    void badPhoneIsRejected() {
        AppException e = assertThrows(AppException.class, () -> Validator.phone("12345"));
        assertEquals(400, e.getStatus());
    }

    @Test
    void emailIsLowercased() {
        assertEquals("ali@example.com", Validator.email("  Ali@Example.COM "));
    }

    @Test
    void badEmailIsRejected() {
        assertThrows(AppException.class, () -> Validator.email("ali.example.com"));
    }

    @Test
    void nameWithHtmlIsRejected() {
        assertThrows(AppException.class, () -> Validator.personName("<script>", "Name"));
    }

    @Test
    void shortPasswordIsRejected() {
        assertThrows(AppException.class, () -> Validator.password("12345"));
        assertEquals("123456", Validator.password("123456"));
    }

    @Test
    void priceMustBePositive() {
        assertThrows(AppException.class, () -> Validator.price(BigDecimal.ZERO));
        assertEquals(new BigDecimal("999.00"), Validator.price(new BigDecimal("999")));
    }

    @Test
    void optionalTextBecomesNull() {
        assertNull(Validator.optionalText("   ", "Note", 100));
    }
}
