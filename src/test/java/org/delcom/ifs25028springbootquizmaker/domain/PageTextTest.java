package org.delcom.ifs25028springbootquizmaker.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.delcom.ifs25028springbootquizmaker.domain.service.PageText;
import org.junit.jupiter.api.Test;

class PageTextTest {

    @Test
    void holdsPageNumberLabelAndText() {
        PageText page = new PageText(12, "Slide 12", "isi slide");

        assertEquals(12, page.number());
        assertEquals("Slide 12", page.label());
        assertEquals("isi slide", page.text());
    }
}