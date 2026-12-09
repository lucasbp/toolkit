package io.github.lucasbp.datagriptoolkit.ui;

import com.intellij.openapi.fileEditor.impl.EditorTabTitleProvider;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.HtmlChunk;
import com.intellij.openapi.vfs.VirtualFile;

public final class ManagementTabTitleProvider implements EditorTabTitleProvider {
    @Override public String getEditorTabTitle(Project project, VirtualFile file) {
        if (!(file instanceof ManagementFile management)) return null;
        if (management.connectionId == null) return "Server Management";
        String name = file.getName();
        if (name.startsWith("Server · ")) name = name.substring("Server · ".length());
        var points = name.codePoints().toArray();
        if (points.length > 36) name = new String(points, 0, 23) + "…" + new String(points, points.length - 12, 12);
        return "Server [" + name + "]";
    }

    @Override public HtmlChunk getEditorTabTooltipHtml(Project project, VirtualFile file) {
        return file instanceof ManagementFile ? HtmlChunk.text(file.getName()) : null;
    }
}
