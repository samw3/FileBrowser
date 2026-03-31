package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.ide.projectView.PresentationData
import com.intellij.ide.projectView.TreeStructureProvider
import com.intellij.ide.util.treeView.AbstractTreeNode
import com.intellij.ide.util.treeView.AbstractTreeStructureBase
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile

private val FILE_COMPARATOR: Comparator<VirtualFile> =
    compareBy({ !it.isDirectory }, { it.name.lowercase() })

class FileBrowserTreeStructure(
    project: Project,
    private val state: FileBrowserState
) : AbstractTreeStructureBase(project) {

    private val root = RootNode(myProject, state)
    override fun getRootElement(): Any = root

    override fun getProviders(): List<TreeStructureProvider>? = null

    override fun commit() {}

    override fun hasSomethingToCommit(): Boolean = false
}

class RootNode(
    project: Project,
    private val state: FileBrowserState
) : AbstractTreeNode<String>(project, "FileBrowserRoot") {

    override fun getChildren(): Collection<AbstractTreeNode<*>> {
        val proj = project ?: return emptyList()
        return state.getFolderPaths().mapNotNull { path ->
            LocalFileSystem.getInstance().findFileByPath(path)?.let { vf ->
                RootFolderNode(proj, vf)
            }
        }
    }

    override fun update(presentation: PresentationData) {
        // Invisible root — no presentation needed
    }
}

class RootFolderNode(
    project: Project,
    private val virtualFile: VirtualFile
) : AbstractTreeNode<VirtualFile>(project, virtualFile) {

    override fun getChildren(): Collection<AbstractTreeNode<*>> {
        if (!virtualFile.isValid) return emptyList()
        val proj = project ?: return emptyList()
        return virtualFile.children
            .sortedWith(FILE_COMPARATOR)
            .map { FileOrDirNode(proj, it) }
    }

    override fun update(presentation: PresentationData) {
        if (!virtualFile.isValid) return
        presentation.presentableText = virtualFile.name
        presentation.setIcon(AllIcons.Nodes.Folder)
        presentation.tooltip = virtualFile.path
    }
}

class FileOrDirNode(
    project: Project,
    private val virtualFile: VirtualFile
) : AbstractTreeNode<VirtualFile>(project, virtualFile) {

    override fun getChildren(): Collection<AbstractTreeNode<*>> {
        if (!virtualFile.isValid) return emptyList()
        if (!virtualFile.isDirectory) return emptyList()
        val proj = project ?: return emptyList()
        return virtualFile.children
            .sortedWith(FILE_COMPARATOR)
            .map { FileOrDirNode(proj, it) }
    }

    override fun update(presentation: PresentationData) {
        if (!virtualFile.isValid) return
        presentation.presentableText = virtualFile.name
        if (virtualFile.isDirectory) {
            presentation.setIcon(AllIcons.Nodes.Folder)
        } else {
            presentation.setIcon(virtualFile.fileType.icon)
        }
    }

    override fun isAlwaysLeaf(): Boolean = !virtualFile.isDirectory
}
