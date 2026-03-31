package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAware
import com.intellij.ui.tree.StructureTreeModel
import com.intellij.ui.treeStructure.Tree
import com.intellij.util.ui.tree.TreeUtil

class RemoveFolderAction(
    private val state: FileBrowserState,
    private val treeModel: StructureTreeModel<*>,
    private val tree: Tree
) : AnAction("Remove Folder", "Remove the selected folder from the file browser", AllIcons.General.Remove), DumbAware {

    override fun actionPerformed(e: AnActionEvent) {
        val rootFolderNode = findSelectedRootFolder() ?: return
        val path = rootFolderNode.value?.path ?: return
        state.removeFolder(path)
        treeModel.invalidateAsync()
    }

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = findSelectedRootFolder() != null
    }

    private fun findSelectedRootFolder(): RootFolderNode? {
        val path = tree.selectionPath ?: return null
        for (i in 0 until path.pathCount) {
            val userObject = TreeUtil.getUserObject(path.getPathComponent(i))
            if (userObject is RootFolderNode) return userObject
        }
        return null
    }
}
