/*
 Violet UML Editor
 Copyright (C) 2007-2026 Alexandre de Pellegrin and contributors
 SPDX-License-Identifier: GPL-2.0-or-later

 As an additional permission, Alexandre de Pellegrin allows the parts he
 holds the rights to, to be combined with Violet Home Editor and with the
 web version of Violet, whatever their license. See LICENSE-EXCEPTION.md.
 */

package com.horstmann.violet.framework.util;

import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps the application usable after an unexpected exception (a bug in a behavior, a paint, a save...).
 * <p>
 * An exception thrown in the middle of a gesture used to leave transient states behind: a mouse still believed pressed, a drawing
 * in layers never ended, an undo capture never closed. The diagram then looked frozen and only a reload of the web page brought it
 * back. Now the exception is reported (console, with its stack, at most a few times for the same place) and every part that
 * registered a recovery puts its transient states back to rest, once the current event is over.
 * <p>
 * Recoveries are kept by weak reference to their owner, so registering one never keeps a closed diagram in memory.
 */
public final class ErrorRecovery
{
    private ErrorRecovery()
    {
    }

    /**
     * Something that can put its transient states back to rest after an unexpected exception
     */
    public interface Recoverable
    {
        /**
         * Called on the event dispatch thread, after the event during which the exception occurred
         */
        void recoverAfterError();
    }

    /**
     * Installs the handler of the exceptions nothing catches, on every thread (the event dispatch thread included): they are
     * reported and the registered parts recover. Calling it again does nothing.
     */
    public static synchronized void installDefaultHandler()
    {
        if (isHandlerInstalled)
        {
            return;
        }
        isHandlerInstalled = true;
        Thread.UncaughtExceptionHandler former = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            report("uncaught in thread " + thread.getName(), throwable);
            if (throwable instanceof ThreadDeath)
            {
                if (former != null)
                {
                    former.uncaughtException(thread, throwable);
                }
                return;
            }
            requestRecovery();
        });
    }

    /**
     * Registers a part that recovers after an unexpected exception
     *
     * @param recoverable kept by weak reference
     */
    public static synchronized void register(Recoverable recoverable)
    {
        RECOVERABLES.put(recoverable, Boolean.TRUE);
    }

    /**
     * Reports an exception caught to keep going, then asks every registered part to recover
     *
     * @param where where it was caught, for the report
     * @param throwable the exception
     */
    public static void handle(String where, Throwable throwable)
    {
        if (IS_RETHROWN && throwable instanceof RuntimeException)
        {
            // Tests: an error must fail them, not be hidden by the recovery
            throw (RuntimeException) throwable;
        }
        report(where, throwable);
        requestRecovery();
    }

    /**
     * Reports an exception on the console: the full stack the first times for a place, then a count only, so that an error
     * repeated at each paint or mouse move can't flood the console (slow in a web browser)
     *
     * @param where where it was caught
     * @param throwable the exception
     */
    public static void report(String where, Throwable throwable)
    {
        int count;
        synchronized (ErrorRecovery.class)
        {
            String key = where + "|" + throwable.getClass().getName();
            count = REPORT_COUNTS.merge(key, 1, Integer::sum);
            if (REPORT_COUNTS.size() > MAX_REPORT_KEYS)
            {
                REPORT_COUNTS.clear();
            }
        }
        if (count <= MAX_FULL_REPORTS)
        {
            System.err.println("[Violet] Unexpected error (" + where + "), the application goes on:");
            throwable.printStackTrace();
        }
        else if (Integer.bitCount(count) == 1)
        {
            // 8, 16, 32...
            System.err.println("[Violet] Unexpected error (" + where + ") repeated " + count + " times: " + throwable);
        }
    }

    /**
     * Asks every registered part to recover, once the current event is over (several requests meanwhile make one recovery)
     */
    public static void requestRecovery()
    {
        synchronized (ErrorRecovery.class)
        {
            if (isRecoveryScheduled)
            {
                return;
            }
            isRecoveryScheduled = true;
        }
        EventQueue.invokeLater(ErrorRecovery::recoverAll);
    }

    /**
     * For the tests: whether {@link #handle(String, Throwable)} throws the exceptions again instead of recovering (the tests are
     * run so, by the property violet.rethrowErrors, so that an error fails them)
     *
     * @param isRethrown true to throw them again
     * @return the former setting
     */
    public static boolean setErrorsRethrown(boolean isRethrown)
    {
        boolean former = IS_RETHROWN;
        IS_RETHROWN = isRethrown;
        return former;
    }

    /**
     * For the tests: runs at once the recovery asked (normally once the current event is over)
     */
    public static void recoverNow()
    {
        recoverAll();
    }

    private static void recoverAll()
    {
        List<Recoverable> recoverables;
        synchronized (ErrorRecovery.class)
        {
            isRecoveryScheduled = false;
            recoverables = new ArrayList<Recoverable>(RECOVERABLES.keySet());
        }
        for (Iterator<Recoverable> iterator = recoverables.iterator(); iterator.hasNext();)
        {
            Recoverable recoverable = iterator.next();
            try
            {
                recoverable.recoverAfterError();
            }
            catch (RuntimeException e)
            {
                // Never handled again: a recovery failing would ask for another one, endlessly
                report("recovery of " + recoverable.getClass().getSimpleName(), e);
            }
        }
    }

    /**
     * @return the number of recoveries registered and still alive, for the tests
     */
    static synchronized int getRecoverableCount()
    {
        return RECOVERABLES.size();
    }

    /** Set by the tests (surefire configuration of the root pom), see {@link #setErrorsRethrown(boolean)} */
    private static volatile boolean IS_RETHROWN = Boolean.getBoolean("violet.rethrowErrors");

    private static final int MAX_FULL_REPORTS = 3;

    private static final int MAX_REPORT_KEYS = 200;

    private static final Map<Recoverable, Boolean> RECOVERABLES = new WeakHashMap<Recoverable, Boolean>();

    private static final Map<String, Integer> REPORT_COUNTS = new java.util.HashMap<String, Integer>();

    private static boolean isHandlerInstalled;

    private static boolean isRecoveryScheduled;
}
