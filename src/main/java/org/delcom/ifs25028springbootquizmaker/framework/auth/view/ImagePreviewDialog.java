package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;

/**
 * Modal preview gambar. Klik gambar untuk toggle zoom 1.0x dan 1.8x;
 * tombol Perkecil/Perbesar/Tutup ada di footer sebelah kanan.
 */
public class ImagePreviewDialog extends Dialog {

    private static final double MIN_SCALE = 0.5;
    private static final double MAX_SCALE = 3.0;
    private static final double STEP = 0.25;
    private static final double ZOOMED = 1.8;

    private final Image image;
    private double scale = 1.0;

    public ImagePreviewDialog(String title, String imageUrl) {
        setHeaderTitle(title);
        setWidth("min(92vw, 900px)");

        image = new Image(imageUrl, title);
        image.addClassName("preview-image");
        image.addClickListener(event -> applyScale(scale > 1.0 ? 1.0 : ZOOMED));

        Div viewport = new Div(image);
        viewport.addClassName("preview-viewport");
        add(viewport);

        Button zoomOut = new Button("Perkecil", event -> applyScale(scale - STEP));
        Button zoomIn = new Button("Perbesar", event -> applyScale(scale + STEP));
        Button close = new Button("Tutup", event -> close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(zoomOut, zoomIn, close);

        applyScale(1.0);
    }

    /** Lebar gambar diubah (bukan transform) supaya area scroll ikut membesar. */
    private void applyScale(double target) {
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, target));
        image.getStyle().set("width", Math.round(scale * 100) + "%");
    }
}