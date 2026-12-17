package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.Component;

/**
 * setId() bawaan Vaadin menaruh ID di wrapper web component, bukan di input HTML aslinya.
 * Agar alat uji otomatis (Selenium/Cypress) bisa mengisi input, ID dipasang ke elemen input native.
 */
final class InputIds {

    private InputIds() {
    }

    static void assign(Component field, String id) {
        field.getElement().executeJs(
                "let tries = 0;"
                        + "const apply = () => {"
                        + "  if (this.inputElement) { this.inputElement.id = $0; }"
                        + "  else if (tries++ < 50) { requestAnimationFrame(apply); }"
                        + "};"
                        + "apply();", id);
    }
}