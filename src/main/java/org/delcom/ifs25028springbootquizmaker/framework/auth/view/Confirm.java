package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.confirmdialog.ConfirmDialog;

/** Dialog konfirmasi yang seragam. */
final class Confirm {

    private Confirm() {
    }

    static void delete(String header, String text, Runnable onConfirm) {
        ask(header, text, "Hapus", "error primary", onConfirm);
    }

    static void ask(String header, String text, String confirmText, String buttonTheme, Runnable onConfirm) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader(header);
        dialog.setText(text);
        dialog.setCancelable(true);
        dialog.setCancelText("Batal");
        dialog.setConfirmText(confirmText);
        dialog.setConfirmButtonTheme(buttonTheme);
        dialog.addConfirmListener(event -> onConfirm.run());
        dialog.open();
    }
}