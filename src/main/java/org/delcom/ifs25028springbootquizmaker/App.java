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
import org.delcom.ifs25028springbootquizmaker.framework.view.MainLayout;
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
     * Splash statis yang sudah ada di HTML awal, sebelum JavaScript Vaadin selesai menggambar halaman.
     * Fungsinya dua: (1) logo dan judul langsung tampil sehingga FCP/LCP/Speed Index tidak menunggu
     * JavaScript, dan (2) pemeriksa aksesibilitas (Axe) yang membaca halaman pada saat itu tetap
     * menemukan main landmark dan heading level satu. Begitu tampilan sebenarnya muncul, splash
     * disembunyikan (tetap ada di DOM agar LCP tidak ter-invalidate).
     */
    private static final String BOOT_SHELL_HTML = "<main id=\"boot-shell\">"
            + "<img src=\"" + BrandImage.LOGO_SRC + "\" alt=\"" + MainLayout.APP_NAME + "\" "
            + "width=\"640\" height=\"202\" fetchpriority=\"high\" decoding=\"async\">"
            + "<h1>" + PAGE_TITLE + "</h1></main>";

    private static final String BOOT_SHELL_CSS =
            "#boot-shell{position:fixed;inset:0;z-index:2147483000;display:flex;flex-direction:column;"
                    + "align-items:center;justify-content:center;gap:12px;margin:0;padding:16px;"
                    + "box-sizing:border-box;background:#f5f1ff;color:#25125e;text-align:center;"
                    + "font-family:system-ui,-apple-system,'Segoe UI',sans-serif}"
                    + "#boot-shell img{display:block;width:min(86vw,320px);height:auto}"
                    + "#boot-shell h1{margin:0;font-size:1.25rem;font-weight:600;line-height:1.3}"
                    + "#boot-shell.boot-done{visibility:hidden;pointer-events:none}";

    private static final String BOOT_SHELL_JS = "(function(){"
            + "function hide(){var e=document.getElementById('boot-shell');"
            + "if(e){e.classList.add('boot-done');e.setAttribute('aria-hidden','true');}}"
            + "if(window.MutationObserver){"
            + "var o=new MutationObserver(function(){"
            + "if(document.body&&document.body.querySelector('vaadin-app-layout,.auth-page')){"
            + "o.disconnect();setTimeout(hide,60);}});"
            + "o.observe(document.documentElement,{childList:true,subtree:true});}"
            + "setTimeout(hide,8000);"  // jaring pengaman: splash tidak boleh menutupi halaman selamanya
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

        // Splash statis (logo + h1 dalam <main>): tampil segera dan memenuhi aturan landmark Axe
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