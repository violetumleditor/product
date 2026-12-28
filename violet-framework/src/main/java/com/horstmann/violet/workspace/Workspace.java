/*
 Violet - A program for editing UML diagrams.

 Copyright (C) 2007 Cay S. Horstmann (http://horstmann.com)
 Alexandre de Pellegrin (http://alexdp.free.fr);

 This program is free software; you can redistribute it and/or modify
 it under the terms of the GNU General Public License as published by
 the Free Software Foundation; either version 2 of the License, or
 (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.horstmann.violet.workspace;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.IGraphFileListener;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.plugin.IDiagramPlugin;
import com.horstmann.violet.framework.plugin.PluginRegistry;
import com.horstmann.violet.product.diagram.abstracts.IGraph;
import com.horstmann.violet.product.diagram.abstracts.Id;
import com.horstmann.violet.workspace.editorpart.EditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPart;
import com.horstmann.violet.workspace.editorpart.IEditorPartBehaviorManager;
import com.horstmann.violet.workspace.editorpart.behavior.AddToShapeLibraryBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.IBehaviorProvider;
import com.horstmann.violet.workspace.editorpart.behavior.IEditorPartBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddContainerByFrameBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveHandleBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragLinkFromPinBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DropLinkToolBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ReconnectEdgeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.RotateNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditTextInPlaceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.HighlightHoveredElementBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveLabelBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddTransitionPointBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AutoSaveBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AutoScrollOnDragBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ChangeThicknessBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ShowSelectionStyleBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.GroupBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SendToBackBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveSeparatorBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ColorizeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.CutCopyPasteBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragGraphBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DragTransitionPointBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DrawLineBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.DrawMarkerBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditPointsBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditButtonBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddEdgeByDragBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.AddNodeByTapBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveSegmentBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EditSelectedBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.EscapeKeyBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.MoveSelectedByKeyboardBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.TypeTextOnSelectedNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.RemoveEmptyFreeTextBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ResetGraphToolBarOnRightClickBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.CropNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ResizeNodeBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectAllBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByClickBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByDistanceBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SelectByLassoBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ShowMenuOnRightClickBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.SwingRepaintingBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.UndoRedoCompoundBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ZoomByPinchBehavior;
import com.horstmann.violet.workspace.editorpart.behavior.ZoomByWheelBehavior;
import com.horstmann.violet.workspace.sidebar.ISideBar;
import com.horstmann.violet.workspace.sidebar.SideBar;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;
import com.horstmann.violet.workspace.sidebar.graphtools.IGraphToolsBarListener;

/**
 * Diagram workspace. It is a kind of package composed by a diagram put in a scroll panel, a side bar for tools and a status bar.
 * This the class to use when you want to work with diagrams outside from Violet (in Eclipse or NetBeans for example)
 * 
 * @author Alexandre de Pellegrin
 */
public class Workspace implements IWorkspace
{
    /**
     * Constructs a diagram panel with the specified graph
     * 
     * @param graphFile
     */
    public Workspace(IGraphFile graphFile)
    {
        this.graphFile = graphFile;
        init();
    }

    /**
     * Constructs a diagram panel with the specified graph and a specified id
     * 
     * @param graphFile
     * @param id unique id
     */
    public Workspace(IGraphFile graphFile, Id id)
    {
        this.graphFile = graphFile;
        this.id = id;
        init();
    }

    private void init()
    {
        BeanInjector.getInjector().inject(this);
        setTitle(getGraphName());
        this.graphFile.addListener(new IGraphFileListener()
        {
            public void onFileModified()
            {
                updateTitle(true);
                fireSaveNeeded();
            }

            public void onFileSaved()
            {
                setTitle(getGraphName());
            	updateTitle(false);
                fireGraphSaved();
            }
        });
    }
    
    /**
     * @return graph filename or the corresponding diagram name if the graph <br/>
     * hasn't been saved yet.
     */
    private String getGraphName() {
       String filename = this.graphFile.getFilename();
       if (filename != null) {
           return filename;
       }
       List<IDiagramPlugin> diagramPlugins = this.pluginRegistry.getDiagramPlugins();
       Class<? extends IGraph> searchedClass = (Class<? extends IGraph>) this.graphFile.getGraph().getClass();
       for (IDiagramPlugin aDiagramPlugin : diagramPlugins)
       {
           if (aDiagramPlugin.getGraphClass().equals(searchedClass))
           {
               return aDiagramPlugin.getName();
           }
       }
       return resourceBundle.getString("workspace.unknown");
    }
    
    
    @Override
    public IGraphFile getGraphFile() {
        return this.graphFile;
    }

    @Override
    public IEditorPart getEditorPart()
    {
        if (this.graphEditor == null)
        {
            EditorPart newEditor = new EditorPart(this.graphFile.getGraph());
            this.graphEditor = newEditor;
            IEditorPartBehaviorManager behaviorManager = this.graphEditor.getBehaviorManager();
            // First, as it consumes the gesture of the first finger once the second one makes it a pinch
            behaviorManager.addBehavior(new ZoomByPinchBehavior(newEditor));
            // Then, as it takes every mouse event while the user picks an element to add to the custom library
            behaviorManager.addBehavior(new AddToShapeLibraryBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Before the behaviors that consume their gestures, as it only watches them
            behaviorManager.addBehavior(new AutoScrollOnDragBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, as it consumes the gestures of the marker tool, upon any element
            behaviorManager.addBehavior(new DrawMarkerBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar(),
                    this.getSideBar().getColorChoiceBar(), this.getSideBar().getThicknessChoiceBar()));
            // Then, as it consumes the gestures started on its button
            behaviorManager.addBehavior(new EditButtonBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Right after, for the same reason: it consumes the gestures started on its handle
            behaviorManager.addBehavior(new AddEdgeByDragBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, as it consumes the presses while a link tool dropped on a node waits for the other node
            behaviorManager.addBehavior(new DropLinkToolBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on an end of the selected edge
            behaviorManager.addBehavior(new ReconnectEdgeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on a pin of a component (a wire drawn from it), after
            // the end of a selected wire, which lies on a pin
            behaviorManager.addBehavior(new DragLinkFromPinBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on the handle that turns a free text
            behaviorManager.addBehavior(new RotateNodeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on the handle of a salient point of a shape
            behaviorManager.addBehavior(new MoveHandleBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on a separator (between two lanes...)
            behaviorManager.addBehavior(new MoveSeparatorBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, as the next behaviors don't get the drag of a segment of an edge
            behaviorManager.addBehavior(new MoveSegmentBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, for the same reason: it consumes the gestures started on a handle of the selected line or direct link
            behaviorManager.addBehavior(new EditPointsBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then, as it consumes the gestures of the line tool, upon any element, but not those on the pencil nor on a point
            behaviorManager.addBehavior(new DrawLineBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Then the gestures of the diagram itself, if it has some, which consume those of its own tools
            if (this.graphFile.getGraph() instanceof IBehaviorProvider)
            {
                for (IEditorPartBehavior aBehavior : ((IBehaviorProvider) this.graphFile.getGraph()).createBehaviors(
                        this.graphEditor, this.getSideBar().getGraphToolsBar()))
                {
                    behaviorManager.addBehavior(aBehavior);
                }
            }
            // Before the "+", which consumes the second press of a double tap: double tap and drag moves the view
            behaviorManager.addBehavior(new DragGraphBehavior(this));
            // Then, for the same reason: it consumes the gestures started on its "+"
            behaviorManager.addBehavior(new AddNodeByTapBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Before the selection behaviors, so that the handles of the selection are painted over its highlight
            behaviorManager.addBehavior(new HighlightHoveredElementBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Before the selection behaviors and the drag of the selection, as it consumes the gestures of the lasso tool
            behaviorManager.addBehavior(new SelectByLassoBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new SelectByClickBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new SelectByDistanceBehavior(this.graphEditor));
            behaviorManager.addBehavior(new SelectAllBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new AddNodeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new AddContainerByFrameBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new AddEdgeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new AddTransitionPointBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // After the transition points, whose cursor it overrides on a text; before the drag of the selection, which doesn't get
            // the drags of a text
            behaviorManager.addBehavior(new MoveLabelBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new DragSelectedBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new DragTransitionPointBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // Before the dialog: a double click on a text edits it in place, and is consumed
            behaviorManager.addBehavior(new EditTextInPlaceBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new EditSelectedBehavior(this.graphEditor));
            behaviorManager.addBehavior(new AutoSaveBehavior(this.getGraphFile()));
            behaviorManager.addBehavior(new ResizeNodeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new CropNodeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new ZoomByWheelBehavior(this.getEditorPart()));
            behaviorManager.addBehavior(new ShowMenuOnRightClickBehavior(this.graphEditor));
            behaviorManager.addBehavior(new ResetGraphToolBarOnRightClickBehavior(this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new EscapeKeyBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new TypeTextOnSelectedNodeBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            // After the typing, whose key dispatcher keeps the arrow keys while a text is typed
            behaviorManager.addBehavior(new MoveSelectedByKeyboardBehavior(this.graphEditor));
            // Before the undo/redo, so that the removal is undone with the edit
            behaviorManager.addBehavior(new RemoveEmptyFreeTextBehavior(this.graphEditor));
            // The only behavior that marks the file to be saved: each change recorded in the history, undo and redo
            behaviorManager.addBehavior(new UndoRedoCompoundBehavior(this.graphEditor, this.getGraphFile()));
            behaviorManager.addBehavior(new CutCopyPasteBehavior(this.graphEditor));
            behaviorManager.addBehavior(new SwingRepaintingBehavior(this.graphEditor));
            behaviorManager.addBehavior(new ColorizeBehavior(this, this.getSideBar().getColorChoiceBar()));
            behaviorManager.addBehavior(new ChangeThicknessBehavior(this, this.getSideBar().getThicknessChoiceBar()));
            behaviorManager.addBehavior(new ShowSelectionStyleBehavior(this.graphEditor, this.getSideBar().getColorChoiceBar(),
                    this.getSideBar().getThicknessChoiceBar()));
            behaviorManager.addBehavior(new GroupBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
            behaviorManager.addBehavior(new SendToBackBehavior(this.graphEditor, this.getSideBar().getGraphToolsBar()));
        }
        return this.graphEditor;
    }

    @Override
    public ISideBar getSideBar()
    {
        if (this.sideBar == null)
        {

            this.sideBar = new SideBar(this);
            this.sideBar.getGraphToolsBar().addListener(new IGraphToolsBarListener()
            {
                public void toolSelectionChanged(GraphTool tool)
                {
                    getEditorPart().getSelectionHandler().setSelectedTool(tool);
                }
            });
        }
        return this.sideBar;
    }


    @Override
    public String getTitle()
    {
        return title;
    }

    @Override
    public void setTitle(String newValue)
    {
        title = newValue;
        fireTitleChanged(newValue);
    }

    /**
     * Fires a event to indicate that the title has been changed
     * 
     * @param newTitle
     */
    private void fireTitleChanged(String newTitle)
    {
        List<IWorkspaceListener> tl = cloneListeners();
        int size = tl.size();
        if (size == 0) return;

        for (int i = 0; i < size; ++i)
        {
            IWorkspaceListener aListener = tl.get(i);
            aListener.titleChanged(newTitle);
        }
    }


    /**
     * Set a status indicating that the graph needs to be saved
     * 
     * @param isSaveNeeded
     */
    private void updateTitle(boolean isSaveNeeded)
    {
        String aTitle = getTitle();
        String prefix = resourceBundle.getString("workspace.unsaved") + " ";
        if (isSaveNeeded)
        {
            if (!aTitle.startsWith(prefix))
            {
                setTitle(prefix + aTitle);
            }
        }
        if (!isSaveNeeded)
        {
            if (aTitle.startsWith(prefix))
            {
                setTitle(aTitle.substring(prefix.length(), aTitle.length() - 1));
            }
        }
    }

    @Override
    public String getFilePath()
    {
        return filePath;
    }

    @Override
    public void setFilePath(String path)
    {
        filePath = path;
        File file = new File(path);
        setTitle(file.getName());
    }


    @Override
    public synchronized void addListener(IWorkspaceListener l)
    {
        if (!this.listeners.contains(l))
        {
            this.listeners.add(l);
        }
    }

    private synchronized List<IWorkspaceListener> cloneListeners()
    {
        return new ArrayList<IWorkspaceListener>(this.listeners);
    }

    /**
     * Fire an event to all listeners by calling
     */
    public void fireMustOpenFile(IFile aFile)
    {
        List<IWorkspaceListener> tl = cloneListeners();
        int size = tl.size();
        if (size == 0) return;
        for (int i = 0; i < size; ++i)
        {
            IWorkspaceListener l = tl.get(i);
            l.mustOpenfile(aFile);
        }
    }

    /**
     * Fire an event to all listeners by calling
     */
    private void fireSaveNeeded()
    {
        List<IWorkspaceListener> tl = cloneListeners();
        int size = tl.size();
        if (size == 0) return;
        for (int i = 0; i < size; ++i)
        {
            IWorkspaceListener l = tl.get(i);
            l.graphCouldBeSaved();
        }
    }


    private void fireGraphSaved()
    {
        List<IWorkspaceListener> tl = cloneListeners();
        int size = tl.size();
        if (size == 0) return;
        for (int i = 0; i < size; ++i)
        {
            IWorkspaceListener l = tl.get(i);
            l.graphSaved();
        }
    }

    @Override
    public Id getId()
    {
        if (this.id == null)
        {
            this.id = new Id();
        }
        return this.id;
    }

    @Override
    public WorkspacePanel getAWTComponent()
    {
        if (this.workspacePanel == null)
        {
            // Built once displayed: a diagram of the former session that is not shown costs nothing at startup
            this.workspacePanel = new WorkspacePanel(this);
            this.workspacePanel.prepareLayout();
        }
        return this.workspacePanel;
    }

    @Override
    public boolean isAWTComponentCreated()
    {
        return this.workspacePanel != null;
    }
    
    @Override
    public void setAWTComponent(WorkspacePanel workspacePanel) {
    	
    	this.workspacePanel = workspacePanel;
    }

    public WorkspacePanel workspacePanel;
    private IGraphFile graphFile;
    private IEditorPart graphEditor;
    private ISideBar sideBar;
    private String filePath;
    private String title;
    private List<IWorkspaceListener> listeners = new ArrayList<IWorkspaceListener>();
    private Id id;

    protected static ResourceBundle resourceBundle = ResourceBundle.getBundle("properties.OtherStrings", Locale.getDefault());

    @InjectedBean
    private PluginRegistry pluginRegistry;

}
