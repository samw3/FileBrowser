package com.samwashburn.filebrowser

import com.intellij.ide.util.treeView.AbstractTreeNode
import com.intellij.ide.util.treeView.NodeRenderer
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.DoubleClickListener
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.tree.AsyncTreeModel
import com.intellij.ui.tree.StructureTreeModel
import com.intellij.ui.treeStructure.Tree
import com.intellij.util.ui.tree.TreeUtil
import java.awt.BorderLayout
import java.awt.event.MouseEvent
import javax.swing.JPanel
import javax.swing.tree.TreeSelectionModel

class FileBrowserToolWindowFactory : ToolWindowFactory, DumbAware {

    override fun shouldBeAvailable(project: Project) = true

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val state = FileBrowserState.getInstance(project)
        val treeStructure = FileBrowserTreeStructure(project, state)
        val treeModel = StructureTreeModel(treeStructure, project)
        val asyncTreeModel = AsyncTreeModel(treeModel, project)
        val tree = Tree(asyncTreeModel)

        tree.isRootVisible = false
        tree.cellRenderer = NodeRenderer()
        tree.selectionModel.selectionMode = TreeSelectionModel.SINGLE_TREE_SELECTION

        // Double-click to open files in the editor
        object : DoubleClickListener() {
            override fun onDoubleClick(event: MouseEvent): Boolean {
                val treePath = tree.getPathForLocation(event.x, event.y) ?: return false
                val userObject = TreeUtil.getUserObject(treePath.lastPathComponent)
                if (userObject is AbstractTreeNode<*>) {
                    val vf = userObject.value as? VirtualFile ?: return false
                    if (!vf.isDirectory) {
                        OpenFileDescriptor(project, vf).navigate(true)
                        return true
                    }
                }
                return false
            }
        }.installOn(tree)

        // Toolbar with Add/Remove actions
        val actionGroup = DefaultActionGroup().apply {
            add(AddFolderAction(state, treeModel))
            add(RemoveFolderAction(state, treeModel, tree))
        }
        val toolbar = ActionManager.getInstance()
            .createActionToolbar("FileBrowserToolbar", actionGroup, true)
        toolbar.targetComponent = tree

        // Assemble the panel
        val panel = JPanel(BorderLayout())
        panel.add(toolbar.component, BorderLayout.NORTH)
        panel.add(ScrollPaneFactory.createScrollPane(tree), BorderLayout.CENTER)

        val content = toolWindow.contentManager.factory.createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
    }
}
