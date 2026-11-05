package io.github.lucasbp.datagriptoolkit.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import javax.swing.*;

final class ManagementPages extends JTabbedPane {
    record Page(String title, Supplier<ConnectionWorkspace.View> create) {}
    private final List<Page> pages;
    private final List<ConnectionWorkspace.View> loaded;
    private boolean changing;
    private boolean disposed;

    ManagementPages(List<Page> pages) {
        this.pages = List.copyOf(pages);
        loaded = new ArrayList<>(java.util.Collections.nCopies(pages.size(), null));
        changing = true;
        for (var page : pages) addTab(page.title(), new JPanel());
        changing = false;
        addChangeListener(event -> loadSelected());
        loadSelected();
    }

    private void loadSelected() {
        int index = getSelectedIndex();
        if (disposed || changing || index < 0 || index >= pages.size() || loaded.get(index) != null) return;
        changing = true;
        try {
            var view = Objects.requireNonNull(pages.get(index).create().get());
            setComponentAt(index, view.component());
            loaded.set(index, view);
        } catch (RuntimeException problem) {
            var body = new JPanel(new BorderLayout(0, 12));
            body.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
            body.add(new JLabel("This page could not be opened. Check the connection and try again."), BorderLayout.NORTH);
            var controls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
            var retry = new JButton("Retry opening page");
            retry.addActionListener(event -> loadSelected());
            controls.add(retry);
            body.add(controls, BorderLayout.CENTER);
            setComponentAt(index, body);
        } finally { changing = false; }
    }

    void dispose() {
        if (disposed) return;
        disposed = true;
        for (var view : loaded) if (view != null) view.dispose().run();
        loaded.clear();
    }
}
