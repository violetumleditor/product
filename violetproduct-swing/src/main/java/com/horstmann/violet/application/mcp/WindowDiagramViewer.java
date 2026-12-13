package com.horstmann.violet.application.mcp;

import java.awt.Frame;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import com.horstmann.violet.application.gui.MainFrame;
import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.LocalFile;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanFactory;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.mcpserver.IDiagramViewer;
import com.horstmann.violet.workspace.IWorkspace;
import com.horstmann.violet.workspace.Workspace;

/**
 * Shows the diagrams of the MCP server's {@code show_diagram} in the Violet window: opened like a file of File &gt; Open, in place
 * of the diagram already open from the same file, the window brought to the front. Called from the server's thread, it works on
 * the event thread.
 */
public class WindowDiagramViewer implements IDiagramViewer
{
    @Override
    public void show(Path file) throws Exception
    {
        AtomicReference<Exception> failure = new AtomicReference<Exception>();
        runOnEventThread(() -> {
            try
            {
                showNow(file.toFile());
            }
            catch (Exception e)
            {
                failure.set(e);
            }
        });
        if (failure.get() != null)
        {
            throw failure.get();
        }
    }

    @Override
    public boolean isBeingEdited(Path file)
    {
        AtomicBoolean isEdited = new AtomicBoolean();
        try
        {
            runOnEventThread(() -> {
                IWorkspace workspace = findWorkspace(file.toFile());
                isEdited.set(workspace != null && workspace.getGraphFile().isSaveRequired());
            });
        }
        catch (Exception e)
        {
            return false;
        }
        return isEdited.get();
    }

    private void showNow(File file) throws IOException
    {
        MainFrame mainFrame = getMainFrame();
        IFile diagramFile = new LocalFile(file);
        // Read first: a file that can't be read leaves the diagram open from it as it was
        IWorkspace workspace = new Workspace(new GraphFile(diagramFile));
        IWorkspace former = findWorkspace(file);
        if (former != null)
        {
            mainFrame.removeWorkspace(former);
        }
        mainFrame.addWorkspace(workspace);
        getUserPreferencesService().addOpenedFile(diagramFile);
        getUserPreferencesService().addRecentFile(diagramFile);
        if ((mainFrame.getExtendedState() & Frame.ICONIFIED) != 0)
        {
            mainFrame.setExtendedState(mainFrame.getExtendedState() & ~Frame.ICONIFIED);
        }
        mainFrame.toFront();
        mainFrame.requestFocus();
    }

    /**
     * @return the workspace showing the diagram of this file, null if none
     */
    private IWorkspace findWorkspace(File file)
    {
        File wanted = canonical(file);
        for (IWorkspace aWorkspace : getMainFrame().getWorkspaceList())
        {
            IGraphFile graphFile = aWorkspace.getGraphFile();
            if (graphFile.getDirectory() != null && graphFile.getFilename() != null
                    && wanted.equals(canonical(new File(graphFile.getDirectory(), graphFile.getFilename()))))
            {
                return aWorkspace;
            }
        }
        return null;
    }

    private File canonical(File file)
    {
        try
        {
            return file.getCanonicalFile();
        }
        catch (IOException e)
        {
            return file.getAbsoluteFile();
        }
    }

    private void runOnEventThread(Runnable task) throws Exception
    {
        if (SwingUtilities.isEventDispatchThread())
        {
            task.run();
        }
        else
        {
            SwingUtilities.invokeAndWait(task);
        }
    }

    /**
     * Looked up when needed: the control is made before the window
     */
    private MainFrame getMainFrame()
    {
        return BeanFactory.getFactory().getBean(MainFrame.class);
    }

    private UserPreferencesService getUserPreferencesService()
    {
        return BeanFactory.getFactory().getBean(UserPreferencesService.class);
    }
}
