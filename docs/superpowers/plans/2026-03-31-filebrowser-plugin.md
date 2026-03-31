# FileBrowser Plugin Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a CLion/IntelliJ plugin that provides a "File Browser" tool window for browsing a user-curated collection of external folders in a tree view.

**Architecture:** Swing-based tool window using `AbstractTreeStructureBase` with `StructureTreeModel` + `AsyncTreeModel` for the file tree. Two custom `AbstractTreeNode` subclasses (`RootFolderNode`, `FileOrDirNode`) backed by `VirtualFile`s. Persistence via a light `PersistentStateComponent` service saving to `.idea/FileBrowser.xml`. Toolbar actions for add/remove folder management.

**Tech Stack:** Kotlin, IntelliJ Platform SDK 2025.3.1, Gradle with IntelliJ Platform Gradle Plugin 2.10.5

---

## File Structure

```
src/main/kotlin/com/samwashburn/filebrowser/
  FileBrowserState.kt               -- PersistentStateComponent, stores folder paths
  FileBrowserTreeStructure.kt       -- AbstractTreeStructureBase + RootNode, RootFolderNode, FileOrDirNode
  AddFolderAction.kt                -- Toolbar action: opens directory picker, adds folder
  RemoveFolderAction.kt             -- Toolbar action: removes selected root folder
  FileBrowserToolWindowFactory.kt   -- ToolWindowFactory, wires tree + toolbar + double-click
src/main/resources/META-INF/
  plugin.xml                        -- Updated registrations
```

### Files Removed
- `src/main/kotlin/MyToolWindowFactory.kt`
- `src/main/kotlin/MyMessageBundle.kt`
- `src/main/resources/messages/MyMessageBundle.properties`

---

### Task 1: Remove Compose dependencies and placeholder code

**Files:**
- Modify: `build.gradle.kts`
- Modify: `gradle/libs.versions.toml`
- Modify: `src/main/resources/META-INF/plugin.xml`
- Delete: `src/main/kotlin/MyToolWindowFactory.kt`
- Delete: `src/main/kotlin/MyMessageBundle.kt`
- Delete: `src/main/resources/messages/MyMessageBundle.properties`

- [ ] **Step 1: Remove the compose plugin from the version catalog**

Edit `gradle/libs.versions.toml` — remove the compose plugin line:

```toml
[versions]
intellijPlatform = "2.10.5"
kotlin = "2.2.20"

[libraries]
[plugins]
intellijPlatform = { id = "org.jetbrains.intellij.platform", version.ref = "intellijPlatform" }
kotlin = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
```

- [ ] **Step 2: Remove compose from build.gradle.kts**

Edit `build.gradle.kts` — remove the compose plugin and composeUI() dependency:

```kotlin
plugins {
    id("java")
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intellijPlatform)
}

group = "com.samwashburn"
version = "1.0.0-SNAPSHOT"

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdea(providers.gradleProperty("platformVersion"))
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
    }
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
        }

        changeNotes = """
            Initial version
        """.trimIndent()
    }
}

tasks {
    wrapper {
        gradleVersion = providers.gradleProperty("gradleVersion").get()
    }
}
```

- [ ] **Step 3: Strip plugin.xml to a clean slate**

Replace the entire contents of `src/main/resources/META-INF/plugin.xml` with:

```xml
<idea-plugin>
    <id>com.samwashburn.FileBrowser</id>
    <name>FileBrowser</name>
    <vendor url="https://www.yourcompany.com">YourCompany</vendor>
    <description><![CDATA[
        Browse external folders in a dedicated tool window. Add any folder from your
        filesystem and browse its contents in a tree view, similar to the Project view.
    ]]></description>
    <depends>com.intellij.modules.platform</depends>

    <extensions defaultExtensionNs="com.intellij">
    </extensions>
</idea-plugin>
```

Key changes: dependency changed from `com.intellij.modules.compose` to `com.intellij.modules.platform`, removed `resource-bundle`, removed old `toolWindow` extension.

- [ ] **Step 4: Delete placeholder source files**

Delete these three files:
- `src/main/kotlin/MyToolWindowFactory.kt`
- `src/main/kotlin/MyMessageBundle.kt`
- `src/main/resources/messages/MyMessageBundle.properties`

- [ ] **Step 5: Create the new package directory**

```bash
mkdir -p src/main/kotlin/com/samwashburn/filebrowser
```

- [ ] **Step 6: Build to verify clean compilation**

```bash
./gradlew build
```

Expected: BUILD SUCCESSFUL. No source files to compile yet, but the Gradle config and plugin.xml should be valid.

- [ ] **Step 7: Commit**

```bash
git add build.gradle.kts gradle/libs.versions.toml src/main/resources/META-INF/plugin.xml
git add src/main/kotlin/com/samwashburn/filebrowser/
git rm src/main/kotlin/MyToolWindowFactory.kt
git rm src/main/kotlin/MyMessageBundle.kt
git rm src/main/resources/messages/MyMessageBundle.properties
git commit -m "chore: remove Compose dependencies and placeholder code"
```

---

### Task 2: Create FileBrowserState (persistence service)

**Files:**
- Create: `src/main/kotlin/com/samwashburn/filebrowser/FileBrowserState.kt`

- [ ] **Step 1: Create FileBrowserState.kt**

```kotlin
package com.samwashburn.filebrowser

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project

@Service(Service.Level.PROJECT)
@State(name = "FileBrowser", storages = [Storage("FileBrowser.xml")])
class FileBrowserState : PersistentStateComponent<FileBrowserState.State> {

    class State {
        var folderPaths: MutableList<String> = mutableListOf()
    }

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        myState = state
    }

    fun addFolder(path: String) {
        if (path !in myState.folderPaths) {
            myState.folderPaths.add(path)
        }
    }

    fun removeFolder(path: String) {
        myState.folderPaths.remove(path)
    }

    fun getFolderPaths(): List<String> = myState.folderPaths.toList()

    companion object {
        @JvmStatic
        fun getInstance(project: Project): FileBrowserState = project.service()
    }
}
```

This is a light service (no plugin.xml registration needed). The `@Service(Service.Level.PROJECT)` annotation makes it project-scoped. The `@State` annotation tells the platform to persist to `.idea/FileBrowser.xml`. The `State` class uses a plain class (not data class) with mutable properties, which is required for IntelliJ's XML serialization.

- [ ] **Step 2: Build to verify**

```bash
./gradlew build
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add src/main/kotlin/com/samwashburn/filebrowser/FileBrowserState.kt
git commit -m "feat: add FileBrowserState persistence service"
```

---

### Task 3: Create tree structure and node classes

**Files:**
- Create: `src/main/kotlin/com/samwashburn/filebrowser/FileBrowserTreeStructure.kt`

- [ ] **Step 1: Create FileBrowserTreeStructure.kt**

This file contains the tree structure and all three node types (RootNode, RootFolderNode, FileOrDirNode):

```kotlin
package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.ide.projectView.PresentationData
import com.intellij.ide.projectView.TreeStructureProvider
import com.intellij.ide.util.treeView.AbstractTreeNode
import com.intellij.ide.util.treeView.AbstractTreeStructureBase
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile

class FileBrowserTreeStructure(
    project: Project,
    private val state: FileBrowserState
) : AbstractTreeStructureBase(project) {

    override fun getRootElement(): Any = RootNode(myProject, state)

    override fun getProviders(): List<TreeStructureProvider>? = null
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
        val proj = project ?: return emptyList()
        return virtualFile.children
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .map { FileOrDirNode(proj, it) }
    }

    override fun update(presentation: PresentationData) {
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
        if (!virtualFile.isDirectory) return emptyList()
        val proj = project ?: return emptyList()
        return virtualFile.children
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .map { FileOrDirNode(proj, it) }
    }

    override fun update(presentation: PresentationData) {
        presentation.presentableText = virtualFile.name
        if (virtualFile.isDirectory) {
            presentation.setIcon(AllIcons.Nodes.Folder)
        } else {
            presentation.setIcon(virtualFile.fileType.icon)
        }
    }

    override fun isAlwaysLeaf(): Boolean = !virtualFile.isDirectory
}
```

**Key design notes:**
- `AbstractTreeStructureBase` handles `getChildElements()`, `getParentElement()`, and `createDescriptor()` automatically when using `AbstractTreeNode` subclasses.
- `RootNode` is the invisible root whose children are the user's added folders.
- `RootFolderNode` shows folder name with full-path tooltip.
- `FileOrDirNode` uses `virtualFile.fileType.icon` for files, which gives the correct file-type-specific icon (Kotlin, XML, etc.).
- Sorting puts directories first, then alphabetical by name (case-insensitive).
- Children are loaded lazily — `getChildren()` is called only when a node is expanded.

- [ ] **Step 2: Build to verify**

```bash
./gradlew build
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add src/main/kotlin/com/samwashburn/filebrowser/FileBrowserTreeStructure.kt
git commit -m "feat: add tree structure with root folder and file/dir nodes"
```

---

### Task 4: Create toolbar actions

**Files:**
- Create: `src/main/kotlin/com/samwashburn/filebrowser/AddFolderAction.kt`
- Create: `src/main/kotlin/com/samwashburn/filebrowser/RemoveFolderAction.kt`

- [ ] **Step 1: Create AddFolderAction.kt**

```kotlin
package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.ui.tree.StructureTreeModel

class AddFolderAction(
    private val state: FileBrowserState,
    private val treeModel: StructureTreeModel<*>
) : AnAction("Add Folder", "Add a folder to the file browser", AllIcons.General.Add) {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
        descriptor.title = "Select Folder"
        val folder = FileChooser.chooseFile(descriptor, project, null) ?: return
        state.addFolder(folder.path)
        treeModel.invalidateAsync()
    }
}
```

- [ ] **Step 2: Create RemoveFolderAction.kt**

```kotlin
package com.samwashburn.filebrowser

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.ui.tree.StructureTreeModel
import com.intellij.ui.treeStructure.Tree
import com.intellij.util.ui.tree.TreeUtil

class RemoveFolderAction(
    private val state: FileBrowserState,
    private val treeModel: StructureTreeModel<*>,
    private val tree: Tree
) : AnAction("Remove Folder", "Remove the selected folder from the file browser", AllIcons.General.Remove) {

    override fun actionPerformed(e: AnActionEvent) {
        val rootFolderNode = findSelectedRootFolder() ?: return
        val path = rootFolderNode.value?.path ?: return
        state.removeFolder(path)
        treeModel.invalidateAsync()
    }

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
```

**Key design notes:**
- `AddFolderAction` uses `FileChooserDescriptorFactory.createSingleFolderDescriptor()` — the standard IntelliJ directory picker.
- `RemoveFolderAction` walks up the selection path to find the `RootFolderNode`, so it works whether the user has selected the root folder itself or any file/directory inside it.
- Both call `treeModel.invalidateAsync()` to refresh the tree after modifying state.
- `update()` on the remove action disables it when nothing is selected or the selection isn't under a root folder.

- [ ] **Step 3: Build to verify**

```bash
./gradlew build
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add src/main/kotlin/com/samwashburn/filebrowser/AddFolderAction.kt
git add src/main/kotlin/com/samwashburn/filebrowser/RemoveFolderAction.kt
git commit -m "feat: add toolbar actions for adding and removing folders"
```

---

### Task 5: Create FileBrowserToolWindowFactory and register in plugin.xml

**Files:**
- Create: `src/main/kotlin/com/samwashburn/filebrowser/FileBrowserToolWindowFactory.kt`
- Modify: `src/main/resources/META-INF/plugin.xml`

- [ ] **Step 1: Create FileBrowserToolWindowFactory.kt**

```kotlin
package com.samwashburn.filebrowser

import com.intellij.ide.util.treeView.AbstractTreeNode
import com.intellij.ide.util.treeView.NodeRenderer
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.fileEditor.OpenFileDescriptor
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

class FileBrowserToolWindowFactory : ToolWindowFactory {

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
```

**Key design notes:**
- `StructureTreeModel` bridges our `AbstractTreeStructureBase` to the JTree. `AsyncTreeModel` wraps it for async loading.
- `NodeRenderer()` is the standard IntelliJ tree cell renderer — it reads `PresentationData` from `AbstractTreeNode.update()` to display icons, text, and tooltips exactly like the Project view.
- `tree.isRootVisible = false` hides the invisible `RootNode`, so the top-level items in the tree are the `RootFolderNode`s.
- The `DoubleClickListener` extracts the `AbstractTreeNode` from the tree path using `TreeUtil.getUserObject()`, checks if the value is a non-directory `VirtualFile`, and opens it via `OpenFileDescriptor.navigate(true)`.
- The toolbar is created with `ActionManager.createActionToolbar()` and placed at the top of the panel via `BorderLayout.NORTH`.
- `project` is passed as the `Disposable` parent for both `StructureTreeModel` and `AsyncTreeModel`, so they are disposed when the project closes.

- [ ] **Step 2: Register the tool window in plugin.xml**

Edit `src/main/resources/META-INF/plugin.xml` — add the tool window extension inside the `<extensions>` block:

```xml
<idea-plugin>
    <id>com.samwashburn.FileBrowser</id>
    <name>FileBrowser</name>
    <vendor url="https://www.yourcompany.com">YourCompany</vendor>
    <description><![CDATA[
        Browse external folders in a dedicated tool window. Add any folder from your
        filesystem and browse its contents in a tree view, similar to the Project view.
    ]]></description>
    <depends>com.intellij.modules.platform</depends>

    <extensions defaultExtensionNs="com.intellij">
        <toolWindow id="File Browser"
                    factoryClass="com.samwashburn.filebrowser.FileBrowserToolWindowFactory"
                    anchor="left"
                    icon="AllIcons.Nodes.Folder"/>
    </extensions>
</idea-plugin>
```

- [ ] **Step 3: Build to verify**

```bash
./gradlew build
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add src/main/kotlin/com/samwashburn/filebrowser/FileBrowserToolWindowFactory.kt
git add src/main/resources/META-INF/plugin.xml
git commit -m "feat: add FileBrowser tool window factory with tree, toolbar, and double-click"
```

---

### Task 6: Manual verification

- [ ] **Step 1: Run the plugin in a sandboxed IDE**

```bash
./gradlew runIde
```

This launches an IntelliJ instance with the plugin installed.

- [ ] **Step 2: Verify tool window appears**

Look for "File Browser" in the left tool window bar. Click it to open. It should show an empty tree with the Add/Remove toolbar at the top.

- [ ] **Step 3: Verify Add Folder**

Click the `+` button. A directory chooser should open. Select a folder with files and subdirectories. The folder should appear in the tree with its name. Hover over it to verify the tooltip shows the full path.

- [ ] **Step 4: Verify tree navigation**

Expand the added folder. Verify:
- Directories appear first, then files (alphabetical within each group)
- Directories have folder icons and are expandable
- Files have file-type-specific icons (e.g., `.kt` files show Kotlin icon)
- Nested directories can be expanded recursively

- [ ] **Step 5: Verify double-click to open**

Double-click a file in the tree. It should open in the editor. Double-click a directory — it should expand/collapse (not try to open).

- [ ] **Step 6: Verify Remove Folder**

Select a root folder (or any item inside it) and click the `-` button. The root folder should disappear from the tree. Verify the `-` button is disabled when nothing is selected.

- [ ] **Step 7: Verify persistence**

Add a folder, then close and reopen the IDE (stop and re-run `./gradlew runIde`). The previously added folder should still appear in the File Browser.

- [ ] **Step 8: Verify no duplicates**

Try adding the same folder twice. It should only appear once in the tree.
