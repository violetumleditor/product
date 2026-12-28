/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.workspace.editorpart.behavior;

import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.beans.PropertyChangeEvent;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Timer;

import com.horstmann.violet.framework.file.GraphFile;
import com.horstmann.violet.framework.file.IGraphFile;
import com.horstmann.violet.framework.file.IGraphFileListener;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.BeanInjector;
import com.horstmann.violet.framework.injection.bean.ManiocFramework.InjectedBean;
import com.horstmann.violet.framework.util.ErrorRecovery;
import com.horstmann.violet.framework.userpreferences.UserPreferencesService;
import com.horstmann.violet.product.diagram.abstracts.IColorable;
import com.horstmann.violet.product.diagram.abstracts.edge.IEdge;
import com.horstmann.violet.product.diagram.abstracts.node.INode;
import com.horstmann.violet.workspace.sidebar.graphtools.GraphTool;

public class AutoSaveBehavior extends AbstractEditorPartBehavior
{

    private static final int AUTO_SAVE_IDLE_MILLIS = 2_000;

    private static final int MAX_RETRY_MILLIS = 30_000;

    public AutoSaveBehavior(IGraphFile graphFile)
    {
        BeanInjector.getInjector().inject(this);
        this.graphFile = graphFile;
        this.idleTimer = new Timer(AUTO_SAVE_IDLE_MILLIS, event -> saveIfNeeded());
        this.idleTimer.setRepeats(false);
        // One shutdown hook for all the diagrams, holding them by weak reference: a hook per diagram kept each one in memory,
        // its graph and images included, long after it was closed
        ShutdownSaves.register(this);
        this.graphFile.addListener(new IGraphFileListener()
        {
            @Override
            public void onFileModified()
            {
                // Also for the changes that reach no behavior event (a behavior consuming its mouse events, such as
                // MoveSeparatorBehavior, only marks the file as modified)
                touch();
            }

            @Override
            public void onFileSaved()
            {
                // Keep the opened-files and recent-files preferences in sync after every
                // save (auto-save to temp location or explicit save to a real location).
                // This ensures the app can restore the correct file list on restart.
                userPreferencesService.addOpenedFile(graphFile);
                userPreferencesService.addRecentFile(graphFile);
            }
        });
    }

    private void touch()
    {
        // The user acts: a save being prepared step by step waits until the diagram is left still again
        if (this.graphFile instanceof GraphFile)
        {
            ((GraphFile) this.graphFile).cancelBackgroundSave();
        }
        // Only keep the idle timer alive while the diagram is dirty.
        // Non-modifying interactions (mouse moves, etc.) will still postpone
        // the save, but only when there is actually something to save.
        if (!this.graphFile.isSaveRequired())
        {
            return;
        }
        this.idleTimer.restart();
    }

    private void saveIfNeeded()
    {
        if (this.graphFile instanceof GraphFile)
        {
            // The file is written out of the event thread when that takes time (its images, on the desktop)
            ((GraphFile) this.graphFile).saveInBackground(this::saveFailed);
            this.failedSaves = 0;
            return;
        }
        try
        {
            this.graphFile.save(false);
            this.failedSaves = 0;
        }
        catch (RuntimeException e)
        {
            saveFailed(e);
        }
    }

    /**
     * Never thrown out of the timer: the diagram is still to be saved, tried again later, less and less often
     */
    private void saveFailed(RuntimeException e)
    {
        ErrorRecovery.report("AutoSaveBehavior.save " + this.graphFile.getFilename(), e);
        this.failedSaves++;
        int delay = (int) Math.min(MAX_RETRY_MILLIS, (long) AUTO_SAVE_IDLE_MILLIS << Math.min(this.failedSaves, 4));
        this.idleTimer.setInitialDelay(delay);
        this.idleTimer.restart();
        this.idleTimer.setInitialDelay(AUTO_SAVE_IDLE_MILLIS);
    }

    /**
     * Saves at shutdown the diagrams still to be saved, held by weak reference
     */
    private static final class ShutdownSaves
    {
        static synchronized void register(AutoSaveBehavior behavior)
        {
            BEHAVIORS.removeIf(reference -> reference.get() == null);
            BEHAVIORS.add(new WeakReference<AutoSaveBehavior>(behavior));
            if (!isHookInstalled)
            {
                isHookInstalled = true;
                Runtime.getRuntime().addShutdownHook(new Thread(ShutdownSaves::saveAll, "Violet auto-save at shutdown"));
            }
        }

        private static void saveAll()
        {
            List<WeakReference<AutoSaveBehavior>> behaviors;
            synchronized (ShutdownSaves.class)
            {
                behaviors = new ArrayList<WeakReference<AutoSaveBehavior>>(BEHAVIORS);
            }
            for (WeakReference<AutoSaveBehavior> aReference : behaviors)
            {
                AutoSaveBehavior behavior = aReference.get();
                if (behavior == null)
                {
                    continue;
                }
                try
                {
                    behavior.graphFile.save(false);
                }
                catch (RuntimeException e)
                {
                    e.printStackTrace();
                }
            }
        }

        /**
         * @return the number of diagrams still referenced, for the tests
         */
        static synchronized int getLiveCount()
        {
            BEHAVIORS.removeIf(reference -> reference.get() == null);
            return BEHAVIORS.size();
        }

        private static final List<WeakReference<AutoSaveBehavior>> BEHAVIORS = new ArrayList<WeakReference<AutoSaveBehavior>>();

        private static boolean isHookInstalled;
    }

    /**
     * @return the number of auto-saves still referenced by the shutdown save, for the tests
     */
    static int getShutdownSaveCount()
    {
        return ShutdownSaves.getLiveCount();
    }

    @Override
    public void afterAddingEdgeAtPoints(IEdge edge, Point2D startPoint, Point2D endPoint)
    {
        touch();
    }

    @Override
    public void afterAddingNodeAtPoint(INode node, Point2D location)
    {
        touch();
    }

    @Override
    public void afterEditingEdge(IEdge edge)
    {
        touch();
    }

    @Override
    public void afterEditingNode(INode node)
    {
        touch();
    }

    @Override
    public void afterRemovingSelectedElements()
    {
        touch();
    }

    @Override
    public void whileEditingEdge(IEdge edge, PropertyChangeEvent event)
    {
        touch();
    }

    @Override
    public void whileEditingNode(INode node, PropertyChangeEvent event)
    {
        touch();
    }

    @Override
    public void beforeChangingTransitionPointsOnEdge(IEdge edge)
    {
        touch();
    }

    @Override
    public void afterChangingTransitionPointsOnEdge(IEdge edge)
    {
        touch();
    }

    @Override
    public void beforeChangingColorOnElement(IColorable element)
    {
        touch();
    }

    @Override
    public void afterChangingColorOnElement(IColorable element)
    {
        touch();
    }

    @Override
    public void onMouseDragged(MouseEvent event)
    {
        touch();
    }

    @Override
    public void onMousePressed(MouseEvent event)
    {
    }

    @Override
    public void onMouseReleased(MouseEvent event)
    {
    }

    @Override
    public void onMouseClicked(MouseEvent event)
    {
    }

    @Override
    public void onMouseMoved(MouseEvent event)
    {
    }

    @Override
    public void onMouseWheelMoved(MouseWheelEvent event)
    {
    }

    @Override
    public void onToolSelected(GraphTool selectedTool)
    {
    }

    @Override
    public void onNodeSelected(INode node)
    {
    }

    @Override
    public void onEdgeSelected(IEdge edge)
    {
    }

    private final IGraphFile graphFile;

    private final Timer idleTimer;

    /** Saves failed in a row, see {@link #saveIfNeeded()} */
    private int failedSaves;

    @InjectedBean
    private UserPreferencesService userPreferencesService;

}
