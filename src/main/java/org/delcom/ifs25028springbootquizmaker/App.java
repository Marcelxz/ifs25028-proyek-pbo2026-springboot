package org.delcom.ifs25028springbootquizmaker;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PWA(name = "OtakOn - Nyalakan Otakmu!", shortName = "OtakOn", iconPath = "icons/icon.png",
     backgroundColor = "#F5F1FF", themeColor = "#6A3DF0")
public class App implements AppShellConfigurator {

    /**
     * Ikon tab browser. SVG dengan sizes="any" dipilih browser lebih dulu daripada ikon bawaan
     * Vaadin; "?v=" memaksa browser membuang ikon lama dari cache.
     */
    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "/img/favicon.svg?v=3", "any");
        settings.addFavIcon("icon", "/img/favicon.png?v=3", "64x64");
        settings.addLink("apple-touch-icon", "/icons/icon-192.png?v=3");
    }

    public static void main(String[] args) throws Exception {
        DotEnv.load(); // harus sebelum SpringApplication.run
        SpringApplication.run(App.class, args);
    }
}