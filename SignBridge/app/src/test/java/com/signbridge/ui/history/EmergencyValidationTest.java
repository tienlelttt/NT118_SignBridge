package com.signbridge.ui.history;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EmergencyValidationTest {
    @Test
    public void locationLineHasMapLinkAndFlagsOldFix() {
        assertEquals("Vị trí của tôi: https://maps.google.com/?q=10.87000,106.80300 (sai số khoảng 20 m)\n",
                EmergencyActivity.locationLine(10.87, 106.803, 20.3f, 0));
        assertEquals("Vị trí của tôi 15 phút trước: https://maps.google.com/?q=-1.50000,2.00000 (sai số khoảng 1 m)\n",
                EmergencyActivity.locationLine(-1.5, 2, 0f, 15));
    }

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
