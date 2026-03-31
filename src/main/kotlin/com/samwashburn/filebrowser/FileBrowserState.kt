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
