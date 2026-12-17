package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.html.Image;

/**
 * Gambar merek OtakOn. Berformat WebP kecil dan selalu diberi width/height eksplisit supaya
 * browser menyisihkan ruangnya sebelum gambar selesai dimuat (mencegah layout shift).
 */
public final class BrandImage {

    public static final String MARK_SRC = "/img/otakon-mark.webp?v=1";
    public static final String MARK_SRCSET = "/img/otakon-mark-small.webp?v=1 1x, " + MARK_SRC + " 2x";
    public static final String LOGO_SRC = "/img/otakon-logo.webp?v=1";

    private static final int MARK_WIDTH = 213;
    private static final int MARK_HEIGHT = 192;
    private static final int LOGO_WIDTH = 640;
    private static final int LOGO_HEIGHT = 202;

    private BrandImage() {
    }

    /** Maskot awan. */
    public static Image mark(String alt) {
        Image image = create(MARK_SRC, alt, MARK_WIDTH, MARK_HEIGHT);
        image.getElement().setAttribute("srcset", MARK_SRCSET);
        return image;
    }

    /** Logo penuh (maskot + tulisan OtakOn). */
    public static Image logo(String alt) {
        return create(LOGO_SRC, alt, LOGO_WIDTH, LOGO_HEIGHT);
    }

    private static Image create(String src, String alt, int width, int height) {
        Image image = new Image(src, alt);
        image.getElement().setAttribute("width", String.valueOf(width));
        image.getElement().setAttribute("height", String.valueOf(height));
        image.getElement().setAttribute("decoding", "async");
        return image;
    }
}
