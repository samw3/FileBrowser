package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.ui.tree.StructureTreeModel

class AddFolderAction(
    private val state: FileBrowserState,
    private val treeModel: StructureTreeModel<*>
) : AnAction("Add Folder", "Add a folder to the file browser", AllIcons.General.Add), DumbAware {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
        descriptor.title = "Select Folder"
        val folder = FileChooser.chooseFile(descriptor, project, null) ?: return
        state.addFolder(folder.path)
        treeModel.invalidateAsync()
    }
}
