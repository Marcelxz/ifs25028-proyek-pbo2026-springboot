package org.delcom.ifs25028springbootquizmaker.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

/** Kartu konten halaman (gaya ada di styles.css). */
public class PageCard extends Div {

    public PageCard(Component... content) {
        addClassName("page-card");
        add(content);
    }
}