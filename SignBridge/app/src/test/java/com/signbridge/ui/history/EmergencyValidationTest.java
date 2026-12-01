package com.signbridge.ui.history;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EmergencyValidationTest {
    @Test
    public void validatesMedicalCardFields() {
        assertNull(EmergencyActivity.validateField("em_blood", "AB+"));
        assertNull(EmergencyActivity.validateField("em_blood", "o -"));
        assertNotNull(EmergencyActivity.validateField("em_blood", "C"));
        assertNull(EmergencyActivity.validateField("em_birth", "1990"));
        assertNotNull(EmergencyActivity.validateField("em_birth", "1850"));
        assertNotNull(EmergencyActivity.validateField("em_birth", "abc"));
        assertNull(EmergencyActivity.validateField("em_contact_phone", "0912 345 678"));
        assertNull(EmergencyActivity.validateField("em_contact_phone", "+84912345678"));
        assertNotNull(EmergencyActivity.validateField("em_contact_phone", "12345"));
        assertNull(EmergencyActivity.validateField("em_allergy", "")); // để trống là quyền của người dùng
    }
}
