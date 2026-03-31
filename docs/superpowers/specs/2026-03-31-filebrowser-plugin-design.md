# FileBrowser Plugin Design

## Overview

A CLion/IntelliJ plugin that provides a tool window with a file tree for browsing a user-curated collection of external folders. CLion does not support attaching external folders to the Project view, so this plugin fills that gap with a dedicated "File Browser" tool window.

## Tool Window

- Registered via `ToolWindowFactory` in `plugin.xml`
- Anchored to the **left side** (same side as Project view)
- Available for all projects (`shouldBeAvailable = true`)
- Named "File Browser" with `AllIcons.Nodes.Folder` icon
- Built entirely with **Swing + IntelliJ platform APIs** (no Compose/Jewel)

## Tree Structure

Uses `AbstractTreeStructureBase` with an invisible synthetic root node. Two node types:

### RootFolderNode
- Represents each top-level folder the user has added
- Displays the **folder name only** (e.g. `mylib`), with a **tooltip showing the full path**
- Uses the standard directory icon
- Children are the immediate contents of that folder

### FileOrDirNode
- Represents any file or directory inside a root folder
- Directories are expandable and **load children lazily**
- Files are leaf nodes
- Both use `VirtualFile`-backed icons and decorations via `NodeRenderer` (file type icons and VCS coloring work automatically)

## Toolbar Actions

A toolbar at the top of the tool window with two actions:

### Add Folder
- Opens the native `FileChooserDescriptor` directory picker
- Selected directory is added as a new `RootFolderNode` and the tree refreshes
- Duplicate folders are silently ignored

### Remove Folder
- Enabled only when a root folder node (or something inside one) is selected
- Removes that root folder from the tree and refreshes
- No confirmation dialog (removing from view, not deleting files)

Both actions use standard `AllIcons` icons (`General.Add` and `General.Remove`).

## Persistence

- A `PersistentStateComponent<State>` service scoped to the project
- Stores root folder paths as a list of strings
- Saved to `.idea/FileBrowser.xml` by the platform
- On project open, persisted paths are resolved to `VirtualFile`s
- Invalid/missing paths are silently dropped

## Double-Click to Open

- A `DoubleClickListener` on the tree
- Double-clicking a **file** opens it in the editor via `OpenFileDescriptor(project, virtualFile).navigate(true)`
- Double-clicking a **directory** expands/collapses it (default tree behavior)

## Project Structure

```
src/main/kotlin/com/samwashburn/filebrowser/
  FileBrowserToolWindowFactory.kt   -- ToolWindowFactory, builds the panel
  FileBrowserTreeStructure.kt       -- AbstractTreeStructureBase + node classes
  FileBrowserState.kt               -- PersistentStateComponent for folder list
  AddFolderAction.kt                -- Toolbar action to add a folder
  RemoveFolderAction.kt             -- Toolbar action to remove a folder
src/main/resources/META-INF/
  plugin.xml                        -- Updated registrations
```

### Removed Files
- `MyToolWindowFactory.kt` — placeholder from template
- `MyMessageBundle.kt` — not needed (no localized strings)
- `MyMessageBundle.properties` — not needed

### Removed Dependencies
- Compose/Jewel UI — not used; pure Swing + IntelliJ platform APIs
