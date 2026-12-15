package org.delcom.ifs25028springbootquizmaker;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.TargetElement;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.LoadDependenciesOnStartup;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import java.util.Map;
import org.delcom.ifs25028springbootquizmaker.framework.view.BrandImage;
import org.delcom.ifs25028springbootquizmaker.framework.view.LoginView;
import org.delcom.ifs25028springbootquizmaker.framework.view.RegisterView;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
// Hanya komponen halaman masuk/daftar yang dimuat di awal; view lain dimuat saat dibuka
@LoadDependenciesOnStartup({LoginView.class, RegisterView.class})
@PWA(name = "OtakOn - Nyalakan Otakmu!", shortName = "OtakOn", iconPath = "icons/icon.png",
     backgroundColor = "#F5F1FF", themeColor = "#6A3DF0")
public class App implements AppShellConfigurator {

    private static final String DESCRIPTION = "OtakOn adalah aplikasi kuis online: buat kuis sendiri "
            + "atau generate dengan AI, kerjakan, lalu pantau riwayat nilaimu.";

    private static final String PAGE_TITLE = "OtakOn - Nyalakan Otakmu!";

    /**
     * Kerangka HTML statis yang sudah ada sebelum JavaScript Vaadin selesai menggambar halaman.
     * Pemeriksa aksesibilitas (Axe) kadang membaca halaman pada saat itu, ketika body masih kosong,
     * sehingga melaporkan "tidak ada main landmark" dan "tidak ada heading level satu". Kerangka ini
     * hanya terbaca oleh pembaca layar/mesin (disembunyikan secara visual) dan dihapus otomatis begitu
     * tampilan sebenarnya muncul, jadi tidak ada main/h1 ganda.
     */
    private static final String BOOT_SHELL_HTML =
            "<main id=\"boot-shell\"><h1>" + PAGE_TITLE + "</h1><p>Memuat aplikasi...</p></main>";

    private static final String BOOT_SHELL_CSS =
            "#boot-shell{position:absolute;width:1px;height:1px;margin:-1px;padding:0;border:0;"
                    + "overflow:hidden;clip-path:inset(50%);white-space:nowrap}";

    private static final String BOOT_SHELL_JS = "(function(){"
            + "function done(){var e=document.getElementById('boot-shell');if(e){e.remove();}}"
            + "if(window.MutationObserver){"
            + "var o=new MutationObserver(function(){"
            + "if(document.body&&document.body.querySelector('vaadin-app-layout,.auth-page')){done();o.disconnect();}});"
            + "o.observe(document.documentElement,{childList:true,subtree:true});}"
            + "setTimeout(done,15000);"
            + "})();";

    /**
     * Ikon tab browser. SVG dengan sizes="any" dipilih browser lebih dulu daripada ikon bawaan
     * Vaadin; "?v=" memaksa browser membuang ikon lama dari cache.
     */
    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "/img/favicon.svg?v=3", "any");
        settings.addFavIcon("icon", "/img/favicon.png?v=3", "64x64");
        settings.addLink("apple-touch-icon", "/icons/icon-192.png?v=3");

        // Aksesibilitas: judul dokumen sudah ada di HTML awal (aturan Axe "document-title")
        settings.setPageTitle(PAGE_TITLE);

        // Aksesibilitas: main landmark + heading level satu sudah ada di HTML awal
        settings.addInlineWithContents(Inline.Position.APPEND, BOOT_SHELL_CSS, Inline.Wrapping.STYLESHEET);
        settings.addInlineWithContents(Inline.Position.APPEND, BOOT_SHELL_JS, Inline.Wrapping.JAVASCRIPT);
        settings.addInlineWithContents(TargetElement.BODY, Inline.Position.PREPEND, BOOT_SHELL_HTML,
                Inline.Wrapping.NONE);

        // SEO: ringkasan halaman untuk mesin pencari
        settings.addMetaTag("description", DESCRIPTION);

        // Performa: gambar terbesar di halaman masuk/daftar dimuat paralel dengan JavaScript,
        // bukan menunggu JavaScript selesai menggambar halaman (memperbaiki LCP).
        String path = settings.getRequest() == null ? null : settings.getRequest().getPathInfo();
        boolean registrationPage = path != null && path.startsWith("/register");
        String lcpImage = registrationPage ? BrandImage.MARK_SRC : BrandImage.LOGO_SRC;
        Map<String, String> imagePreloadAttributes = registrationPage
                ? Map.of("rel", "preload", "as", "image", "type", "image/webp", "fetchpriority", "high",
                        "imagesrcset", BrandImage.MARK_SRCSET)
                : Map.of("rel", "preload", "as", "image", "type", "image/webp", "fetchpriority", "high");
        settings.addLink(Inline.Position.PREPEND, lcpImage,
                imagePreloadAttributes);
        settings.addLink(Inline.Position.PREPEND, "/fonts/fredoka-latin-wght-normal.woff2?v=1",
                Map.of("rel", "preload", "as", "font", "type", "font/woff2", "crossorigin", "anonymous"));
        settings.addLink(Inline.Position.PREPEND, "/fonts/figtree-latin-wght-normal.woff2?v=1",
                Map.of("rel", "preload", "as", "font", "type", "font/woff2", "crossorigin", "anonymous"));
    }

    public static void main(String[] args) throws Exception {
        DotEnv.load(); // harus sebelum SpringApplication.run
        SpringApplication.run(App.class, args);
    }
}