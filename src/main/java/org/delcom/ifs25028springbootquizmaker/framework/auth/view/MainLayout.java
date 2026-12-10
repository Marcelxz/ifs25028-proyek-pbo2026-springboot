package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.framework.auth.AuthSession;

/**
 * Kerangka semua halaman terproteksi: header + menu avatar (Profil/Keluar) + sidebar.
 * Sekaligus penjaga login: tanpa sesi, pengguna dialihkan ke /login.
 */
@SpringComponent
@UIScope
public class MainLayout extends AppLayout implements BeforeEnterObserver {

    public static final String APP_NAME = "OtakOn";
    public static final String SLOGAN = "Nyalakan Otakmu!";

    private final AuthSession authSession;
    private final HorizontalLayout navbarContent = new HorizontalLayout();
    private final VerticalLayout drawerContent = new VerticalLayout();

    public MainLayout(AuthSession authSession) {
        this.authSession = authSession;

        // sidebar tertutup sejak awal; dibuka lewat ikon tiga garis
        setDrawerOpened(false);

        navbarContent.setWidthFull();
        // landmark halaman (aksesibilitas): navbar = banner, sidebar = navigasi, isi halaman = main
        navbarContent.getElement().setAttribute("role", "banner");
        navbarContent.setAlignItems(FlexComponent.Alignment.CENTER);

        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Buka atau tutup menu");

        drawerContent.setPadding(true);
        drawerContent.setSpacing(false);
        drawerContent.addClassName("drawer-content");
        drawerContent.getElement().setAttribute("role", "navigation");
        drawerContent.getElement().setAttribute("aria-label", "Menu utama");

        addToNavbar(toggle, navbarContent);
        addToDrawer(drawerContent);
    }

    /** Isi setiap halaman dijadikan landmark utama (main) agar terbaca benar oleh pembaca layar. */
    @Override
    public void showRouterLayoutContent(HasElement content) {
        super.showRouterLayoutContent(content);
        if (content != null) {
            content.getElement().setAttribute("role", "main");
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User user = authSession.currentUser();
        if (user == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        render(user);
    }

    /** Dipanggil ProfileView setelah nama/foto berubah, supaya header ikut berubah. */
    public void refreshUser() {
        User user = authSession.currentUser();
        if (user != null) {
            render(user);
        }
    }

    private void render(User user) {
        Span spacer = new Span();
        Span name = new Span(user.getFullName());
        name.addClassName("user-name");

        Avatar avatar = new Avatar(user.getFullName());
        if (user.getPhotoPath() != null) {
            avatar.setImage("/uploads/" + user.getPhotoPath());
        }
        MenuBar menuBar = new MenuBar();
        menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
        MenuItem root = menuBar.addItem(avatar);
        root.getSubMenu().addItem("Profil", event -> UI.getCurrent().navigate(ProfileView.class));
        root.getSubMenu().addItem("Keluar", event -> logout());

        navbarContent.removeAll();
        navbarContent.add(brand(), spacer);
        if (user.isAdmin()) {
            Span badge = new Span("Admin");
            badge.addClassName("role-badge");
            navbarContent.add(badge);
        }
        navbarContent.add(name, menuBar);
        navbarContent.expand(spacer);

        drawerContent.removeAll();
        drawerContent.add(navLink("Kuis Saya", VaadinIcon.LIST_UL, QuizView.class));
        drawerContent.add(navLink("Riwayat", VaadinIcon.TIME_BACKWARD, HistoryView.class));
        if (user.isAdmin()) {
            drawerContent.add(section("Admin"));
            drawerContent.add(navLink("Pengguna", VaadinIcon.USERS, UsersView.class));
        }
        drawerContent.add(drawerSign());
    }

    /** Logo + nama aplikasi; diklik menuju dashboard utama. */
    private Component brand() {
        // logo penuh di layar lebar, hanya maskot di layar sempit (diatur styles.css)
        Image full = BrandImage.logo(APP_NAME + " - " + SLOGAN);
        full.addClassName("brand-full");
        Image mark = BrandImage.mark(APP_NAME);
        mark.addClassName("brand-mark");

        RouterLink link = new RouterLink();
        link.setRoute(QuizView.class);
        link.add(full, mark);
        link.addClassName("brand");
        link.getElement().setAttribute("aria-label", APP_NAME + ", ke halaman utama");
        return link;
    }

    /** Penutup sidebar: maskot dan slogan. */
    private Div drawerSign() {
        Image mark = BrandImage.mark("");
        mark.getElement().setAttribute("aria-hidden", "true");
        Div sign = new Div(mark, new Span(SLOGAN));
        sign.addClassName("drawer-sign");
        return sign;
    }

    private Span section(String text) {
        Span label = new Span(text);
        label.addClassName("nav-section");
        return label;
    }

    private RouterLink navLink(String text, VaadinIcon icon, Class<? extends Component> target) {
        RouterLink link = new RouterLink();
        link.setRoute(target);
        link.add(icon.create(), new Span(text));
        link.addClassName("nav-link");
        return link;
    }

    private void logout() {
        authSession.logout();
        UI.getCurrent().navigate(LoginView.class);
    }
}